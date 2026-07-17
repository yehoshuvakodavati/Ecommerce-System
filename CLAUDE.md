# CommerceFlow - Project Context

## Project Identity
**CommerceFlow** - Enterprise-grade e-commerce platform microservices architecture.
Built as a portfolio project demonstrating Senior Backend Engineer capabilities.

## Tech Stack
- **Language**: Java 17 (LTS)
- **Framework**: Spring Boot 3.2.4, Spring Cloud 2023.0.0
- **Auth Service Database**: MySQL 8.0
- **Other Service Databases**: PostgreSQL 16 (per service)
- **Cache**: Redis 7
- **Messaging**: Apache Kafka 3.5 + ZooKeeper
- **Frontend**: React 18 + Vite + TypeScript + Tailwind CSS
- **Search**: Elasticsearch 8
- **Storage**: MinIO (S3-compatible)
- **Containers**: Docker, Kubernetes
- **Monitoring**: Prometheus, Grafana
- **CI/CD**: GitHub Actions

## Architecture Patterns
- **Microservices** with Database-per-Service
- **Event-Driven Architecture** via Kafka
- **Saga Pattern** (Orchestration) for distributed transactions
- **API Gateway** for centralized routing & auth
- **Service Discovery** via Eureka
- **Cache-Aside** with Redis
- **CQRS** (separate read/write models where applicable)

## Service Map
| Service | Port | Package | Status |
|---------|------|---------|--------|
| API Gateway | 8080 | `com.commerceflow.gateway` | Implemented |
| Auth Service | 8081 | `com.commerceflow.auth` | Implemented (MySQL + JWT + RBAC) |
| Eureka Server | 8761 | `com.commerceflow.eureka` | Implemented |
| Order Service | 8086 | `com.ecommerce.order_service` | Implemented |
| Product Service | 8083 | `com.commerceflow.product` | Scaffolded |
| Inventory Service | 8084 | `com.ecommerce.inventory_service` | Basic consumer |
| User Service | 8082 | - | Planned |
| Cart Service | 8085 | - | Planned |
| Payment Service | 8087 | - | Planned |
| Notification Service | 8088 | - | Planned |
| Review Service | 8089 | - | Planned |
| Recommendation Service | 8090 | - | Planned |
| Analytics Service | 8091 | - | Planned |
| Admin Service | 8092 | - | Planned |
| Seller Service | 8093 | - | Planned |

## Frontend
- **Framework**: React 18 + Vite + TypeScript
- **Styling**: Tailwind CSS
- **Forms**: React Hook Form
- **Animation**: Framer Motion
- **Icons**: Lucide React
- **State**: Zustand (ready)
- **Location**: `frontend/`
- **Dev URL**: http://localhost:5173

## Shared Library (`common-lib`)
Located at `common-lib/`. Must be built first (`mvn install`) before any service.
Contains: DTOs (`ApiResponse`, `PageResponse`), Events (`BaseEvent`, `EventConstants`),
Security (`JwtUtil`, `AuthenticatedUser`), Exceptions (`BusinessException`, `GlobalExceptionHandler`).

## Key Design Decisions
1. All Kafka events use `BaseEvent<T>` envelope with correlation IDs
2. JWT tokens are symmetric (HS256) for dev, should migrate to asymmetric (RS256) for prod
3. Gateway validates JWT locally using shared secret
4. Order saga is orchestration-based with explicit compensation on failure
5. Database schemas are validated (not auto-generated) in production
6. Auth Service uses MySQL with simplified `users` table (portfolio UI requirement)
7. Frontend proxies `/api/*` requests to API Gateway during development

## Local Development
1. Start infrastructure: `docker-compose up -d postgres mysql redis zookeeper kafka kafka-init elasticsearch minio mailhog`
2. Build common-lib: `cd common-lib && mvn install -DskipTests`
3. Start Eureka: `cd eureka-server && mvn spring-boot:run`
4. Start services: `cd auth-service && mvn spring-boot:run` (and others)
5. Start frontend: `cd frontend && npm install && cp .env.example .env && npm run dev`

## Important Notes
- The `order-service` uses package `com.ecommerce.order_service` (legacy from initial project)
- All new services use `com.commerceflow.*` package convention
- The `inventory-service` currently has a basic Kafka consumer; needs full stock management
- Docker Compose has service builds commented out; uncomment after building images
- Auth Service API paths use `/api/auth/**` prefix

## Database Initialization
- Auth Service: `mysql-init.sql` runs automatically via Docker Compose
- Other services: Run `docs/database/database-schemas.sql` against PostgreSQL
- Docker Compose automatically runs `init-databases.sql` on first PostgreSQL startup
