# CommerceFlow - Kafka Event Schemas

## Event Envelope (Common Wrapper)

All events are wrapped in a standard envelope:

```json
{
  "eventId": "uuid-v4",
  "eventType": "com.commerceflow.events.OrderCreated",
  "version": "1.0.0",
  "source": "order-service",
  "timestamp": "2024-06-20T12:34:56.789Z",
  "correlationId": "req-correlation-id",
  "payload": { ... }
}
```

---

## User Events

### user-created

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440000",
  "eventType": "com.commerceflow.events.UserCreated",
  "version": "1.0.0",
  "source": "auth-service",
  "timestamp": "2024-06-20T12:34:56.789Z",
  "correlationId": "signup-req-001",
  "payload": {
    "userId": 123,
    "email": "john.doe@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "phone": "+1234567890",
    "roles": ["CUSTOMER"],
    "registeredAt": "2024-06-20T12:34:56.789Z"
  }
}
```

### user-verified

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440001",
  "eventType": "com.commerceflow.events.UserVerified",
  "version": "1.0.0",
  "source": "auth-service",
  "timestamp": "2024-06-20T12:35:10.123Z",
  "correlationId": "verify-req-001",
  "payload": {
    "userId": 123,
    "email": "john.doe@example.com",
    "verifiedAt": "2024-06-20T12:35:10.123Z"
  }
}
```

### user-profile-updated

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440002",
  "eventType": "com.commerceflow.events.UserProfileUpdated",
  "version": "1.0.0",
  "source": "user-service",
  "timestamp": "2024-06-20T14:20:00.000Z",
  "correlationId": "profile-update-001",
  "payload": {
    "userId": 123,
    "changes": {
      "firstName": "John",
      "lastName": "Smith",
      "avatarUrl": "https://cdn.example.com/avatars/123.jpg"
    },
    "updatedAt": "2024-06-20T14:20:00.000Z"
  }
}
```

---

## Product Events

### product-created

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440010",
  "eventType": "com.commerceflow.events.ProductCreated",
  "version": "1.0.0",
  "source": "product-service",
  "timestamp": "2024-06-20T10:00:00.000Z",
  "correlationId": "product-create-001",
  "payload": {
    "productId": 1001,
    "sellerId": 50,
    "sku": "LAPTOP-001",
    "name": "Pro Laptop 15",
    "slug": "pro-laptop-15",
    "description": "High-performance laptop for professionals",
    "price": 1299.99,
    "comparePrice": 1499.99,
    "brandId": 10,
    "categoryIds": [1, 5, 12],
    "images": [
      {"url": "https://cdn.example.com/img/1001-1.jpg", "isPrimary": true},
      {"url": "https://cdn.example.com/img/1001-2.jpg", "isPrimary": false}
    ],
    "attributes": {
      "color": "Space Gray",
      "processor": "Intel i7",
      "ram": "16GB",
      "storage": "512GB SSD"
    },
    "isActive": true,
    "createdAt": "2024-06-20T10:00:00.000Z"
  }
}
```

### product-updated

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440011",
  "eventType": "com.commerceflow.events.ProductUpdated",
  "version": "1.0.0",
  "source": "product-service",
  "timestamp": "2024-06-20T11:30:00.000Z",
  "correlationId": "product-update-001",
  "payload": {
    "productId": 1001,
    "changes": {
      "price": 1199.99,
      "comparePrice": 1299.99,
      "isFeatured": true
    },
    "previousValues": {
      "price": 1299.99,
      "comparePrice": 1499.99,
      "isFeatured": false
    },
    "updatedAt": "2024-06-20T11:30:00.000Z"
  }
}
```

### product-deleted

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440012",
  "eventType": "com.commerceflow.events.ProductDeleted",
  "version": "1.0.0",
  "source": "product-service",
  "timestamp": "2024-06-20T12:00:00.000Z",
  "correlationId": "product-delete-001",
  "payload": {
    "productId": 1001,
    "deletedBy": 50,
    "reason": "Discontinued",
    "deletedAt": "2024-06-20T12:00:00.000Z"
  }
}
```

---

## Inventory Events

