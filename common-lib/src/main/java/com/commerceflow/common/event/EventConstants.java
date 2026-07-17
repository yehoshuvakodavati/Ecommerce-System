package com.commerceflow.common.event;

/**
 * Kafka topic and event type constants used across all CommerceFlow services.
 */
public final class EventConstants {

    private EventConstants() {}

    // ===================== TOPICS =====================
    public static final String TOPIC_USER_CREATED = "user-created";
    public static final String TOPIC_USER_VERIFIED = "user-verified";
    public static final String TOPIC_USER_PROFILE_UPDATED = "user-profile-updated";

    public static final String TOPIC_PRODUCT_CREATED = "product-created";
    public static final String TOPIC_PRODUCT_UPDATED = "product-updated";
    public static final String TOPIC_PRODUCT_DELETED = "product-deleted";

    public static final String TOPIC_INVENTORY_UPDATED = "inventory-updated";
    public static final String TOPIC_INVENTORY_RESERVED = "inventory-reserved";
    public static final String TOPIC_INVENTORY_RESERVATION_FAILED = "inventory-reservation-failed";
    public static final String TOPIC_INVENTORY_OUT_OF_STOCK = "inventory-out-of-stock";

    public static final String TOPIC_CART_CREATED = "cart-created";
    public static final String TOPIC_CART_ITEM_ADDED = "cart-item-added";
    public static final String TOPIC_CART_ABANDONED = "cart-abandoned";

    public static final String TOPIC_ORDER_CREATED = "order-created";
    public static final String TOPIC_ORDER_CONFIRMED = "order-confirmed";
    public static final String TOPIC_ORDER_CANCELLED = "order-cancelled";
    public static final String TOPIC_SHIPMENT_CREATED = "shipment-created";
    public static final String TOPIC_SHIPMENT_DELIVERED = "shipment-delivered";

    public static final String TOPIC_PAYMENT_REQUESTED = "payment-requested";
    public static final String TOPIC_PAYMENT_SUCCESS = "payment-success";
    public static final String TOPIC_PAYMENT_FAILED = "payment-failed";
    public static final String TOPIC_PAYMENT_REFUNDED = "payment-refunded";

    public static final String TOPIC_NOTIFICATION_SEND = "notification-send";

    public static final String TOPIC_REVIEW_CREATED = "review-created";
    public static final String TOPIC_REVIEW_MODERATED = "review-moderated";

    public static final String TOPIC_SEARCH_INDEX_UPDATE = "search-index-update";
    public static final String TOPIC_ANALYTICS_EVENT = "analytics-event";

    // Dead Letter Queues
    public static final String DLQ_PREFIX = "dlq-";

    // ===================== EVENT TYPES =====================
    public static final String EVT_USER_CREATED = "com.commerceflow.events.UserCreated";
    public static final String EVT_USER_VERIFIED = "com.commerceflow.events.UserVerified";
    public static final String EVT_USER_PROFILE_UPDATED = "com.commerceflow.events.UserProfileUpdated";

    public static final String EVT_PRODUCT_CREATED = "com.commerceflow.events.ProductCreated";
    public static final String EVT_PRODUCT_UPDATED = "com.commerceflow.events.ProductUpdated";
    public static final String EVT_PRODUCT_DELETED = "com.commerceflow.events.ProductDeleted";

    public static final String EVT_CART_CREATED = "com.commerceflow.events.CartCreated";
    public static final String EVT_CART_ITEM_ADDED = "com.commerceflow.events.CartItemAdded";
    public static final String EVT_CART_ABANDONED = "com.commerceflow.events.CartAbandoned";

    public static final String EVT_INVENTORY_UPDATED = "com.commerceflow.events.InventoryUpdated";
    public static final String EVT_INVENTORY_RESERVED = "com.commerceflow.events.InventoryReserved";
    public static final String EVT_INVENTORY_RESERVATION_FAILED = "com.commerceflow.events.InventoryReservationFailed";
    public static final String EVT_INVENTORY_OUT_OF_STOCK = "com.commerceflow.events.InventoryOutOfStock";

    public static final String EVT_ORDER_CREATED = "com.commerceflow.events.OrderCreated";
    public static final String EVT_ORDER_CONFIRMED = "com.commerceflow.events.OrderConfirmed";
    public static final String EVT_ORDER_CANCELLED = "com.commerceflow.events.OrderCancelled";
    public static final String EVT_SHIPMENT_CREATED = "com.commerceflow.events.ShipmentCreated";
    public static final String EVT_SHIPMENT_DELIVERED = "com.commerceflow.events.ShipmentDelivered";

    public static final String EVT_PAYMENT_REQUESTED = "com.commerceflow.events.PaymentRequested";
    public static final String EVT_PAYMENT_SUCCESS = "com.commerceflow.events.PaymentSuccess";
    public static final String EVT_PAYMENT_FAILED = "com.commerceflow.events.PaymentFailed";
    public static final String EVT_PAYMENT_REFUNDED = "com.commerceflow.events.PaymentRefunded";

    public static final String EVT_NOTIFICATION_SEND = "com.commerceflow.events.NotificationSend";
    public static final String EVT_REVIEW_CREATED = "com.commerceflow.events.ReviewCreated";
    public static final String EVT_REVIEW_MODERATED = "com.commerceflow.events.ReviewModerated";

    public static final String EVT_SEARCH_INDEX_UPDATE = "com.commerceflow.events.SearchIndexUpdate";
    public static final String EVT_ANALYTICS_EVENT = "com.commerceflow.events.AnalyticsEvent";
}
