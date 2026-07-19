# CommerceFlow — Product Service

A production-grade product-catalog microservice for the CommerceFlow e-commerce
platform. Manages products, categories, brands, variants, images, and
attributes; publishes lifecycle events to Kafka; and keeps a denormalized stock
projection in sync with the Inventory Service.

| | |
|---|---|
| **Language / Framework** | Java 17 · Spring Boot 3.2.4 · Spring Cloud 2023.0.0 |
| **Database** | MySQL 8.0 (`product_db`) — *Session-5 decision; diverges from the PostgreSQL convention used by other services* |
| **Cache** | Redis 7 (cache-aside via `@Cacheable` / `@CacheEvict`) |
| **Messaging** | Apache Kafka (producer of product events; consumer of inventory events) |
| **Storage** | MinIO (S3-compatible) for product images |
| **Security** | Spring Security + JWT (defense-in-depth) + role-based access |
| **Service registry** | Eureka |
| **Port** | 8083 · context-path `/api` |

---

## 1. Architecture

### 1.1 Why Product Service is a separate microservice

Separating the catalog into its own service follows the **database-per-service**
and **bounded context** principles:

- **Independent scaling** — browse/search traffic is 10–100× write traffic; the
  catalog can scale out horizontally without scaling the order or auth services.
- **Independent deployment** — catalog changes (new attributes, pricing models)
  ship without redeploying checkout.
- **Clear ownership** — the product domain (catalog, variants, images,
  categories) is owned by one team and one schema.
- **Failure isolation** — a catalog outage doesn't take down order placement
  (orders read a cached/local projection, not the live catalog).

### 1.2 High-level architecture

```
                         ┌──────────────────────────────────────────────┐
                         │                   Client                      │
                         │   (React storefront + Admin dashboard)        │
                         └──────────────────────┬───────────────────────┘
                                                │  HTTPS  /api/*
                         ┌──────────────────────▼───────────────────────┐
                         │              API Gateway :8080                │
                         │  • Validates JWT (JwtUtil, HS256)             │
                         │  • Routes /api/products → product-service     │
                         │  • Forwards X-User-Id / X-User-Email /        │
                         │    X-User-Role headers downstream              │
                         └──────────┬───────────────────────┬───────────┘
                                    │                       │
              Eureka discovery      │                       │  inventory-updated
                                    │                       │  inventory-out-of-stock
                         ┌──────────▼───────────┐   ┌───────▼──────────────┐
                         │  Product Service :8083│   │  Inventory Service :8084│
                         │  ───────────────────  │   │  (source of truth for  │
                         │  • REST CRUD          │◄──┤   stock_quantity)       │
                         │  • Search/filter/sort │   └────────────────────────┘
                         │  • Kafka producer     │
                         │  • Kafka consumer     │   ┌────────────────────────┐
                         │  • Redis cache-aside  │   │  Search / Recommend /   │
                         │  • MinIO image store  │   │  Analytics services     │
                         └───┬──────┬──────┬─────┘   │  (consume product-*    │
                             │      │      │          │   events)              │
                    ┌────────▼┐  ┌──▼──┐  ┌─▼────────┐└────────────────────────┘
                    │  MySQL  │  │Redis│  │  MinIO   │
                    │product_db│ │     │  │  images  │
                    └─────────┘  └─────┘  └──────────┘
```

### 1.3 Request flow (gateway → service)

1. The client sends `GET/POST /api/products/...` with an `Authorization: Bearer <jwt>` header.
2. The **API Gateway** validates the JWT using the shared HS256 secret (`JwtUtil`),
   extracts `userId`/`email`/`role`, and forwards the request to `product-service`
   (resolved via Eureka) with `X-User-Id`, `X-User-Email`, `X-User-Role` headers.
3. **product-service** `JwtAuthenticationFilter` (defense-in-depth) resolves the
   identity — either by re-validating the bearer token locally, or by trusting
   the gateway-forwarded headers — and sets a `ROLE_<role>` authority in the
   `SecurityContext`.
4. Spring Security + `@PreAuthorize` enforce role rules (e.g. only ADMIN/SELLER
   may POST/PUT/DELETE).
