package com.ecommerce.order_service.saga;

import com.commerceflow.common.event.BaseEvent;
import com.commerceflow.common.event.EventConstants;
import com.commerceflow.common.event.OrderCreatedEvent;
import com.commerceflow.common.event.PaymentEvent;
import com.commerceflow.common.util.CorrelationIdGenerator;
import com.ecommerce.order_service.dto.CreateOrderRequest;
import com.ecommerce.order_service.entity.Order;
import com.ecommerce.order_service.entity.OrderItem;
import com.ecommerce.order_service.entity.ShippingDetails;
import com.ecommerce.order_service.repository.OrderRepository;
import com.ecommerce.order_service.repository.OrderStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Orchestrates the order saga pattern for distributed transactions.
 *
 * <p>Saga Flow:
 * <ol>
 *   <li>Create Order (local) → emit order-created</li>
 *   <li>Wait for inventory-reserved or inventory-failed</li>
 *   <li>If reserved → emit payment-requested</li>
 *   <li>Wait for payment-success or payment-failed</li>
 *   <li>If payment-success → emit inventory-deduct → order-confirmed</li>
 *   <li>If any step fails → execute compensating transactions</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderSagaOrchestrator {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository statusHistoryRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String ORDER_PREFIX = "CF-";

    /**
     * Step 1: Create the order locally and publish order-created event.
     */
    @Transactional
    public Order initiateSaga(CreateOrderRequest request) {
        // Calculate totals
        BigDecimal subtotal = request.getItems().stream()
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal taxAmount = subtotal.multiply(new BigDecimal("0.08")); // 8% tax example
        BigDecimal grandTotal = subtotal.add(taxAmount);

        // Create order entity
        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .userId(request.getUserId())
                .status(Order.OrderStatus.CREATED)
                .currency(request.getCurrency())
                .subtotal(subtotal)
                .shippingCost(BigDecimal.ZERO)
                .taxAmount(taxAmount)
                .discountAmount(BigDecimal.ZERO)
                .grandTotal(grandTotal)
                .itemsCount(request.getItems().size())
                .notes(request.getNotes())
                .placedAt(LocalDateTime.now())
                .build();

        // Add items
        for (CreateOrderRequest.OrderItemRequest itemReq : request.getItems()) {
            OrderItem item = OrderItem.builder()
                    .productId(itemReq.getProductId())
                    .variantId(itemReq.getVariantId())
                    .sku(itemReq.getSku())
                    .productName(itemReq.getProductName())
                    .productImage(itemReq.getProductImage())
                    .quantity(itemReq.getQuantity())
                    .unitPrice(itemReq.getUnitPrice())
                    .totalPrice(itemReq.getUnitPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity())))
                    .build();
            order.addItem(item);
        }

        // Add shipping details
        if (request.getShippingAddress() != null) {
            ShippingDetails shipping = ShippingDetails.builder()
                    .order(order)
                    .recipientName(request.getShippingAddress().getRecipientName())
                    .streetAddress(request.getShippingAddress().getStreetAddress())
                    .apartmentSuite(request.getShippingAddress().getApartmentSuite())
                    .city(request.getShippingAddress().getCity())
                    .stateProvince(request.getShippingAddress().getStateProvince())
                    .postalCode(request.getShippingAddress().getPostalCode())
                    .country(request.getShippingAddress().getCountry())
                    .phone(request.getShippingAddress().getPhone())
                    .build();
            order.setShippingDetails(shipping);
        }

        Order savedOrder = orderRepository.save(order);
        log.info("Saga initiated: orderId={}, orderNumber={}", savedOrder.getId(), savedOrder.getOrderNumber());

        // Record status history
        recordStatusChange(savedOrder, null, Order.OrderStatus.CREATED, "Order created");

        // Publish order-created event to Kafka
        publishOrderCreated(savedOrder, request);

        return savedOrder;
    }

    /**
     * Step 2: Handle inventory reservation result.
     */
    @Transactional
    public void onInventoryReserved(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalStateException("Order not found: " + orderId));

        if (order.getStatus() != Order.OrderStatus.CREATED) {
            log.warn("Unexpected status for inventory-reserved: orderId={}, status={}", orderId, order.getStatus());
            return;
        }

        order.setStatus(Order.OrderStatus.PAYMENT_PENDING);
        orderRepository.save(order);

        recordStatusChange(order, Order.OrderStatus.CREATED, Order.OrderStatus.PAYMENT_PENDING,
                "Inventory reserved, awaiting payment");

        // Publish payment-requested event
        publishPaymentRequested(order);
        log.info("Payment requested for order: {}", orderId);
    }

    /**
     * Compensation: Inventory reservation failed.
     */
    @Transactional
    public void onInventoryReservationFailed(Long orderId, String reason) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalStateException("Order not found: " + orderId));

        orderRepository.cancelOrder(orderId, "Inventory unavailable: " + reason, LocalDateTime.now());
        recordStatusChange(order, order.getStatus(), Order.OrderStatus.CANCELLED,
                "Inventory reservation failed: " + reason);

        log.info("Order cancelled due to inventory failure: orderId={}, reason={}", orderId, reason);
    }

    /**
     * Step 3: Handle payment success.
     */
    @Transactional
    public void onPaymentSuccess(Long orderId, Long paymentId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalStateException("Order not found: " + orderId));

        if (order.getStatus() != Order.OrderStatus.PAYMENT_PENDING) {
            log.warn("Unexpected status for payment-success: orderId={}, status={}", orderId, order.getStatus());
            return;
        }

        order.setStatus(Order.OrderStatus.PAID);
        order.setPaidAt(LocalDateTime.now());
        orderRepository.save(order);

        recordStatusChange(order, Order.OrderStatus.PAYMENT_PENDING, Order.OrderStatus.PAID,
                "Payment successful, paymentId=" + paymentId);

        // Publish order-confirmed event
        publishOrderConfirmed(order);
        log.info("Order confirmed: orderId={}, paymentId={}", orderId, paymentId);
    }

    /**
     * Compensation: Payment failed.
     */
    @Transactional
    public void onPaymentFailed(Long orderId, String errorCode, String errorMessage) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalStateException("Order not found: " + orderId));

        // Release inventory reservation (emit event)
        publishReleaseInventory(order);

        orderRepository.cancelOrder(orderId, "Payment failed: " + errorMessage, LocalDateTime.now());
        recordStatusChange(order, order.getStatus(), Order.OrderStatus.CANCELLED,
                "Payment failed: " + errorCode + " - " + errorMessage);

        log.info("Order cancelled due to payment failure: orderId={}, reason={}", orderId, errorMessage);
    }

    /**
     * Step 4: Handle shipment creation.
     */
    @Transactional
    public void onShipmentCreated(Long orderId, String carrier, String trackingNumber) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalStateException("Order not found: " + orderId));

        order.setStatus(Order.OrderStatus.SHIPPED);
        order.setShippedAt(LocalDateTime.now());

        if (order.getShippingDetails() != null) {
            order.getShippingDetails().setCarrier(carrier);
            order.getShippingDetails().setTrackingNumber(trackingNumber);
            order.getShippingDetails().setShippedAt(LocalDateTime.now());
        }

        orderRepository.save(order);
        recordStatusChange(order, Order.OrderStatus.PROCESSING, Order.OrderStatus.SHIPPED,
                "Shipped via " + carrier + ", tracking=" + trackingNumber);

        publishShipmentCreated(order, carrier, trackingNumber);
        log.info("Order shipped: orderId={}, carrier={}, tracking={}", orderId, carrier, trackingNumber);
    }

    private void publishOrderCreated(Order order, CreateOrderRequest request) {
        var items = order.getItems().stream()
                .map(item -> OrderCreatedEvent.OrderItemPayload.builder()
                        .productId(item.getProductId())
                        .variantId(item.getVariantId())
                        .sku(item.getSku())
                        .productName(item.getProductName())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .totalPrice(item.getTotalPrice())
                        .build())
                .collect(Collectors.toList());

        var shippingAddr = OrderCreatedEvent.AddressPayload.builder()
                .recipientName(request.getShippingAddress().getRecipientName())
                .streetAddress(request.getShippingAddress().getStreetAddress())
                .apartmentSuite(request.getShippingAddress().getApartmentSuite())
                .city(request.getShippingAddress().getCity())
                .stateProvince(request.getShippingAddress().getStateProvince())
                .postalCode(request.getShippingAddress().getPostalCode())
                .country(request.getShippingAddress().getCountry())
                .phone(request.getShippingAddress().getPhone())
                .build();

        var billingAddr = request.getBillingAddress() != null
                ? OrderCreatedEvent.AddressPayload.builder()
                        .recipientName(request.getBillingAddress().getRecipientName())
                        .streetAddress(request.getBillingAddress().getStreetAddress())
                        .city(request.getBillingAddress().getCity())
                        .stateProvince(request.getBillingAddress().getStateProvince())
                        .postalCode(request.getBillingAddress().getPostalCode())
                        .country(request.getBillingAddress().getCountry())
                        .build()
                : shippingAddr;

        var payload = OrderCreatedEvent.builder()
                .orderId(order.getId())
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
                .items(items)
                .shippingAddress(shippingAddr)
                .billingAddress(billingAddr)
                .createdAt(java.time.Instant.now())
                .build();

        BaseEvent<OrderCreatedEvent> event = BaseEvent.of(
                EventConstants.EVT_ORDER_CREATED,
                "order-service",
                CorrelationIdGenerator.generate("order" + order.getId()),
                payload
        );

        kafkaTemplate.send(EventConstants.TOPIC_ORDER_CREATED, String.valueOf(order.getId()), event);
    }

    private void publishPaymentRequested(Order order) {
        var payload = PaymentEvent.builder()
                .orderId(order.getId())
                .userId(order.getUserId())
                .amount(order.getGrandTotal())
                .currency(order.getCurrency())
                .eventTimestamp(java.time.Instant.now())
                .build();

        BaseEvent<PaymentEvent> event = BaseEvent.of(
                EventConstants.EVT_PAYMENT_REQUESTED,
                "order-service",
                CorrelationIdGenerator.generate("payment" + order.getId()),
                payload
        );

        kafkaTemplate.send(EventConstants.TOPIC_PAYMENT_REQUESTED, String.valueOf(order.getId()), event);
    }

    private void publishOrderConfirmed(Order order) {
        var payload = java.util.Map.of(
                "orderId", order.getId(),
                "orderNumber", order.getOrderNumber(),
                "userId", order.getUserId(),
                "status", "PAID",
                "grandTotal", order.getGrandTotal(),
                "confirmedAt", java.time.Instant.now().toString()
        );

        BaseEvent<Object> event = BaseEvent.of(
                EventConstants.EVT_ORDER_CONFIRMED,
                "order-service",
                CorrelationIdGenerator.generate("confirm" + order.getId()),
                payload
        );

        kafkaTemplate.send(EventConstants.TOPIC_ORDER_CONFIRMED, String.valueOf(order.getId()), event);
    }

    private void publishReleaseInventory(Order order) {
        var items = order.getItems().stream()
                .map(item -> java.util.Map.of(
                        "productId", item.getProductId(),
                        "variantId", item.getVariantId(),
                        "quantity", item.getQuantity()
                ))
                .collect(Collectors.toList());

        var payload = java.util.Map.of("orderId", order.getId(), "items", items);
        // This would go to inventory service to release reservations
        log.info("Publishing inventory release for order: {}", order.getId());
    }

    private void publishShipmentCreated(Order order, String carrier, String trackingNumber) {
        var payload = java.util.Map.of(
                "orderId", order.getId(),
                "shipmentId", java.util.UUID.randomUUID().toString(),
                "carrier", carrier,
                "trackingNumber", trackingNumber,
                "shippedAt", java.time.Instant.now().toString()
        );

        BaseEvent<Object> event = BaseEvent.of(
                EventConstants.EVT_SHIPMENT_CREATED,
                "order-service",
                CorrelationIdGenerator.generate("ship" + order.getId()),
                payload
        );

        kafkaTemplate.send(EventConstants.TOPIC_SHIPMENT_CREATED, String.valueOf(order.getId()), event);
    }

    private void recordStatusChange(Order order, Order.OrderStatus from, Order.OrderStatus to, String reason) {
        var history = com.ecommerce.order_service.entity.OrderStatusHistory.builder()
                .order(order)
                .fromStatus(from != null ? from.name() : null)
                .toStatus(to.name())
                .reason(reason)
                .build();
        statusHistoryRepository.save(history);
    }

    private String generateOrderNumber() {
        return ORDER_PREFIX + java.time.LocalDate.now().toString().replace("-", "")
                + "-" + System.currentTimeMillis() % 10000;
    }
}