### inventory-updated

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440020",
  "eventType": "com.commerceflow.events.InventoryUpdated",
  "version": "1.0.0",
  "source": "inventory-service",
  "timestamp": "2024-06-20T13:15:00.000Z",
  "correlationId": "inv-update-001",
  "payload": {
    "inventoryItemId": 5001,
    "productId": 1001,
    "variantId": null,
    "warehouseId": 1,
    "previousQuantity": 50,
    "newQuantity": 75,
    "quantityReserved": 5,
    "movementType": "RESTOCK",
    "reason": "Supplier delivery",
    "updatedAt": "2024-06-20T13:15:00.000Z"
  }
}
```

### inventory-reserved

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440021",
  "eventType": "com.commerceflow.events.InventoryReserved",
  "version": "1.0.0",
  "source": "inventory-service",
  "timestamp": "2024-06-20T14:00:00.000Z",
  "correlationId": "order-1234",
  "payload": {
    "reservationId": 8001,
    "orderId": 1234,
    "items": [
      {
        "productId": 1001,
        "variantId": null,
        "quantity": 2,
        "unitPrice": 1199.99
      },
      {
        "productId": 1002,
        "variantId": 2001,
        "quantity": 1,
        "unitPrice": 49.99
      }
    ],
    "expiresAt": "2024-06-20T14:15:00.000Z",
    "reservedAt": "2024-06-20T14:00:00.000Z"
  }
}
```

### inventory-out-of-stock

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440022",
  "eventType": "com.commerceflow.events.InventoryOutOfStock",
  "version": "1.0.0",
  "source": "inventory-service",
  "timestamp": "2024-06-20T15:00:00.000Z",
  "correlationId": "inv-monitor-001",
  "payload": {
    "productId": 1001,
    "variantId": null,
    "warehouseId": 1,
    "currentQuantity": 0,
    "reorderLevel": 10,
    "reorderQuantity": 50,
    "lastRestockedAt": "2024-06-15T10:00:00.000Z",
    "alertedAt": "2024-06-20T15:00:00.000Z"
  }
}
```

---

## Cart Events

### cart-created

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440030",
  "eventType": "com.commerceflow.events.CartCreated",
  "version": "1.0.0",
  "source": "cart-service",
  "timestamp": "2024-06-20T09:00:00.000Z",
  "correlationId": "cart-session-001",
  "payload": {
    "cartId": 7001,
    "userId": 123,
    "sessionId": "sess-abc-123",
    "currency": "USD",
    "createdAt": "2024-06-20T09:00:00.000Z"
  }
}
```

### cart-item-added

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440031",
  "eventType": "com.commerceflow.events.CartItemAdded",
  "version": "1.0.0",
  "source": "cart-service",
  "timestamp": "2024-06-20T09:05:00.000Z",
  "correlationId": "cart-add-001",
  "payload": {
    "cartId": 7001,
    "itemId": 9001,
    "productId": 1001,
    "variantId": null,
    "productName": "Pro Laptop 15",
    "quantity": 1,
    "unitPrice": 1199.99,
    "addedAt": "2024-06-20T09:05:00.000Z"
  }
}
```

### cart-abandoned

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440032",
  "eventType": "com.commerceflow.events.CartAbandoned",
  "version": "1.0.0",
  "source": "cart-service",
  "timestamp": "2024-06-21T09:00:00.000Z",
  "correlationId": "cart-abandon-001",
  "payload": {
    "cartId": 7001,
    "userId": 123,
    "email": "john.doe@example.com",
    "items": [
      {
        "productId": 1001,
        "productName": "Pro Laptop 15",
        "quantity": 1,
        "unitPrice": 1199.99,
        "imageUrl": "https://cdn.example.com/img/1001-1.jpg"
      }
    ],
    "grandTotal": 1199.99,
    "currency": "USD",
    "abandonedAt": "2024-06-21T09:00:00.000Z"
  }
}
```

---

## Order Events

### order-created

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440040",
  "eventType": "com.commerceflow.events.OrderCreated",
  "version": "1.0.0",
  "source": "order-service",
  "timestamp": "2024-06-20T14:00:00.000Z",
  "correlationId": "checkout-1234",
  "payload": {
    "orderId": 1234,
    "orderNumber": "CF-20240620-1234",
    "userId": 123,
    "status": "CREATED",
    "currency": "USD",
    "subtotal": 1249.98,
    "shippingCost": 0.00,
    "taxAmount": 104.17,
    "discountAmount": 0.00,
    "grandTotal": 1354.15,
    "items": [
      {
        "productId": 1001,
        "variantId": null,
        "sku": "LAPTOP-001",
        "productName": "Pro Laptop 15",
        "quantity": 1,
        "unitPrice": 1199.99,
        "totalPrice": 1199.99
      },
      {
        "productId": 1002,
        "variantId": 2001,
        "sku": "MOUSE-001-BLK",
        "productName": "Wireless Mouse - Black",
        "quantity": 1,
        "unitPrice": 49.99,
        "totalPrice": 49.99
      }
    ],
    "shippingAddress": {
      "recipientName": "John Doe",
      "streetAddress": "123 Main Street",
      "city": "San Francisco",
      "stateProvince": "CA",
      "postalCode": "94102",
      "country": "US",
      "phone": "+14155551234"
    },
    "billingAddress": {
      "recipientName": "John Doe",
      "streetAddress": "123 Main Street",
      "city": "San Francisco",
      "stateProvince": "CA",
      "postalCode": "94102",
      "country": "US"
    },
    "createdAt": "2024-06-20T14:00:00.000Z"
  }
}
```

### order-confirmed

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440041",
  "eventType": "com.commerceflow.events.OrderConfirmed",
  "version": "1.0.0",
  "source": "order-service",
  "timestamp": "2024-06-20T14:05:30.000Z",
  "correlationId": "checkout-1234",
  "payload": {
    "orderId": 1234,
    "orderNumber": "CF-20240620-1234",
    "userId": 123,
    "status": "PAID",
    "paymentId": 5001,
    "grandTotal": 1354.15,
    "confirmedAt": "2024-06-20T14:05:30.000Z"
  }
}
```