5. The controller delegates to the service (`@Transactional`), which uses the
   repository + mapper, and returns an `ApiResponse<T>` (or `PageResponse<T>`).
6. On writes, the service publishes a `BaseEvent<ProductEvent>` to Kafka
   (`product-created` / `product-updated` / `product-deleted`) for downstream
   search/recommendation/analytics projections.

### 1.4 Sequence — create product (seller)

```
Seller    API Gateway        Product Service        MySQL       Kafka
  │           │                    │                  │           │
  │─POST /api/products + JWT──►│   │                  │           │
  │           │─validate JWT──────│                  │           │
  │           │─forward + X-User-*─►│                 │           │
  │           │                    │─@PreAuthorize(ADMIN/SELLER)  │
  │           │                    │─check SKU/slug unique────────►│
  │           │                    │─validate categories exist────►│
  │           │                    │─INSERT product + children────►│
  │           │                    │─INSERT product_categories─────►│
  │           │                    │─publish product-created─────────────────►│
  │           │◄──ApiResponse(201)─│                  │           │
  │◄──201 + product JSON──────────│                  │           │
```

### 1.5 Sequence — inventory sync (event-driven)

```
Inventory Service      Kafka (inventory-updated)      Product Service        MySQL
      │                       │                            │                    │
      │─stock restock────────►│                            │                    │
      │                       │─BaseEvent<InventoryEvent>──►│                    │
      │                       │                            │─InventoryConsumer   │
      │                       │                            │  .onInventoryUpdated│
      │                       │                            │─applyInventoryUpdate│
      │                       │                            │  UPDATE products    │
      │                       │                            │  SET stock_quantity,│
      │                       │                            │      status=...────►│
      │                       │                            │─evict cache         │
```

The catalog's `stock_quantity` and `status` are a **denormalized projection**;
inventory-service remains the single source of truth. This lets the storefront
answer "in stock?" and filter by availability without a synchronous cross-service
call.

### 1.6 Integration with other services

| Service | How it integrates |
|---|---|
| **API Gateway** | Routes `/api/products/**`, `/api/categories/**`, `/api/brands/**` to product-service; validates JWT and forwards user headers. |
| **Inventory Service** | product-service **consumes** `inventory-updated` / `inventory-out-of-stock` to sync `stock_quantity` + `status`. Inventory is the source of truth for stock. |
| **Order Service** | Reads product `sku` / `name` / `price` from the order-created event's snapshot (denormalized at order time). The order saga reserves stock in inventory-service, not product-service. |
| **Search Service** | Consumes `product-created` / `product-updated` / `product-deleted` to maintain an Elasticsearch search index. |
| **Recommendation Service** | Consumes product events to build a product similarity graph and content-based recommendations. |
| **Review Service** | (Future) publishes `review-created`; product-service would consume it to update `avg_rating` / `review_count`. |

---

## 2. Database

Schema: [`docs/database/product-service-mysql-schema.sql`](../database/product-service-mysql-schema.sql).
The MySQL `product_db` is auto-created on first `docker-compose up` via the
mounted init script in `docker-compose.yml`.

Tables: `brands`, `categories` (self-referencing), `products` (aggregate root
with `@Version` optimistic locking), `product_categories` (join + `is_primary`),
`product_variants`, `product_attributes`, `product_images`.

**Master-prompt alignment fields on `products`:**
- `status` ENUM(`ACTIVE`,`OUT_OF_STOCK`,`DISCONTINUED`)
- `discount_percentage` DECIMAL(5,2)
- `stock_quantity` INT (denormalized from inventory-service)
- `avg_rating` DECIMAL(2,1) (master-prompt "average_rating")

Constraints: unique `sku`, unique `slug`, `CHECK (price >= 0)`,
`CHECK (discount_percentage BETWEEN 0 AND 100)`, `CHECK (stock_quantity >= 0)`,
foreign keys with `ON DELETE CASCADE` / `SET NULL`.

`ddl-auto: validate` — the schema is authoritative, not auto-generated.

---

## 3. REST API

