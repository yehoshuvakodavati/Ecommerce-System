package com.commerceflow.cart.kafka;

import com.commerceflow.common.event.BaseEvent;
import com.commerceflow.common.event.CartEvent;
import com.commerceflow.common.event.EventConstants;
import com.commerceflow.common.util.CorrelationIdGenerator;
import com.commerceflow.cart.entity.Cart;
import com.commerceflow.cart.entity.CartItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Publishes cart lifecycle events for analytics and recommendation services.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CartEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishCartCreated(Cart cart) {
        CartEvent payload = CartEvent.builder()
                .cartId(cart.getId())
                .userId(cart.getUserId())
                .sessionId(cart.getSessionId())
                .itemCount(0)
                .subtotal(BigDecimal.ZERO)
                .currency(cart.getCurrency())
                .eventTimestamp(Instant.now())
                .build();
        send(EventConstants.TOPIC_CART_CREATED, EventConstants.EVT_CART_CREATED, cart.getId(), payload);
        log.info("Published cart-created for cartId={}", cart.getId());
    }

    public void publishCartItemAdded(Cart cart, CartItem item) {
        CartEvent payload = CartEvent.builder()
                .cartId(cart.getId())
                .userId(cart.getUserId())
                .sessionId(cart.getSessionId())
                .itemCount(cart.getItems().size())
                .subtotal(cart.getSubtotal())
                .currency(cart.getCurrency())
                .productId(item.getProductId())
                .variantId(item.getVariantId())
                .quantity(item.getQuantity())
                .eventTimestamp(Instant.now())
                .build();
        send(EventConstants.TOPIC_CART_ITEM_ADDED, EventConstants.EVT_CART_ITEM_ADDED, cart.getId(), payload);
        log.info("Published cart-item-added for cartId={}, productId={}", cart.getId(), item.getProductId());
    }

    private void send(String topic, String eventType, Long key, CartEvent payload) {
        BaseEvent<CartEvent> event = BaseEvent.of(
                eventType,
                "cart-service",
                CorrelationIdGenerator.generate("cart" + key),
                payload
        );
        kafkaTemplate.send(topic, String.valueOf(key), event);
    }
}
