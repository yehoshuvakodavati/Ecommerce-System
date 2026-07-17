package com.commerceflow.inventory.controller;

import com.commerceflow.common.dto.ApiResponse;
import com.commerceflow.inventory.dto.AdjustStockRequest;
import com.commerceflow.inventory.dto.InventoryItemResponse;
import com.commerceflow.inventory.dto.ReserveStockRequest;
import com.commerceflow.inventory.dto.StockLevelResponse;
import com.commerceflow.inventory.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping("/{productId}")
    public ResponseEntity<ApiResponse<StockLevelResponse>> getStock(@PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.success(inventoryService.getStock(productId)));
    }

    @GetMapping("/{productId}/warehouses")
    public ResponseEntity<ApiResponse<List<InventoryItemResponse>>> getStockByWarehouse(@PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.success(inventoryService.getStockByWarehouse(productId)));
    }

    @GetMapping("/low-stock")
    public ResponseEntity<ApiResponse<List<InventoryItemResponse>>> getLowStock() {
        return ResponseEntity.ok(ApiResponse.success(inventoryService.getLowStock()));
    }

    /**
     * Reserve stock for an order. Internal/admin-facing — the primary path is
     * the {@code order-created} Kafka consumer, but this endpoint supports
     * direct reservations (e.g. manual holds or tests).
     */
    @PostMapping("/reserve")
    public ResponseEntity<ApiResponse<Void>> reserveStock(@Valid @RequestBody ReserveStockRequest request) {
        log.info("Reserve stock request for orderId={}", request.getOrderId());
        inventoryService.reserveStock(request);
        return ResponseEntity.ok(ApiResponse.success(null, "Stock reserved successfully"));
    }

    @PostMapping("/release/{orderId}")
    public ResponseEntity<ApiResponse<Void>> releaseReservation(@PathVariable Long orderId) {
        log.info("Release reservation request for orderId={}", orderId);
        inventoryService.releaseReservation(orderId);
        return ResponseEntity.ok(ApiResponse.success(null, "Reservation released successfully"));
    }

    @PostMapping("/confirm/{orderId}")
    public ResponseEntity<ApiResponse<Void>> confirmReservation(@PathVariable Long orderId) {
        log.info("Confirm reservation request for orderId={}", orderId);
        inventoryService.confirmReservation(orderId);
        return ResponseEntity.ok(ApiResponse.success(null, "Reservation confirmed successfully"));
    }

    @PostMapping("/adjust")
    public ResponseEntity<ApiResponse<InventoryItemResponse>> adjustStock(@Valid @RequestBody AdjustStockRequest request) {
        log.info("Adjust stock request for productId={}", request.getProductId());
        return ResponseEntity.ok(ApiResponse.success(inventoryService.adjustStock(request)));
    }
}