All responses use the shared `ApiResponse<T>` wrapper (`{success, message, data,
timestamp, path}`). Paginated endpoints return `PageResponse<T>` inside `data`.

### 3.1 Category APIs (`/api/categories`)

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/categories` | ADMIN | Create a category |
| GET | `/categories` | public | Get the category tree |
| GET | `/categories/{slug}` | public | Get a category by slug |
| PUT | `/categories/{id}` | ADMIN | Update a category |
| DELETE | `/categories/{id}` | ADMIN | Delete (blocked if it has products) |

### 3.2 Product APIs (`/api/products`)

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/products` | ADMIN/SELLER | Create a product |
| GET | `/products` | public | Search/list (paginated, filterable, sortable) |
| GET | `/products/{id}` | public | Get a product by id |
| GET | `/products/slug/{slug}` | public | Get a product by slug |
| PUT | `/products/{id}` | ADMIN/SELLER | Update a product |
| DELETE | `/products/{id}` | ADMIN/SELLER | Delete a product |
| POST | `/products/images` | ADMIN/SELLER | Upload an image to MinIO |

### 3.3 Search / storefront APIs

| Method | Path | Auth | Description |
|---|---|---|---|
| GET | `/products/search` | public | Alias of `/products` with query params |
| GET | `/products/category/{categoryId}` | public | Products in a category |
| GET | `/products/featured` | public | Featured products (top 12) |
| GET | `/products/latest` | public | Newest products (top 12) |
| GET | `/products/{id}/related` | public | Products sharing a category |

**Search query params** (`GET /products`): `q`, `categoryId`, `brandId`,
`minPrice`, `maxPrice`, `inStockOnly`, `sort` (`newest` | `price_asc` |
`price_desc` | `name_asc` | `name_desc` | `discount_desc`), `page` (0-based),
`size` (default 20).

A Postman collection is at
[`docs/product-service/product-service.postman_collection.json`](./product-service.postman_collection.json).

---

## 4. Security

The service does **defense-in-depth** auth (the gateway is the primary authority):

1. **Gateway** validates the JWT and forwards `X-User-Id` / `X-User-Email` /
   `X-User-Role`.
2. **`JwtAuthenticationFilter`** resolves the identity by either (a) re-validating
   the `Authorization: Bearer` token locally with the shared `JwtUtil`, or
   (b) trusting the forwarded headers. It sets a `ROLE_<role>` authority in the
   `SecurityContext`.
3. **`SecurityConfig`** defines its own `SecurityFilterChain` (so common-lib's
   permissive `ResourceSecurityConfig` backs off via `@ConditionalOnMissingBean`),
   permits public GET endpoints, and enables `@EnableMethodSecurity`.
4. **`@PreAuthorize`** on controllers enforces roles:
   - ADMIN/SELLER: create/update/delete products, upload images.
   - ADMIN only: manage categories and brands.
   - public: all reads.
5. **`SecurityUtils`** extracts the current user; `ProductService.createProduct`
   enforces that a seller cannot set a `sellerId` other than their own
   (prevents cross-seller spoofing).

> The JWT secret (`app.jwt.secret`) must match auth-service and the gateway.

---

## 5. Event-Driven Design

Producer (`ProductEventProducer`) — uses `KafkaTemplate<String, Object>` and the
shared `BaseEvent.of(eventType, source, correlationId, payload)` envelope:

| Topic | Event type | When |
|---|---|---|
| `product-created` | `com.commerceflow.events.ProductCreated` | after a product is created |
| `product-updated` | `com.commerceflow.events.ProductUpdated` | after a product is updated |
| `product-deleted` | `com.commerceflow.events.ProductDeleted` | after a product is deleted |

Consumer (`InventoryConsumer`, group `product-service-group`):

| Topic | Action |
|---|---|
| `inventory-updated` | `applyInventoryUpdate(productId, quantityAvailable)` — update `stock_quantity`, auto-flip `status` |
| `inventory-out-of-stock` | set `stock_quantity = 0`, status → `OUT_OF_STOCK` |