### order-cancelled

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440042",
  "eventType": "com.commerceflow.events.OrderCancelled",
  "version": "1.0.0",
  "source": "order-service",
  "timestamp": "2024-06-20T14:02:00.000Z",
  "correlationId": "checkout-1235",
  "payload": {
    "orderId": 1235,
    "orderNumber": "CF-20240620-1235",
    "userId": 123,
    "reason": "Payment failed",
    "cancelledAt": "2024-06-20T14:02:00.000Z",
    "requiresRefund": false,
    "refundAmount": null
  }
}
```

### shipment-created

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440043",
  "eventType": "com.commerceflow.events.ShipmentCreated",
  "version": "1.0.0",
  "source": "order-service",
  "timestamp": "2024-06-21T10:00:00.000Z",
  "correlationId": "shipment-1234",
  "payload": {
    "orderId": 1234,
    "shipmentId": 6001,
    "carrier": "FedEx",
    "trackingNumber": "1234567890123",
    "items": [
      {"productId": 1001, "quantity": 1},
      {"productId": 1002, "quantity": 1}
    ],
    "estimatedDelivery": "2024-06-25T17:00:00.000Z",
    "shippedAt": "2024-06-21T10:00:00.000Z"
  }
}
```

### shipment-delivered

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440044",
  "eventType": "com.commerceflow.events.ShipmentDelivered",
  "version": "1.0.0",
  "source": "order-service",
  "timestamp": "2024-06-25T14:30:00.000Z",
  "correlationId": "delivery-1234",
  "payload": {
    "orderId": 1234,
    "shipmentId": 6001,
    "deliveredAt": "2024-06-25T14:30:00.000Z",
    "receivedBy": "Front desk"
  }
}
```

---

## Payment Events

### payment-requested

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440050",
  "eventType": "com.commerceflow.events.PaymentRequested",
  "version": "1.0.0",
  "source": "order-service",
  "timestamp": "2024-06-20T14:01:00.000Z",
  "correlationId": "checkout-1234",
  "payload": {
    "paymentId": 5001,
    "orderId": 1234,
    "userId": 123,
    "amount": 1354.15,
    "currency": "USD",
    "paymentMethod": "CREDIT_CARD",
    "paymentMethodId": 3001,
    "requestedAt": "2024-06-20T14:01:00.000Z"
  }
}
```

### payment-success

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440051",
  "eventType": "com.commerceflow.events.PaymentSuccess",
  "version": "1.0.0",
  "source": "payment-service",
  "timestamp": "2024-06-20T14:05:15.000Z",
  "correlationId": "checkout-1234",
  "payload": {
    "paymentId": 5001,
    "orderId": 1234,
    "userId": 123,
    "amount": 1354.15,
    "currency": "USD",
    "provider": "stripe",
    "providerTransactionId": "pi_3Oxxx...",
    "processedAt": "2024-06-20T14:05:15.000Z"
  }
}
```

### payment-failed

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440052",
  "eventType": "com.commerceflow.events.PaymentFailed",
  "version": "1.0.0",
  "source": "payment-service",
  "timestamp": "2024-06-20T14:03:00.000Z",
  "correlationId": "checkout-1235",
  "payload": {
    "paymentId": 5002,
    "orderId": 1235,
    "userId": 123,
    "amount": 1354.15,
    "currency": "USD",
    "errorCode": "card_declined",
    "errorMessage": "Your card was declined.",
    "declineCode": "insufficient_funds",
    "failedAt": "2024-06-20T14:03:00.000Z"
  }
}
```

