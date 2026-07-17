package com.commerceflow.inventory.service;

import com.commerceflow.common.exception.BusinessException;
import com.commerceflow.inventory.dto.AdjustStockRequest;
import com.commerceflow.inventory.dto.InventoryItemResponse;
import com.commerceflow.inventory.dto.ReserveStockRequest;
import com.commerceflow.inventory.dto.StockLevelResponse;
import com.commerceflow.inventory.entity.InventoryItem;
import com.commerceflow.inventory.entity.StockMovement;
import com.commerceflow.inventory.entity.StockReservation;
import com.commerceflow.inventory.kafka.InventoryEventProducer;
import com.commerceflow.inventory.repository.InventoryItemRepository;
import com.commerceflow.inventory.repository.StockMovementRepository;
import com.commerceflow.inventory.repository.StockReservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Inventory stock management. All mutations are recorded as immutable
 * {@link StockMovement} rows and published as Kafka events.
 *
 * <p>Reserve flow (driven by the order saga): for each requested item, find the
 * matching {@link InventoryItem}, atomically move quantity from {@code available}
 * to {@code reserved}, create a {@link StockReservation}, and emit
 * {@code inventory-reserved}. If any item cannot be satisfied, no reservation is
 * committed and {@code inventory-reservation-failed} is emitted.
 *
 * <p>Concurrency: {@link InventoryItem#getVersion()} provides optimistic locking.
 * On a version conflict we fail fast and let the caller retry; this keeps stock
 * movements correct without pessimistic locks.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private static final int RESERVATION_TTL_MINUTES = 30;

    private final InventoryItemRepository itemRepository;
    private final StockReservationRepository reservationRepository;
    private final StockMovementRepository movementRepository;
    private final InventoryEventProducer eventProducer;

    // ===================== Read =====================

    @Transactional(readOnly = true)
    public StockLevelResponse getStock(Long productId) {
        Object result = itemRepository.aggregateForProduct(productId);
        if (result == null) {
            return StockLevelResponse.builder()
                    .productId(productId)
                    .totalAvailable(0)
                    .totalReserved(0)
                    .sellable(0)
                    .inStock(false)
                    .build();
        }
        Object[] row = (Object[]) result;
        Long pid = ((Number) row[0]).longValue();
        int available = ((Number) row[1]).intValue();
        int reserved = ((Number) row[2]).intValue();
        int sellable = available - reserved;
        return StockLevelResponse.builder()
                .productId(pid)
                .totalAvailable(available)
                .totalReserved(reserved)
                .sellable(sellable)
                .inStock(sellable > 0)
                .build();
    }

    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getStockByWarehouse(Long productId) {
        return itemRepository.findByProductId(productId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getLowStock() {
        return itemRepository.findLowStock().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // ===================== Reserve / Release / Confirm =====================

    /**
     * Reserve stock for an order. All-or-nothing: if any item lacks sufficient
     * stock, no reservation is created and a reservation-failed event is emitted
     * for the first failing item.
     */
    @Transactional
    public void reserveStock(ReserveStockRequest request) {
        for (ReserveStockRequest.ReserveItemRequest item : request.getItems()) {
            InventoryItem inv = resolveItem(item);
            int requested = item.getQuantity();
            if (inv.sellableQuantity() < requested) {
                String reason = String.format("Product %d: requested %d but only %d sellable",
                        item.getProductId(), requested, inv.sellableQuantity());
                log.warn("Reservation failed for orderId={}: {}", request.getOrderId(), reason);
                eventProducer.publishReservationFailed(
                        item.getProductId(), item.getVariantId(), inv.getSku(),
                        request.getOrderId(), requested, reason);
                throw BusinessException.insufficientStock(item.getProductId(), requested, inv.sellableQuantity());
            }

            int prevAvailable = inv.getQuantityAvailable();
            int prevReserved = inv.getQuantityReserved();
            inv.setQuantityAvailable(prevAvailable - requested);
            inv.setQuantityReserved(prevReserved + requested);
            itemRepository.save(inv);

            recordMovement(inv, StockMovement.MovementType.RESERVE, requested, prevAvailable, prevAvailable - requested,
                    "ORDER", request.getOrderId(), "Reservation for order " + request.getOrderId());

            StockReservation reservation = StockReservation.builder()
                    .productId(item.getProductId())
                    .variantId(item.getVariantId())
                    .orderId(request.getOrderId())
                    .quantity(requested)
                    .reservedAt(LocalDateTime.now())
                    .expiresAt(LocalDateTime.now().plusMinutes(RESERVATION_TTL_MINUTES))
                    .status(StockReservation.ReservationStatus.ACTIVE)
                    .build();
            reservationRepository.save(reservation);

            eventProducer.publishInventoryReserved(inv, request.getOrderId());
            if (inv.getQuantityAvailable() == 0) {
                eventProducer.publishOutOfStock(inv);
            }
        }
        log.info("Reserved stock for orderId={} ({} items)", request.getOrderId(), request.getItems().size());
    }

    /**
     * Release a previously held reservation (order cancelled / payment failed).
     * Moves quantity back from {@code reserved} to {@code available}.
     */
    @Transactional
    public void releaseReservation(Long orderId) {
        List<StockReservation> reservations = reservationRepository
                .findByOrderIdAndStatus(orderId, StockReservation.ReservationStatus.ACTIVE);
        if (reservations.isEmpty()) {
            log.warn("No active reservations to release for orderId={}", orderId);
            return;
        }
        for (StockReservation reservation : reservations) {
            InventoryItem inv = resolveItem(reservation.getProductId(), reservation.getVariantId(), null);
            int prevAvailable = inv.getQuantityAvailable();
            int prevReserved = inv.getQuantityReserved();
            inv.setQuantityAvailable(prevAvailable + reservation.getQuantity());
            inv.setQuantityReserved(Math.max(0, prevReserved - reservation.getQuantity()));
            itemRepository.save(inv);

            recordMovement(inv, StockMovement.MovementType.RELEASE, reservation.getQuantity(),
                    prevAvailable, inv.getQuantityAvailable(),
                    "ORDER", orderId, "Release for cancelled order " + orderId);

            reservation.setStatus(StockReservation.ReservationStatus.RELEASED);
            reservationRepository.save(reservation);

            eventProducer.publishInventoryUpdated(inv);
        }
        log.info("Released reservations for orderId={} ({} items)", orderId, reservations.size());
    }

    /**
     * Confirm a reservation (payment succeeded): convert reserved stock into a
     * permanent OUT movement and mark the reservation USED.
     */
    @Transactional
    public void confirmReservation(Long orderId) {
        List<StockReservation> reservations = reservationRepository
                .findByOrderIdAndStatus(orderId, StockReservation.ReservationStatus.ACTIVE);
        if (reservations.isEmpty()) {
            log.warn("No active reservations to confirm for orderId={}", orderId);
            return;
        }
        for (StockReservation reservation : reservations) {
            InventoryItem inv = resolveItem(reservation.getProductId(), reservation.getVariantId(), null);
            int prevReserved = inv.getQuantityReserved();
            inv.setQuantityReserved(Math.max(0, prevReserved - reservation.getQuantity()));
            itemRepository.save(inv);

            recordMovement(inv, StockMovement.MovementType.OUT, reservation.getQuantity(),
                    prevReserved, inv.getQuantityReserved(),
                    "ORDER", orderId, "Sale for order " + orderId);

            reservation.setStatus(StockReservation.ReservationStatus.USED);
            reservationRepository.save(reservation);

            eventProducer.publishInventoryUpdated(inv);
        }
        log.info("Confirmed reservations for orderId={} ({} items)", orderId, reservations.size());
    }

    // ===================== Adjust / Restock =====================

    @Transactional
    public InventoryItemResponse adjustStock(AdjustStockRequest request) {
        InventoryItem inv = resolveItem(request.getProductId(), request.getVariantId(), request.getWarehouseId());
        int prev = inv.getQuantityAvailable();
        int next = prev + request.getQuantityDelta();
        if (next < 0) {
            throw BusinessException.badRequest("Adjustment would make quantity negative: " + next);
        }
        inv.setQuantityAvailable(next);
        if (request.getQuantityDelta() > 0) {
            inv.setLastRestockedAt(LocalDateTime.now());
        }
        itemRepository.save(inv);

        recordMovement(inv,
                request.getQuantityDelta() >= 0 ? StockMovement.MovementType.ADJUSTMENT : StockMovement.MovementType.ADJUSTMENT,
                request.getQuantityDelta(), prev, next,
                "MANUAL", request.getPerformedBy(),
                request.getReason() != null ? request.getReason() : "Manual adjustment");

        eventProducer.publishInventoryUpdated(inv);
        log.info("Adjusted stock for productId={}: {} -> {}", request.getProductId(), prev, next);
        return mapToResponse(inv);
    }

    // ===================== Helpers =====================

    private InventoryItem resolveItem(ReserveStockRequest.ReserveItemRequest item) {
        Long warehouseId = item.getWarehouseId();
        Optional<InventoryItem> opt = warehouseId != null
                ? itemRepository.findByProductIdAndVariantIdAndWarehouseId(
                        item.getProductId(), item.getVariantId(), warehouseId)
                : Optional.ofNullable(itemRepository.findByProductId(item.getProductId()).stream()
                        .findFirst().orElse(null));
        return opt.orElseThrow(() -> BusinessException.notFound("InventoryItem",
                "productId=" + item.getProductId()
                        + (item.getVariantId() != null ? ", variantId=" + item.getVariantId() : "")));
    }

    private InventoryItem resolveItem(Long productId, Long variantId, Long warehouseId) {
        return itemRepository.findByProductIdAndVariantIdAndWarehouseId(productId, variantId, warehouseId)
                .or(() -> itemRepository.findByProductId(productId).stream().findFirst())
                .orElseThrow(() -> BusinessException.notFound("InventoryItem", "productId=" + productId));
    }

    private void recordMovement(InventoryItem inv, StockMovement.MovementType type, int quantity,
                                int previousQty, int newQty, String referenceType, Long referenceId, String reason) {
        StockMovement movement = StockMovement.builder()
                .inventoryItemId(inv.getId())
                .type(type)
                .quantity(quantity)
                .previousQty(previousQty)
                .newQty(newQty)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .reason(reason)
                .build();
        movementRepository.save(movement);
    }

    private InventoryItemResponse mapToResponse(InventoryItem inv) {
        return InventoryItemResponse.builder()
                .id(inv.getId())
                .productId(inv.getProductId())
                .variantId(inv.getVariantId())
                .warehouseId(inv.getWarehouseId())
                .sku(inv.getSku())
                .quantityAvailable(inv.getQuantityAvailable())
                .quantityReserved(inv.getQuantityReserved())
                .sellable(inv.sellableQuantity())
                .reorderLevel(inv.getReorderLevel())
                .reorderQuantity(inv.getReorderQuantity())
                .lowStock(inv.getQuantityAvailable() <= inv.getReorderLevel())
                .lastRestockedAt(inv.getLastRestockedAt())
                .updatedAt(inv.getUpdatedAt())
                .build();
    }
}