Status rules: a non-positive stock flips `ACTIVE → OUT_OF_STOCK`; a positive
stock flips `OUT_OF_STOCK → ACTIVE`; a `DISCONTINUED` status is never
auto-reverted by inventory events.

---

## 6. Testing Strategy

21 tests, all passing (`mvn test`). Layers:

| Layer | Test class | Approach |
|---|---|---|
| Repository | `ProductRepositoryTest` | `@DataJpaTest` + in-memory H2 (MySQL mode); validates derived finders, custom JPQL `search`, `findRelated`, `findLatest`, count-by-category |
| Service | `ProductServiceTest` | Mockito unit tests; validates duplicate-SKU rejection, unknown-category rejection, delete-not-found, inventory status flips, `DISCONTINUED` protection, latest mapping |
| Controller / Security | `ProductControllerSecurityTest` | `@WebMvcTest` + MockMvc; validates public reads, anonymous rejection, CUSTOMER forbidden, SELLER allowed |

Test profile (`application-test.yml`): H2 in MySQL mode, Kafka/Redis/Eureka
auto-config excluded, JWT secret stubbed.

> **Note on IDE errors:** the editor may show red errors on Lombok-annotated
> files (`log` not found, `getXxx` not found, `NoClassDefFoundError:
> lombok.javac.Javac`). These are **false positives** caused by a broken Lombok
> annotation processor in the IDE — the Maven build is green. Run
> `mvn clean test` for the authoritative result.

---

## 7. Deployment

### Local development

```bash
# 1. Infrastructure (MySQL, Redis, Kafka, MinIO, Eureka)
docker-compose up -d mysql redis zookeeper kafka kafka-init minio eureka-server

# 2. Build & install common-lib (shared dependency)
cd common-lib && mvn install -DskipTests

# 3. Run product-service
cd ../product-service && mvn spring-boot:run
# → http://localhost:8083/api/products

# 4. Frontend
cd ../frontend && npm install && npm run dev
# → http://localhost:5173  (proxies /api → :8080 gateway)
```

### Docker

The `product-service/Dockerfile` is a multi-stage build (JDK 17, self-contained —
it copies and installs `common-lib` first, then builds the service jar). The
`docker-compose.yml` `product-service` service builds from the repo root:

```bash
docker-compose up -d --build product-service
```

Environment variables (all have defaults): `DB_HOST`, `DB_PORT`, `DB_NAME`,
`DB_USERNAME`, `DB_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`, `REDIS_HOST`,
`REDIS_PORT`, `EUREKA_URL`, `MINIO_*`, `JWT_SECRET`.

### Production checklist

- [ ] Set a strong `JWT_SECRET` (match auth-service/gateway); migrate to RS256.
- [ ] `ddl-auto: validate` (keep); manage schema via migrations (Flyway/Liquibase).
- [ ] Swap MinIO URLs for a CDN; consider pre-signed upload URLs.
- [ ] Add a DLQ for the inventory consumer (currently logs and swallows).
- [ ] Prometheus/Grafana metrics already exposed at `/actuator/prometheus`.
- [ ] Add rate limiting at the gateway for public read endpoints.

---

## 8. Best Practices Applied

- **Separation of concerns**: controller → service → repository → mapper layers.
- **Mapper layer** (`ProductMapper`) centralizes entity→DTO mapping and fixes
  N+1 queries via batch category lookup (`findAllByIdIn`).
- **Optimistic locking** (`@Version`) on `Product` for concurrent edits;
  `OptimisticLockingFailureException` → HTTP 409.
- **Cache-aside** with Redis (`@Cacheable`/`@CacheEvict`) on reads.
- **Idempotent event envelope** (`BaseEvent` with correlation IDs).
- **Defense-in-depth security** (gateway + local JWT + `@PreAuthorize`).
- **Database-per-service**; stock is denormalized but inventory-service owns truth.
- **Validated schema** (`ddl-auto: validate`, `CHECK` constraints, unique indexes).
- **Consistent error handling** via shared `GlobalExceptionHandler` + a
  service-specific supplement for 401/403/409.
- **Non-root Docker user**, container-aware JVM heap (`MaxRAMPercentage`).