### payment-refunded

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440053",
  "eventType": "com.commerceflow.events.PaymentRefunded",
  "version": "1.0.0",
  "source": "payment-service",
  "timestamp": "2024-06-27T10:00:00.000Z",
  "correlationId": "refund-1234",
  "payload": {
    "refundId": 4001,
    "paymentId": 5001,
    "orderId": 1234,
    "userId": 123,
    "amount": 1354.15,
    "currency": "USD",
    "reason": "Customer return",
    "providerRefundId": "re_3Oyyy...",
    "refundedAt": "2024-06-27T10:00:00.000Z"
  }
}
```

---

## Notification Events

### notification-send

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440060",
  "eventType": "com.commerceflow.events.NotificationSend",
  "version": "1.0.0",
  "source": "multiple-services",
  "timestamp": "2024-06-20T14:05:31.000Z",
  "correlationId": "checkout-1234",
  "payload": {
    "notificationId": 10001,
    "userId": 123,
    "channels": ["EMAIL", "PUSH"],
    "templateName": "order_confirmed",
    "subject": "Your order CF-20240620-1234 is confirmed!",
    "data": {
      "orderNumber": "CF-20240620-1234",
      "grandTotal": 1354.15,
      "currency": "USD",
      "items": [
        {"name": "Pro Laptop 15", "quantity": 1, "price": 1199.99}
      ]
    },
    "priority": "HIGH",
    "scheduledAt": null,
    "createdAt": "2024-06-20T14:05:31.000Z"
  }
}
```

---

## Review Events

### review-created

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440070",
  "eventType": "com.commerceflow.events.ReviewCreated",
  "version": "1.0.0",
  "source": "review-service",
  "timestamp": "2024-06-26T09:00:00.000Z",
  "correlationId": "review-submit-001",
  "payload": {
    "reviewId": 20001,
    "userId": 123,
    "productId": 1001,
    "orderId": 1234,
    "rating": 5,
    "title": "Excellent laptop!",
    "content": "Best laptop I've ever owned. Highly recommended.",
    "isVerifiedPurchase": true,
    "mediaUrls": [
      "https://cdn.example.com/reviews/20001-1.jpg"
    ],
    "createdAt": "2024-06-26T09:00:00.000Z"
  }
}
```

### review-moderated

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440071",
  "eventType": "com.commerceflow.events.ReviewModerated",
  "version": "1.0.0",
  "source": "admin-service",
  "timestamp": "2024-06-26T12:00:00.000Z",
  "correlationId": "moderation-001",
  "payload": {
    "reviewId": 20001,
    "previousStatus": "PENDING",
    "newStatus": "APPROVED",
    "moderatedBy": 1,
    "note": "Clean review, approved",
    "moderatedAt": "2024-06-26T12:00:00.000Z"
  }
}
```

---

## Search Events

### search-index-update

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440080",
  "eventType": "com.commerceflow.events.SearchIndexUpdate",
  "version": "1.0.0",
  "source": "product-service",
  "timestamp": "2024-06-20T11:30:01.000Z",
  "correlationId": "product-update-001",
  "payload": {
    "operation": "UPDATE",
    "productId": 1001,
    "document": {
      "name": "Pro Laptop 15",
      "slug": "pro-laptop-15",
      "description": "High-performance laptop for professionals",
      "price": 1199.99,
      "categoryNames": ["Electronics", "Laptops"],
      "brandName": "ProBrand",
      "avgRating": 4.5,
      "isActive": true
    },
    "updatedAt": "2024-06-20T11:30:01.000Z"
  }
}
```

---

## Analytics Events

### analytics-event

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440090",
  "eventType": "com.commerceflow.events.AnalyticsEvent",
  "version": "1.0.0",
  "source": "multiple-services",
  "timestamp": "2024-06-20T14:06:00.000Z",
  "correlationId": "page-view-001",
  "payload": {
    "eventType": "page_view",
    "userId": 123,
    "sessionId": "sess-abc-123",
    "pageUrl": "/products/1001",
    "productId": 1001,
    "metadata": {
      "referrer": "/search?q=laptop",
      "timeOnPage": 45,
      "scrollDepth": 80
    },
    "deviceType": "desktop",
    "browser": "Chrome",
    "os": "macOS",
    "country": "US",
    "ipAddress": "192.168.1.1",
    "eventTime": "2024-06-20T14:06:00.000Z"
  }
}
```

---

## Dead Letter Queue Events

Events that fail processing are sent to DLQ topics:
- `dlq-user-events`
- `dlq-product-events`
- `dlq-order-events`
- `dlq-payment-events`
- `dlq-notification-events`

DLQ event includes:
```json
{
  "originalEvent": { ... },
  "failureReason": "Connection timeout after 3 retries",
  "retryCount": 3,
  "firstFailureAt": "2024-06-20T14:05:35.000Z",
  "lastFailureAt": "2024-06-20T14:06:05.000Z",
  "consumerGroup": "order-service-group"
}
```
