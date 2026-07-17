package com.ecommerce.order_service.service;

import com.commerceflow.common.dto.PageResponse;
import com.commerceflow.common.exception.BusinessException;
import com.ecommerce.order_service.dto.CreateOrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;
import com.ecommerce.order_service.entity.Order;
import com.ecommerce.order_service.repository.OrderRepository;
import com.ecommerce.order_service.repository.OrderStatusHistoryRepository;
import com.ecommerce.order_service.saga.OrderSagaOrchestrator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository statusHistoryRepository;
    private final OrderSagaOrchestrator sagaOrchestrator;

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        Order order = sagaOrchestrator.initiateSaga(request);
        return mapToResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> BusinessException.notFound("Order", orderId));
        return mapToResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderByNumber(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> BusinessException.notFound("Order", orderNumber));
        return mapToResponse(order);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getUserOrders(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Order> orders = orderRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return PageResponse.of(
                orders.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()),
                page, size, orders.getTotalElements()
        );
    }

    @Transactional
    public void cancelOrder(Long orderId, String reason) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> BusinessException.notFound("Order", orderId));

        if (order.getStatus() == Order.OrderStatus.CANCELLED) {
            throw BusinessException.conflict("Order is already cancelled");
        }

        if (order.getStatus() == Order.OrderStatus.DELIVERED ||
            order.getStatus() == Order.OrderStatus.COMPLETED) {
            throw BusinessException.badRequest("Cannot cancel a delivered or completed order");
        }

        orderRepository.cancelOrder(orderId, reason, java.time.LocalDateTime.now());
        log.info("Order cancelled: orderId={}, reason={}", orderId, reason);
    }

    @Transactional(readOnly = true)
    public List<String> getOrderTrackingHistory(Long orderId) {
        return statusHistoryRepository.findByOrderIdOrderByCreatedAtDesc(orderId, Pageable.unpaged())
                .stream()
                .map(h -> h.getCreatedAt() + " | " + h.getFromStatus() + " → " + h.getToStatus()
                        + (h.getReason() != null ? " | " + h.getReason() : ""))
                .collect(Collectors.toList());
    }

    private OrderResponse mapToResponse(Order order) {
        return OrderResponse.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .userId(order.getUserId())
                .status(order.getStatus().name())
                .currency(order.getCurrency())
                .subtotal(order.getSubtotal())
                .shippingCost(order.getShippingCost())
                .taxAmount(order.getTaxAmount())
                .discountAmount(order.getDiscountAmount())
                .grandTotal(order.getGrandTotal())
                .itemsCount(order.getItemsCount())
                .notes(order.getNotes())
                .placedAt(order.getPlacedAt())
                .paidAt(order.getPaidAt())
                .shippedAt(order.getShippedAt())
                .deliveredAt(order.getDeliveredAt())
                .createdAt(order.getCreatedAt())
                .items(order.getItems().stream()
                        .map(item -> OrderResponse.OrderItemResponse.builder()
                                .id(item.getId())
                                .productId(item.getProductId())
                                .variantId(item.getVariantId())
                                .sku(item.getSku())
                                .productName(item.getProductName())
                                .productImage(item.getProductImage())
                                .quantity(item.getQuantity())
                                .unitPrice(item.getUnitPrice())
                                .totalPrice(item.getTotalPrice())
                                .build())
                        .collect(Collectors.toList()))
                .shippingDetails(order.getShippingDetails() != null
                        ? OrderResponse.ShippingDetailsResponse.builder()
                                .id(order.getShippingDetails().getId())
                                .recipientName(order.getShippingDetails().getRecipientName())
                                .streetAddress(order.getShippingDetails().getStreetAddress())
                                .apartmentSuite(order.getShippingDetails().getApartmentSuite())
                                .city(order.getShippingDetails().getCity())
                                .stateProvince(order.getShippingDetails().getStateProvince())
                                .postalCode(order.getShippingDetails().getPostalCode())
                                .country(order.getShippingDetails().getCountry())
                                .phone(order.getShippingDetails().getPhone())
                                .carrier(order.getShippingDetails().getCarrier())
                                .trackingNumber(order.getShippingDetails().getTrackingNumber())
                                .estimatedDelivery(order.getShippingDetails().getEstimatedDelivery())
                                .build()
                        : null)
                .build();
    }
}
