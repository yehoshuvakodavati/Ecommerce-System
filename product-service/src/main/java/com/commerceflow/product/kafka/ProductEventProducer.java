package com.commerceflow.product.kafka;

import com.commerceflow.common.event.BaseEvent;
import com.commerceflow.common.event.EventConstants;
import com.commerceflow.common.event.ProductEvent;
import com.commerceflow.common.util.CorrelationIdGenerator;
import com.commerceflow.product.entity.Product;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Publishes product lifecycle events (created / updated / deleted) to Kafka.
 * Downstream consumers (search indexing, recommendation, analytics) use these
 * to keep their projections in sync with the product catalog.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishProductCreated(Product product, Long primaryCategoryId) {
        send(EventConstants.TOPIC_PRODUCT_CREATED, EventConstants.EVT_PRODUCT_CREATED, product, primaryCategoryId);
        log.info("Published product-created event for productId={}", product.getId());
    }

    public void publishProductUpdated(Product product, Long primaryCategoryId) {
        send(EventConstants.TOPIC_PRODUCT_UPDATED, EventConstants.EVT_PRODUCT_UPDATED, product, primaryCategoryId);
        log.info("Published product-updated event for productId={}", product.getId());
    }

    public void publishProductDeleted(Long productId) {
        ProductEvent payload = ProductEvent.builder()
                .productId(productId)
                .isActive(false)
                .updatedAt(Instant.now())
                .build();
        BaseEvent<ProductEvent> event = BaseEvent.of(
                EventConstants.EVT_PRODUCT_DELETED,
                "product-service",
                CorrelationIdGenerator.generate("product" + productId),
                payload
        );
        kafkaTemplate.send(EventConstants.TOPIC_PRODUCT_DELETED, String.valueOf(productId), event);
        log.info("Published product-deleted event for productId={}", productId);
    }

    private void send(String topic, String eventType, Product product, Long primaryCategoryId) {
        ProductEvent payload = ProductEvent.builder()
                .productId(product.getId())
                .sku(product.getSku())
                .name(product.getName())
                .slug(product.getSlug())
                .price(product.getPrice())
                .comparePrice(product.getComparePrice())
                .currency("USD")
                .isActive(product.getIsActive())
                .isFeatured(product.getIsFeatured())
                .brandId(product.getBrandId())
                .primaryCategoryId(primaryCategoryId)
                .updatedAt(Instant.now())
                .build();
        BaseEvent<ProductEvent> event = BaseEvent.of(
                eventType,
                "product-service",
                CorrelationIdGenerator.generate("product" + product.getId()),
                payload
        );
        kafkaTemplate.send(topic, String.valueOf(product.getId()), event);
    }
}
