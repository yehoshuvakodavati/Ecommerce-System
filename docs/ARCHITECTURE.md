# CommerceFlow - Enterprise E-Commerce Platform Architecture

## Table of Contents
1. [High-Level System Design](#1-high-level-system-design)
2. [Microservices Architecture](#2-microservices-architecture)
3. [Database Design](#3-database-design)
4. [Event-Driven Architecture (Kafka)](#4-event-driven-architecture)
5. [Authentication & Security](#5-authentication--security)
6. [Order Flow (Saga Pattern)](#6-order-flow)
7. [Caching Strategy](#7-caching-strategy)
8. [Recommendation Engine](#8-recommendation-engine)
9. [Deployment Architecture](#9-deployment-architecture)
10. [Observability](#10-observability)
11. [Development Roadmap](#11-development-roadmap)

---

## 1. High-Level System Design

```
                    ┌─────────────────────────────────────────────┐
                    │           CLIENT LAYER                       │
                    │  Web App  │  Mobile App  │  Admin Portal    │
                    └───────────┴──────────────┴──────────────────┘
                                    │
                    ┌───────────────▼─────────────────────────────┐
                    │           CDN / WAF                          │
                    │         CloudFront / Cloudflare              │
                    └───────────────┬─────────────────────────────┘
                                    │
                    ┌───────────────▼─────────────────────────────┐
                    │         API GATEWAY                          │
                    │    Rate Limiting │ Auth │ Routing │ SSL      │
                    └───────────────┬─────────────────────────────┘
                                    │
            ┌───────────────────────┼───────────────────────┐
            │                       │                       │
    ┌───────▼────────┐  ┌──────────▼─────────┐  ┌──────────▼────────┐
    │  Auth Service  │  │ Discovery Server   │  │ Config Server     │
    │  (Port 8081)   │  │ (Eureka 8761)      │  │ (Port 8888)       │
    └───────┬────────┘  └────────────────────┘  └───────────────────┘
            │
    ┌───────┴─────────────────────────────────────────────────────────────┐
    │                      SERVICE MESH (Kafka Topics)                     │
    │                                                                      │
    │  ┌────────────┐  ┌────────────┐  ┌────────────┐  ┌────────────┐   │
    │  │  User      │  │  Product   │  │  Inventory │  │    Cart    │   │
    │  │ (8082)     │  │ (8083)     │  │ (8084)     │  │ (8085)     │   │
    │  └────┬───────┘  └────┬───────┘  └────┬───────┘  └────┬───────┘   │
    │       │               │               │               │            │
    │  ┌────▼───────┐  ┌────▼───────┐  ┌────▼───────┐  ┌────▼───────┐  │
    │  │  Order     │  │  Payment   │  │Notification│  │   Review   │  │
    │  │ (8086)     │  │ (8087)     │  │ (8088)     │  │ (8089)     │  │
    │  └────┬───────┘  └────┬───────┘  └────────────┘  └────────────┘  │
    │       │               │                                           │
    │  ┌────▼───────┐  ┌────▼───────┐  ┌────────────┐  ┌────────────┐  │
    │  │Recommend.  │  │  Analytics │  │   Admin    │  │   Seller   │  │
    │  │ (8090)     │  │ (8091)     │  │ (8092)     │  │ (8093)     │  │
    │  └────────────┘  └────────────┘  └────────────┘  └────────────┘  │
    │                                                                    │
    └────────────────────────────────────────────────────────────────────┘
            │
    ┌───────▼─────────────────────────────────────────────────────────┐
    │                    DATA & MESSAGING LAYER                        │
    │                                                                  │
    │  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐  │
    │  │ PostgreSQL   │  │    Redis     │  │  Apache Kafka        │  │
    │  │ (Per Service)│  │   (Cluster)  │  │  (3 Brokers)         │  │
    │  └──────────────┘  └──────────────┘  └──────────────────────┘  │
    │                                                                  │
    │  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐  │
    │  │ Elasticsearch│  │ MinIO/S3     │  │  ZooKeeper           │  │
    │  │ (Search)     │  │ (Images)     │  │  (Coordination)      │  │
    │  └──────────────┘  └──────────────┘  └──────────────────────┘  │
    └──────────────────────────────────────────────────────────────────┘
            │
    ┌───────▼─────────────────────────────────────────────────────────┐
    │                    OBSERVABILITY LAYER                           │
    │                                                                  │
    │  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐  │
    │  │ Prometheus   │  │   Grafana    │  │  ELK Stack           │  │
    │  │ (Metrics)    │  │ (Dashboards) │  │  (Logs)              │  │
    │  └──────────────┘  └──────────────┘  └──────────────────────┘  │
    │                                                                  │
    │  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐  │
    │  │  Jaeger      │  │  Alertmanager│  │  Health Checks       │  │
    │  │ (Tracing)    │  │ (Alerts)     │  │  (Actuator)          │  │
    │  └──────────────┘  └──────────────┘  └──────────────────────┘  │
    └──────────────────────────────────────────────────────────────────┘
```

---

## 2. Microservices Architecture

### Service Registry & Discovery
- **Eureka Server** (Port 8761): Service discovery and health monitoring
- Services register on startup and heartbeat every 30s
- Circuit breaker via Resilience4j

### 2.1 API Gateway (Port 8080)

**Responsibilities:**
- Single entry point for all client requests
- Request routing and load balancing
- Rate limiting (bucket4j/redis)
- Authentication verification (JWT validation)
- SSL termination
- Request/Response transformation
- CORS configuration
- API versioning

**Tech Stack:** Spring Cloud Gateway, Redis Rate Limiter

**Routes:**
```
/auth/**          → Auth Service (8081)
/users/**         → User Service (8082)
/products/**      → Product Service (8083)
/inventory/**     → Inventory Service (8084)
/cart/**          → Cart Service (8085)
/orders/**        → Order Service (8086)
/payments/**      → Payment Service (8087)
/notifications/** → Notification Service (8088)
/reviews/**       → Review Service (8089)
/recommendations/** → Recommendation Service (8090)
/analytics/**     → Analytics Service (8091)
/admin/**         → Admin Service (8092)
/seller/**        → Seller Service (8093)
```

**Filters:**
- `JwtAuthenticationFilter`: Validates JWT tokens
- `RateLimitingFilter`: API rate limiting per user/tier
- `RequestLoggingFilter`: Request/response logging
- `CorrelationIdFilter`: Distributed tracing correlation ID

---

### 2.2 Auth Service (Port 8081)

**Responsibilities:**
- User registration & login
- JWT token generation & validation
- Token refresh
- Password reset
- Email verification
- OAuth2 integration (Google, GitHub)
- RBAC enforcement endpoints

**REST APIs:**
```
POST /auth/signup                 → Register new user
POST /auth/login                  → Authenticate & get tokens
POST /auth/refresh                → Refresh access token
POST /auth/logout                 → Invalidate tokens
POST /auth/forgot-password        → Initiate password reset
POST /auth/reset-password         → Complete password reset
POST /auth/verify-email           → Verify email address
GET  /auth/me                     → Get current user info
GET  /auth/public-key             → Get JWT public key
```

**Database:** `auth_db`

**Tables:**
- `users`: Core user accounts
- `refresh_tokens`: Token whitelist/blacklist
- `password_reset_tokens`: Reset flow
- `email_verifications`: Verification tokens
- `roles`: Role definitions
- `user_roles`: Many-to-many mapping
- `permissions`: Fine-grained permissions
- `role_permissions`: Role-permission mapping

**Security:**
- BCrypt password hashing (cost factor 12)
- RSA-256 JWT signing (asymmetric keys)
- Access Token: 15 min TTL
- Refresh Token: 7 days TTL, rotating
- Rate limiting: 5 login attempts per IP/minute

---

### 2.3 User Service (Port 8082)

**Responsibilities:**
- User profile management
- Address management
- Preferences & settings
- User activity tracking
- Profile enrichment

**REST APIs:**
```
GET    /users/{id}                → Get user profile
PUT    /users/{id}                → Update profile
DELETE /users/{id}                → Soft delete account
GET    /users/{id}/addresses      → List addresses
POST   /users/{id}/addresses      → Add address
PUT    /users/{id}/addresses/{aid}→ Update address
DELETE /users/{id}/addresses/{aid}→ Remove address
GET    /users/{id}/preferences    → Get preferences
PUT    /users/{id}/preferences    → Update preferences
GET    /users/search?q=            → Search users (admin)
```

**Database:** `user_db`

**Tables:**
- `user_profiles`: Extended user data
- `addresses`: Shipping/billing addresses
- `user_preferences`: Settings & preferences
- `user_activity_logs`: Audit trail

---

### 2.4 Product Service (Port 8083)

**Responsibilities:**
- Product catalog management
- Category hierarchy
- Product attributes & variants
- Image storage (MinIO/S3)
- Search indexing (Elasticsearch)
- SEO metadata

**REST APIs:**
```
GET    /products                   → List products (paginated, filterable)
GET    /products/{id}              → Get product details
POST   /products                   → Create product (seller/admin)
PUT    /products/{id}              → Update product
DELETE /products/{id}              → Delete product
GET    /products/search?q=         → Full-text search
GET    /products/categories        → List categories
GET    /products/categories/{id}   → Category with products
POST   /products/{id}/variants     → Add variant
GET    /products/featured          → Featured products
GET    /products/trending          → Trending products
```

**Database:** `product_db`

**Tables:**
- `products`: Core product data
- `categories`: Category hierarchy (self-referencing)
- `product_categories`: Product-category mapping
- `product_variants`: Size, color, etc.
- `product_attributes`: Key-value specs
- `product_images`: Image metadata
- `brands`: Brand information
- `seo_metadata`: SEO fields

**Search Strategy:**
- Full-text search via Elasticsearch
- Product catalog cached in Redis (TTL: 1 hour)
- Individual product cache (TTL: 30 min)
- Cache invalidation on product update

---

### 2.5 Inventory Service (Port 8084)

**Responsibilities:**
- Stock level management
- Reservation system (during checkout)
- Stock alerts & thresholds
- Warehouse management
- Stock movement tracking

**REST APIs:**
```
GET    /inventory/{productId}      → Get stock level
POST   /inventory/{productId}/reserve → Reserve stock
POST   /inventory/{productId}/release  → Release reservation
POST   /inventory/{productId}/deduct   → Confirm deduction
POST   /inventory/{productId}/restock  → Add stock
GET    /inventory/low-stock        → Low stock alerts
GET    /inventory/movements/{pid}  → Stock movement history
POST   /inventory/bulk-update      → Bulk stock update
```

**Database:** `inventory_db`

**Tables:**
- `inventory_items`: Current stock levels
- `stock_reservations`: Active reservations
- `stock_movements`: Audit log of changes
- `warehouses`: Warehouse locations
- `inventory_thresholds`: Alert configurations

**Concurrency:**
- Optimistic locking with `@Version`
- Reservation expiry: 15 minutes
- Saga pattern for distributed transactions

---

### 2.6 Cart Service (Port 8085)

**Responsibilities:**
- Shopping cart management
- Guest cart support
- Cart merging (guest → logged in)
- Price calculation
- Cart abandonment tracking

**REST APIs:**
```
GET    /cart                        → Get current cart
POST   /cart/items                  → Add item to cart
PUT    /cart/items/{itemId}         → Update item quantity
DELETE /cart/items/{itemId}         → Remove item
DELETE /cart                        → Clear cart
GET    /cart/summary                → Cart summary & totals
POST   /cart/merge                  → Merge guest cart
GET    /cart/abandoned              → Abandoned carts (admin)
```

**Database:** `cart_db`

**Tables:**
- `carts`: Cart headers
- `cart_items`: Line items
- `cart_coupons`: Applied coupons
- `cart_abandonment_logs`: Tracking data

**Strategy:**
- Active carts: Redis (TTL: 7 days)
- Converted carts: Persisted to DB
- Guest carts: Session + Redis

---

### 2.7 Order Service (Port 8086)

**Responsibilities:**
- Order lifecycle management
- Order state machine
- Distributed transaction orchestration (Saga)
- Order history & audit
- Invoice generation

**Order States:**
```
CREATED → VALIDATING → PAYMENT_PENDING → PAID → PROCESSING → SHIPPED → DELIVERED → COMPLETED
   ↓           ↓              ↓            ↓         ↓           ↓
CANCELLED   FAILED      PAYMENT_FAILED  REFUNDED  RETURNED   LOST
```

**REST APIs:**
```
POST   /orders                    → Create order (triggers saga)
GET    /orders/{id}               → Get order details
GET    /orders                    → List user orders
PUT    /orders/{id}/cancel        → Cancel order
GET    /orders/{id}/tracking      → Track order status
GET    /orders/{id}/invoice       → Download invoice
POST   /orders/{id}/return        → Initiate return
GET    /orders/admin/all          → All orders (admin)
PUT    /orders/{id}/status        → Update status (admin)
```

**Database:** `order_db`

**Tables:**
- `orders`: Order headers
- `order_items`: Line items (denormalized for history)
- `order_status_history`: State transitions
- `shipping_details`: Delivery info
- `returns`: Return requests
- `invoices`: Invoice metadata

**Saga Pattern:**
Orchestration-based saga with compensation:
1. Create order → emit `order-created`
2. Inventory validates & reserves → emit `inventory-reserved`/`inventory-failed`
3. Payment processes → emit `payment-success`/`payment-failed`
4. Inventory deducts → emit `inventory-deducted`
5. Order confirms → emit `order-confirmed`

Compensation on failure:
- If inventory fails: cancel order
- If payment fails: release inventory reservation, cancel order
- If deduction fails: refund payment, release reservation

---

### 2.8 Payment Service (Port 8087)

**Responsibilities:**
- Payment processing
- Multiple payment methods (card, wallet, COD)
- Refund processing
- Transaction logging
- Fraud detection (basic)
- Stripe/Razorpay integration

**REST APIs:**
```
POST   /payments                   → Initiate payment
GET    /payments/{id}              → Get payment status
POST   /payments/{id}/refund       → Process refund
GET    /payments/methods            → List payment methods
POST   /payments/setup-intent       → Setup saved card
GET    /payments/transactions       → Transaction history
POST   /payments/webhook            → Payment provider webhook
```

**Database:** `payment_db`

**Tables:**
- `payments`: Payment records
- `payment_methods`: Saved methods
- `transactions`: Detailed transaction log
- `refunds`: Refund records
- `fraud_checks`: Risk assessment

---

### 2.9 Notification Service (Port 8088)

**Responsibilities:**
- Multi-channel notifications (email, SMS, push)
- Template management
- Notification preferences
- Delivery tracking
- Batch processing

**REST APIs:**
```
POST   /notifications/send         → Send notification
GET    /notifications              → User notification history
PUT    /notifications/{id}/read    → Mark as read
DELETE /notifications/{id}         → Delete notification
GET    /notifications/preferences   → Get preferences
PUT    /notifications/preferences   → Update preferences
POST   /notifications/templates    → Manage templates (admin)
```

**Database:** `notification_db`

**Tables:**
- `notifications`: Sent notifications
- `notification_templates`: Templates
- `notification_preferences`: User channel prefs
- `delivery_logs`: Delivery tracking
- `email_queue`: Pending emails

---

### 2.10 Review Service (Port 8089)

**Responsibilities:**
- Product reviews & ratings
- Review moderation
- Helpful voting
- Review aggregation
- Photo/video attachments

**REST APIs:**
```
POST   /reviews                    → Create review
GET    /reviews/product/{pid}      → Product reviews
GET    /reviews/{id}               → Review details
PUT    /reviews/{id}              → Update review
DELETE /reviews/{id}              → Delete review
POST   /reviews/{id}/helpful       → Mark helpful
GET    /reviews/user/{uid}         → User reviews
PUT    /reviews/{id}/moderate      → Moderate (admin)
GET    /reviews/pending            → Pending moderation
```

**Database:** `review_db`

**Tables:**
- `reviews`: Review content
- `review_votes`: Helpful votes
- `review_media`: Attached media
- `review_moderation_queue`: Moderation status
- `aggregated_ratings`: Pre-computed stats

---

### 2.11 Recommendation Service (Port 8090)

**Responsibilities:**
- Similar products
- Frequently bought together
- Trending products
- Personalized recommendations
- Collaborative filtering
- Content-based filtering

**REST APIs:**
```
GET    /recommendations/similar/{pid}      → Similar products
GET    /recommendations/together/{pid}     → Bought together
GET    /recommendations/trending           → Trending now
GET    /recommendations/personalized       → For you (requires auth)
GET    /recommendations/category/{cid}     → Category recommendations
GET    /recommendations/homepage           → Homepage mix
POST   /recommendations/feedback           → User feedback on recs
```

**Database:** `recommendation_db`

**Tables:**
- `user_product_interactions`: Views, purchases, clicks
- `product_similarities`: Pre-computed similarity scores
- `frequent_itemsets`: Association rules
- `user_embeddings`: Vector representations
- `recommendation_results`: Cached recommendations

**ML Pipeline:**
- Batch job: Daily recompute similarities & embeddings
- Real-time: Update on purchase/view events
- Model: Hybrid (collaborative + content-based + popularity)

---

### 2.12 Analytics Service (Port 8091)

**Responsibilities:**
- Business metrics collection
- Aggregated reporting
- Dashboard data
- Clickstream analysis
- Sales forecasting

**REST APIs:**
```
GET    /analytics/dashboard/sales          → Sales overview
GET    /analytics/dashboard/users          → User metrics
GET    /analytics/dashboard/products       → Product performance
GET    /analytics/reports/sales            → Detailed sales report
GET    /analytics/reports/inventory        → Inventory report
POST   /analytics/events/track             → Track event
GET    /analytics/realtime                 → Real-time metrics
```

**Database:** `analytics_db` (TimescaleDB for time-series)

---

### 2.13 Admin Service (Port 8092)

**Responsibilities:**
- User management
- System configuration
- Content moderation
- Feature flags
- Audit logs
- Bulk operations

**REST APIs:**
```
GET    /admin/users                      → List all users
PUT    /admin/users/{id}/status          → Activate/deactivate
GET    /admin/audit-logs                 → System audit logs
GET    /admin/config                     → System configuration
PUT    /admin/config                     → Update config
GET    /admin/moderation-queue           → Content to moderate
PUT    /admin/moderation-queue/{id}      → Moderate content
POST   /admin/bulk/email                 → Send bulk email
GET    /admin/metrics                    → System health
```

---

### 2.14 Seller Service (Port 8093)

**Responsibilities:**
- Seller onboarding
- Product management for sellers
- Order fulfillment for sellers
- Seller analytics
- Payout management

**REST APIs:**
```
POST   /seller/onboard                   → Register as seller
GET    /seller/profile                   → Seller profile
PUT    /seller/profile                   → Update profile
GET    /seller/products                  → Seller's products
GET    /seller/orders                    → Orders for seller
PUT    /seller/orders/{id}/ship          → Mark as shipped
GET    /seller/analytics                 → Seller dashboard
GET    /seller/payouts                   → Payout history
POST   /seller/payouts/request           → Request payout
```

---

## 3. Database Design

### Database Per Service Pattern

Each microservice owns its database. No direct cross-service DB access.

### Schema Summary

| Service           | Database        | Type       |
|-------------------|-----------------|------------|
| Auth              | auth_db         | PostgreSQL |
| User              | user_db         | PostgreSQL |
| Product           | product_db      | PostgreSQL |
| Inventory         | inventory_db    | PostgreSQL |
| Cart              | cart_db         | PostgreSQL |
| Order             | order_db        | PostgreSQL |
| Payment           | payment_db      | PostgreSQL |
| Notification      | notification_db | PostgreSQL |
| Review            | review_db       | PostgreSQL |
| Recommendation    | recommendation_db | PostgreSQL |
| Analytics         | analytics_db    | TimescaleDB|

See [database-schemas.sql](database/database-schemas.sql) for complete DDL.

---

## 4. Event-Driven Architecture

### Kafka Cluster Configuration
- 3 brokers for high availability
- Replication factor: 3
- Minimum ISR: 2
- Retention: 7 days
- Partitions: 6 per topic (scalable)

### Topic Listing

| Topic                  | Producers              | Consumers                         | Partitions |
|------------------------|------------------------|-----------------------------------|------------|
| user-created           | Auth Service           | User, Analytics, Notification     | 6          |
| user-verified          | Auth Service           | User, Notification                | 6          |
| product-created        | Product Service        | Inventory, Search, Analytics      | 6          |
| product-updated        | Product Service        | Inventory, Search, Cache Invalidator | 6       |
| product-deleted        | Product Service        | Inventory, Search                 | 6          |
| inventory-updated      | Inventory Service      | Product, Analytics                | 6          |
| inventory-out-of-stock | Inventory Service      | Product, Notification, Seller     | 6          |
| cart-created           | Cart Service           | Analytics                         | 6          |
| cart-abandoned         | Cart Service           | Notification                      | 3          |
| order-created          | Order Service          | Inventory, Analytics, Notification| 6          |
| order-confirmed        | Order Service          | Notification, Analytics, Seller   | 6          |
| order-cancelled        | Order Service          | Inventory, Payment, Notification  | 6          |
| payment-requested      | Order Service          | Payment Service                   | 6          |
| payment-success        | Payment Service        | Order, Inventory, Notification    | 6          |
| payment-failed         | Payment Service        | Order, Notification               | 6          |
| payment-refunded       | Payment Service        | Order, Notification               | 6          |
| shipment-created       | Order Service          | Notification, User                | 6          |
| shipment-delivered     | Order Service          | Notification, Analytics           | 6          |
| notification-send      | Multiple               | Notification Service              | 6          |
| review-created         | Review Service         | Product, Analytics, Recommendation| 6          |
| review-moderated       | Admin Service          | Review, Notification              | 6          |
| search-index-update    | Product Service        | Search Indexer                    | 6          |
| recommendation-update  | Recommendation Service | Cache Warmer                      | 3          |
| analytics-event        | Multiple               | Analytics Service                 | 12         |
| dlq-*                  | All (dead letter)      | Alerting, Manual Review           | 3          |

See [kafka-events.md](kafka-schemas/kafka-events.md) for complete event payloads.

---

## 5. Authentication & Security

### JWT Architecture
```
┌─────────────────────────────────────────────────────────────┐
│                    AUTHENTICATION FLOW                       │
└─────────────────────────────────────────────────────────────┘

Client                     API Gateway                 Auth Service
  │                            │                             │
  │── POST /auth/login ───────>│                             │
  │                            │── Forward ─────────────────>│
  │                            │                             │
  │                            │<─ {accessToken, refreshToken}│
  │<─ Tokens + Set-Cookie ────│                             │
  │                                                            │
  │── GET /products (Bearer token) ──>│                      │
  │                                   │── Validate locally     │
  │                                   │   (Gateway has pubkey) │
  │<─ Response ───────────────────────│                      │
  │                                                            │
  │── GET /orders (expired token) ───>│                      │
  │                                   │── 401 Unauthorized     │
  │<─ 401 + refresh needed ───────────│                      │
  │                                                            │
  │── POST /auth/refresh ────────────>│                      │
  │                                   │── Forward ────────────>│
  │<─ New access token ───────────────│<─ New token            │
```

### Role-Based Access Control

**Roles:**
- `CUSTOMER`: Browse, purchase, review, wishlist
- `SELLER`: Manage own products, fulfill orders, view analytics
- `ADMIN`: Full system access, moderation, configuration

**Permission Matrix:**

| Endpoint Pattern       | Customer | Seller | Admin |
|------------------------|----------|--------|-------|
| /products (GET)        | ✅       | ✅     | ✅    |
| /products (POST/PUT)   | ❌       | own    | ✅    |
| /orders (GET own)      | ✅       | own    | ✅    |
| /orders (GET all)      | ❌       | ❌     | ✅    |
| /admin/**              | ❌       | ❌     | ✅    |
| /seller/**             | ❌       | ✅     | ✅    |
| /analytics/dashboard   | ❌       | own    | ✅    |

### Security Measures
- HTTPS everywhere
- CSRF protection disabled for stateless JWT
- XSS prevention headers
- Content Security Policy
- Rate limiting per IP + user
- Input validation & sanitization
- SQL injection prevention (JPA/parameterized)
- Secret management (Spring Cloud Config + Vault)

---

## 6. Order Flow (Saga Pattern)

### Complete Flow Sequence

```
┌─────────┐     ┌─────────┐     ┌─────────┐     ┌─────────┐     ┌─────────┐
│  Client │     │  Cart   │     │  Order  │     │Inventory│     │ Payment │
└────┬────┘     └────┬────┘     └────┬────┘     └────┬────┘     └────┬────┘
     │               │               │               │               │
     │ 1. Checkout   │               │               │               │
     │──────────────>│               │               │               │
     │               │               │               │               │
     │  2. Create Order              │               │               │
     │───────────────┼──────────────>│               │               │
     │               │               │               │               │
     │               │  3. order-created (Kafka)      │               │
     │               │               │──────────────>│               │
     │               │               │               │               │
     │               │  4. Reserve Inventory          │               │
     │               │               │<──────────────│               │
     │               │               │               │               │
     │               │ 5. inventory-reserved/failed   │               │
     │               │               │<──────────────│               │
     │               │               │               │               │
     │               │  6. payment-requested          │               │
     │               │               │──────────────────────────────>│
     │               │               │               │               │
     │               │  7. Process Payment            │               │
     │               │               │<──────────────────────────────│
     │               │               │               │               │
     │               │ 8. payment-success/failed      │               │
     │               │               │<──────────────────────────────│
     │               │               │               │               │
     │               │  9. Deduct Inventory           │               │
     │               │               │──────────────>│               │
     │               │               │               │               │
     │               │ 10. inventory-deducted         │               │
     │               │               │<──────────────│               │
     │               │               │               │               │
     │               │ 11. order-confirmed            │               │
     │               │               │               │               │
     │ 12. Confirmation│             │               │               │
     │<───────────────┼──────────────│               │               │
     │               │               │               │               │
     │               │ 13. notification-send (async)                 │
     │               │               │──────────────────────────────>│
     │               │               │               │               │
     │               │ 14. Ship Order │              │               │
     │               │               │ (later async) │               │
     │               │               │               │               │

FAILURE SCENARIOS:

If Step 4 fails (Inventory):
  Order Service → order-cancelled
  → Notify customer, no harm

If Step 7 fails (Payment):
  Order Service → release inventory (compensating transaction)
  → order-cancelled
  → Notify customer

If Step 9 fails (Deduction):
  Order Service → refund payment (compensating transaction)
  → release inventory
  → order-cancelled
  → Notify customer + admin alert
```

---

## 7. Caching Strategy

### Redis Cluster Architecture
- 3 master + 3 replica nodes
- Partitioned by hash slots
- Automatic failover

### Cache Layers

| Data                   | Cache Key Pattern                | TTL     | Invalidation              |
|------------------------|----------------------------------|---------|---------------------------|
| Product catalog        | `products:list:{filters}`        | 1h      | On product CUD            |
| Product details        | `product:{id}`                   | 30m     | On product update         |
| Search results         | `search:{query}:{page}`          | 15m     | Time-based                |
| User session           | `session:{userId}`               | 15m     | On logout                 |
| Cart                   | `cart:{userId}`                  | 7d      | On cart update            |
| Inventory              | `inventory:{productId}`          | 5m      | On stock change           |
| Recommendations        | `recs:{userId}:{type}`           | 1h      | Daily batch               |
| JWT blacklist          | `blacklist:{tokenId}`            | Expiry  | On logout                 |
| Rate limit counters    | `ratelimit:{key}`                | 1m      | Time-based                |
| Popular products       | `products:popular`               | 10m     | Scheduled refresh         |

### Cache-Aside Pattern
```java
public Product getProduct(Long id) {
    String key = "product:" + id;
    Product product = redisTemplate.opsForValue().get(key);
    if (product == null) {
        product = productRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Product not found"));
        redisTemplate.opsForValue().set(key, product, Duration.ofMinutes(30));
    }
    return product;
}
```

---

## 8. Recommendation Engine

### Architecture
```
┌─────────────────────────────────────────────────────────────┐
│              RECOMMENDATION ENGINE                           │
└─────────────────────────────────────────────────────────────┘

User Interactions          Feature Engineering          ML Models
      │                           │                        │
      ▼                           ▼                        ▼
┌─────────────┐           ┌─────────────┐          ┌─────────────┐
│ Views       │           │ User Embeddings        │ Collaborative│
│ Purchases   │──────────>│ (ALS/Matrix Factor.)  │ Filtering    │
│ Clicks      │           │                        │              │
│ Wishlists   │           │ Product Embeddings     │ Content-Based│
│ Cart Adds   │           │ (TF-IDF + Word2Vec)   │ Filtering    │
│             │           │                        │              │
└─────────────┘           │ Interaction Matrix     │ Popularity   │
                          │                        │ Based        │
                          └─────────────┘          └─────────────┘
                                  │                        │
                                  ▼                        ▼
                          ┌─────────────────────────────────────┐
                          │     ENSEMBLE (Weighted Blend)        │
                          │  0.4 collaborative + 0.3 content     │
                          │  + 0.2 popularity + 0.1 trending    │
                          └─────────────────────────────────────┘
                                          │
                                          ▼
                          ┌─────────────────────────────────────┐
                          │     RERANKING & DIVERSITY            │
                          │  - Remove duplicates                 │
                          │  - Diversify categories              │
                          │  - Apply business rules              │
                          │  - A/B test buckets                  │
                          └─────────────────────────────────────┘
                                          │
                                          ▼
                          ┌─────────────────────────────────────┐
                          │      REDIS CACHE                     │
                          │   Pre-computed recommendations       │
                          └─────────────────────────────────────┘
```

### Data Pipeline
1. **Ingestion**: Kafka consumers capture interactions in real-time
2. **Batch Processing**: Daily Spark job computes embeddings & similarities
3. **Online Serving**: Real-time blend of cached + computed results
4. **Feedback Loop**: Track CTR, conversion, dwell time to improve models

---

## 9. Deployment Architecture

### Docker Compose (Local Development)
See root `docker-compose.yml` for complete local stack.

### Kubernetes (Production)
See `k8s/` directory for manifests:
- Namespaces per environment
- Deployments with HPA
- Services with ClusterIP/LoadBalancer
- ConfigMaps & Secrets
- Ingress with TLS
- NetworkPolicies
- PodDisruptionBudgets

### CI/CD Pipeline
```
Developer Push → GitHub Actions → Build → Test → SonarQube → Build Image → Push to Registry → Deploy to Staging → Integration Tests → Deploy to Prod (Canary)
```

See `.github/workflows/` for pipeline definitions.

---

## 10. Observability

### Metrics (Prometheus + Grafana)
- JVM metrics (memory, GC, threads)
- HTTP request latency & throughput
- Kafka lag & throughput
- DB connection pool stats
- Custom business metrics

### Logging (ELK Stack)
- Structured JSON logs
- Correlation IDs across services
- Centralized log aggregation
- Log-based alerting

### Distributed Tracing (Jaeger)
- Trace ID propagated via headers
- Spans per service call
- Database query tracing
- Kafka message tracing

### Health Checks
- Spring Boot Actuator `/actuator/health`
- Liveness & readiness probes
- Custom health indicators

### Alerting
- High error rates
- High latency (p99 > 500ms)
- Kafka consumer lag
- Low disk space
- Service down

---

## 11. Development Roadmap

### Phase 1: Foundation (Months 1-2)
- [x] Kafka + ZooKeeper setup
- [x] Basic order + inventory services
- [ ] Complete architecture documentation
- [ ] Shared common library
- [ ] API Gateway with routing
- [ ] Auth service with JWT
- [ ] Docker Compose for all services
- [ ] Service discovery (Eureka)

### Phase 2: Core Commerce (Months 3-5)
- [ ] User service
- [ ] Product catalog service
- [ ] Cart service with Redis
- [ ] Complete order service with Saga
- [ ] Payment service integration
- [ ] Notification service
- [ ] Review service
- [ ] Search with Elasticsearch

### Phase 3: Enhancement (Months 6-8)
- [ ] Recommendation engine
- [ ] Advanced caching
- [ ] Wishlist service
- [ ] Seller portal
- [ ] Admin dashboard
- [ ] Analytics pipeline
- [ ] Image upload (MinIO/S3)

### Phase 4: DevOps & Scale (Months 9-10)
- [ ] Kubernetes manifests
- [ ] CI/CD pipeline (GitHub Actions)
- [ ] Monitoring stack (Prometheus, Grafana)
- [ ] Logging (ELK)
- [ ] Distributed tracing (Jaeger)
- [ ] Load testing & optimization

### Phase 5: Polish (Months 11-12)
- [ ] Performance tuning
- [ ] Security audit
- [ ] Documentation
- [ ] Demo preparation
- [ ] Interview preparation materials
