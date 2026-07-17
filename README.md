# CommerceFlow - Enterprise E-Commerce Platform

> A production-grade microservices-based e-commerce platform built to demonstrate enterprise architecture patterns, event-driven design, and cloud-native deployment.

[![Java](https://img.shields.io/badge/Java-17-blue.svg)](https://openjdk.org/projects/jdk/17/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.4-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18-61DAFB.svg)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.2-3178C6.svg)](https://www.typescriptlang.org/)
[![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-3.4-06B6D4.svg)](https://tailwindcss.com/)
[![Apache Kafka](https://img.shields.io/badge/Apache%20Kafka-3.5-orange.svg)](https://kafka.apache.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1.svg)](https://www.mysql.com/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue.svg)](https://www.postgresql.org/)
[![Redis](https://img.shields.io/badge/Redis-7-red.svg)](https://redis.io/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

---

## Table of Contents

1. [Architecture Overview](#architecture-overview)
2. [Microservices](#microservices)
3. [Tech Stack](#tech-stack)
4. [Getting Started](#getting-started)
5. [API Documentation](#api-documentation)
6. [Database Design](#database-design)
7. [Event-Driven Architecture](#event-driven-architecture)
8. [Order Flow (Saga Pattern)](#order-flow-saga-pattern)
9. [Security](#security)
10. [Deployment](#deployment)
11. [Monitoring & Observability](#monitoring--observability)
12. [Roadmap](#roadmap)
13. [Project Structure](#project-structure)

---

## Architecture Overview

CommerceFlow follows a **microservices architecture** with **database-per-service**, **event-driven communication** via Apache Kafka, and **API Gateway** for centralized routing, authentication, and rate limiting.

```
Client Apps → CDN/WAF → API Gateway → Service Discovery (Eureka)
                                              |
              ┌─────────┬──────────┬─────────┼─────────┬──────────┐
              ▼         ▼          ▼         ▼         ▼          ▼
           Auth     Product    Inventory   Cart     Order     Payment
         Service    Service    Service   Service   Service   Service
              │         │          │         │         │          │
              └─────────┴──────────┴─────────┴─────────┴──────────┘
                                  │
                              Kafka Topics
                                  │
              ┌─────────┬──────────┬─────────┬─────────┬──────────┐
              ▼         ▼          ▼         ▼         ▼          ▼
         Notification  Review   Recommendation Analytics  Admin    Seller
            Service    Service    Service     Service   Service  Service
```

### Key Architectural Decisions

| Decision | Choice | Reason |
|----------|--------|--------|
| **Service Communication** | Async (Kafka) + Sync (HTTP via Gateway) | Loose coupling, resilience |
| **Database Pattern** | Database per Service | Independence, scalability |
| **Distributed Transactions** | Saga (Orchestration) | Compensating transactions |
| **API Gateway** | Spring Cloud Gateway | Native Spring ecosystem |
| **Service Discovery** | Netflix Eureka | Battle-tested, easy to operate |
| **Caching** | Redis Cluster | Speed, session management |
| **Search** | Elasticsearch | Full-text, faceted search |
| **Object Storage** | MinIO (S3-compatible) | Cost-effective media storage |

---

## Microservices

| Service | Port | Responsibility | Status |
|---------|------|---------------|--------|
| **API Gateway** | 8080 | Routing, Auth, Rate Limiting | Implemented |
| **Auth Service** | 8081 | JWT, RBAC, OAuth2 | Implemented |
| **User Service** | 8082 | Profiles, Addresses | Scaffolded |
| **Product Service** | 8083 | Catalog, Categories, Search | Scaffolded |
| **Inventory Service** | 8084 | Stock, Reservations, Warehouses | Enhanced |
| **Cart Service** | 8085 | Shopping Cart, Guest Cart | Scaffolded |
| **Order Service** | 8086 | Orders, Saga Orchestration | Implemented |
| **Payment Service** | 8087 | Payments, Refunds, Fraud | Scaffolded |
| **Notification Service** | 8088 | Email, SMS, Push | Scaffolded |
| **Review Service** | 8089 | Ratings, Moderation | Scaffolded |
| **Recommendation Service** | 8090 | ML Recommendations | Scaffolded |
| **Analytics Service** | 8091 | Metrics, Reporting | Scaffolded |
| **Admin Service** | 8092 | System Administration | Scaffolded |
| **Seller Service** | 8093 | Seller Portal | Scaffolded |
| **Eureka Server** | 8761 | Service Discovery | Implemented |

---

## Tech Stack

### Backend
- **Java 21** - Latest LTS with Virtual Threads
- **Spring Boot 3.2.4** - Microservice framework
- **Spring Cloud Gateway** - API Gateway
- **Spring Data JPA** - ORM
- **Spring Kafka** - Event streaming
- **Spring Security** - Authentication & authorization

### Data & Messaging
- **PostgreSQL 16** - Primary database (per service)
- **Redis 7** - Caching, sessions, rate limiting
- **Apache Kafka 3.5** - Event bus
- **ZooKeeper** - Kafka coordination
- **Elasticsearch 8** - Product search
- **MinIO** - Object storage for images

### DevOps & Infrastructure
- **Docker & Docker Compose** - Local development
- **Kubernetes** - Production orchestration
- **GitHub Actions** - CI/CD pipeline
- **Prometheus** - Metrics collection
- **Grafana** - Visualization dashboards
- **ELK Stack** - Centralized logging (planned)
- **Jaeger** - Distributed tracing (planned)

### Security
- **JWT (RSA-256)** - Token-based auth
- **BCrypt** - Password hashing (cost 12)
- **RBAC** - Role-based access control
- **Rate Limiting** - Bucket4j + Redis
- **HTTPS/TLS** - Transport encryption

---

## Getting Started

### Prerequisites

- Java 17+ (JDK)
- Maven 3.9+
- Node.js 18+ & npm/yarn
- Docker & Docker Compose
- Git

### Quick Start

```bash
# Clone the repository
git clone https://github.com/yourusername/commerceflow.git
cd commerceflow

# Build common library first (required by all services)
cd common-lib && mvn clean install -DskipTests && cd ..

# Start infrastructure (databases, Kafka, Redis, etc.)
docker-compose up -d postgres mysql redis zookeeper kafka kafka-init elasticsearch minio mailhog

# Wait for infrastructure to be healthy (30-60 seconds)
docker-compose ps

# Start Eureka Server
cd eureka-server && mvn spring-boot:run &

# Start services (in separate terminals)
cd auth-service && mvn spring-boot:run &
cd order-service && mvn spring-boot:run &
cd product-service && mvn spring-boot:run &
cd api-gateway && mvn spring-boot:run &

# Start frontend (React + Vite)
cd frontend
npm install
cp .env.example .env
npm run dev
```

### Access Points

| Service | URL | Credentials |
|---------|-----|-------------|
| API Gateway | http://localhost:8080 | - |
| Eureka Dashboard | http://localhost:8761 | - |
| Kafka UI (via CLI) | localhost:9092 | - |
| PostgreSQL | localhost:5432 | commerceflow/commerceflow |
| MySQL | localhost:3306 | root/root |
| Redis | localhost:6379 | - |
| MailHog UI | http://localhost:8025 | - |
| MinIO Console | http://localhost:9001 | minioadmin/minioadmin |
| Prometheus | http://localhost:9090 | - |
| Grafana | http://localhost:3000 | admin/admin |
| Frontend (Vite) | http://localhost:5173 | - |

### Testing the API

```bash
# 1. Register a new user
curl -X POST http://localhost:8080/api/auth/signup \
  -H "Content-Type: application/json" \
  -d '{"firstName":"John","lastName":"Doe","username":"johndoe","email":"user@example.com","phone":"+1234567890","password":"SecurePass123!","confirmPassword":"SecurePass123!","role":"CUSTOMER","agreedToTerms":true}'

# 2. Login
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"SecurePass123!"}'

# 3. Create an order (using the access token from login)
curl -X POST http://localhost:8080/orders \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -d '{
    "userId": 1,
    "items": [
      {"productId": 1, "sku": "LAPTOP-001", "productName": "Pro Laptop", "quantity": 1, "unitPrice": 1299.99}
    ],
    "shippingAddress": {
      "recipientName": "John Doe",
      "streetAddress": "123 Main St",
      "city": "San Francisco",
      "stateProvince": "CA",
      "postalCode": "94102",
      "country": "US"
    }
  }'
```

---

## API Documentation

See [docs/api-specs/openapi.yml](docs/api-specs/) for complete OpenAPI specification.

### Auth Endpoints

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|--------------|
| POST | `/auth/signup` | Register new user | No |
| POST | `/auth/login` | Login & get tokens | No |
| POST | `/auth/refresh` | Refresh access token | No |
| POST | `/auth/logout` | Logout | Yes |
| POST | `/auth/forgot-password` | Request password reset | No |
| POST | `/auth/reset-password` | Reset password | No |
| GET | `/auth/verify-email` | Verify email | No |
| GET | `/auth/me` | Get current user | Yes |

### Order Endpoints

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|--------------|
| POST | `/orders` | Create order (triggers saga) | Yes |
| GET | `/orders/{id}` | Get order details | Yes |
| GET | `/orders/number/{orderNumber}` | Get by order number | Yes |
| GET | `/orders` | List user orders | Yes |
| PUT | `/orders/{id}/cancel` | Cancel order | Yes |
| GET | `/orders/{id}/tracking` | Track order status | Yes |

---

## Database Design

We use the **Database Per Service** pattern. Each microservice owns its own PostgreSQL database.

| Database | Tables | Purpose |
|----------|--------|---------|
| `auth_db` | users, roles, permissions, refresh_tokens, password_reset_tokens, email_verifications | Authentication |
| `user_db` | user_profiles, addresses, user_preferences, user_activity_logs | User profiles |
| `product_db` | products, categories, brands, product_variants, product_attributes, product_images | Catalog |
| `inventory_db` | inventory_items, stock_reservations, stock_movements, warehouses | Stock management |
| `cart_db` | carts, cart_items, cart_coupons, cart_abandonment_logs | Shopping carts |
| `order_db` | orders, order_items, shipping_details, order_status_history, returns, invoices | Orders |
| `payment_db` | payments, payment_methods, transactions, refunds, fraud_checks | Payments |
| `notification_db` | notifications, notification_templates, delivery_logs, email_queue | Notifications |
| `review_db` | reviews, review_votes, review_media, aggregated_ratings | Reviews |
| `recommendation_db` | user_product_interactions, product_similarities, user_embeddings | ML |

See [docs/database/database-schemas.sql](docs/database/database-schemas.sql) for complete DDL.

### Running Migrations

```bash
# Connect to PostgreSQL
docker exec -it cf-postgres psql -U commerceflow

# Run schema file
\i /docker-entrypoint-initdb.d/database-schemas.sql
```

---

## Event-Driven Architecture

Apache Kafka serves as the backbone for asynchronous inter-service communication.

### Key Topics

| Topic | Events | Producers | Consumers |
|-------|--------|-----------|-----------|
| `user-created` | New registration | Auth | User, Analytics |
| `product-created` | New product | Product | Inventory, Search |
| `order-created` | Checkout complete | Order | Inventory, Analytics |
| `inventory-reserved` | Stock reserved | Inventory | Order (saga) |
| `payment-success` | Payment confirmed | Payment | Order (saga) |
| `payment-failed` | Payment declined | Payment | Order (saga) |
| `order-confirmed` | Order paid | Order | Notification, Analytics |
| `notification-send` | Send notification | Multiple | Notification |

See [docs/kafka-schemas/kafka-events.md](docs/kafka-schemas/kafka-events.md) for complete event payloads.

---

## Order Flow (Saga Pattern)

The order placement uses an **Orchestration-based Saga** pattern for distributed transaction management.

```
Customer Checkout
    │
    ▼
Order Service: CREATE order (local transaction)
    │
    ├──► Kafka: order-created ────────┐
    │                                  ▼
    │                          Inventory Service
    │                          RESERVE stock
    │                                  │
    │◄──────────────────────── Kafka: inventory-reserved
    │    (or inventory-reservation-failed → cancel order)
    │
    ├──► Kafka: payment-requested ────┐
    │                                  ▼
    │                          Payment Service
    │                          PROCESS payment
    │                                  │
    │◄──────────────────────── Kafka: payment-success
    │    (or payment-failed → release inventory, cancel order)
    │
Order Service: CONFIRM order
    │
    ├──► Kafka: order-confirmed ──────┐
    │                                  ▼
    │                          Notification Service
    │                          SEND confirmation email
    │
    └──► Kafka: notification-send
```

### Compensation on Failure

| Failure Point | Compensation Action |
|--------------|---------------------|
| Inventory unavailable | Cancel order |
| Payment failed | Release inventory reservation + Cancel order |
| Shipment lost | Refund payment + Update order status |

---

## Security

### JWT Authentication

- **Algorithm**: HMAC SHA-256 (development) / RSA-256 (production)
- **Access Token TTL**: 15 minutes
- **Refresh Token TTL**: 7 days (rotating)
- **Token Storage**: HTTP-only cookies + Authorization header

### Role-Based Access Control

| Role | Permissions |
|------|------------|
| `CUSTOMER` | Browse, purchase, review, wishlist |
| `SELLER` | Manage own products, fulfill orders, view seller analytics |
| `ADMIN` | Full system access, moderation, user management |

### Security Measures

- Password strength enforcement (8+ chars, mixed case, digit, special char)
- Rate limiting: 5 login attempts/minute per IP
- CORS configuration
- Input validation & sanitization
- SQL injection prevention via parameterized queries
- CSRF disabled for stateless JWT architecture

---

## Deployment

### Local Development (Docker Compose)

```bash
# Start all infrastructure services
docker-compose up -d

# View logs
docker-compose logs -f [service-name]

# Stop all
docker-compose down -v
```

### Production (Kubernetes)

```bash
# Apply base resources
kubectl apply -f k8s/base/

# Apply service deployments
kubectl apply -f k8s/services/

# Verify
kubectl get pods -n commerceflow
kubectl get svc -n commerceflow
```

### CI/CD Pipeline

GitHub Actions workflow:

```
Push to develop → Build & Test → Deploy to Staging
Push to main → Build & Test → Build Images → Canary Deploy to Production
```

See [.github/workflows/ci-cd.yml](.github/workflows/ci-cd.yml)

---

## Monitoring & Observability

### Metrics (Prometheus + Grafana)

- JVM metrics (memory, GC, threads)
- HTTP request latency & throughput
- Kafka consumer lag & throughput
- Database connection pool stats
- Custom business metrics (orders/min, revenue)

### Health Checks

All services expose Spring Boot Actuator endpoints:

```
GET /actuator/health          → Overall health
GET /actuator/health/liveness → Kubernetes liveness probe
GET /actuator/health/readiness → Kubernetes readiness probe
GET /actuator/metrics         → Application metrics
GET /actuator/prometheus      → Prometheus scrape endpoint
```

### Dashboards

- **Service Overview**: Uptime, error rates, latency p95/p99
- **Business Metrics**: Orders, revenue, active users
- **Infrastructure**: CPU, memory, disk, network
- **Kafka**: Consumer lag, topic throughput

---

## Roadmap

### Phase 1: Foundation (Completed)
- [x] Architecture documentation
- [x] Docker Compose infrastructure (PostgreSQL + MySQL + Redis + Kafka)
- [x] Common shared library
- [x] Service discovery (Eureka)
- [x] API Gateway with routing
- [x] Auth Service with JWT, RBAC, refresh tokens, remember me
- [x] React + Vite + Tailwind frontend with premium UI
- [x] Order Service with Saga pattern

### Phase 2: Core Commerce (In Progress)
- [ ] Product Service (catalog, search)
- [ ] Cart Service with Redis
- [ ] Inventory Service (stock management)
- [ ] Payment Service integration
- [ ] Notification Service

### Phase 3: Enhancement (Planned)
- [ ] Recommendation engine
- [ ] Review & rating system
- [ ] Wishlist Service
- [ ] Seller portal
- [ ] Admin dashboard
- [ ] Analytics pipeline

### Phase 4: DevOps & Scale (Planned)
- [ ] Complete Kubernetes deployment
- [ ] CI/CD pipeline optimization
- [ ] Performance tuning
- [ ] Load testing
- [ ] Security audit

### Phase 5: AI Integration (Planned)
- [ ] Personalized recommendations
- [ ] Fraud detection ML
- [ ] Demand forecasting
- [ ] Chatbot integration

---

## Project Structure

```
commerceflow/
├── api-gateway/              # API Gateway (routing, auth, rate limiting)
├── auth-service/             # Authentication & Authorization (JWT, RBAC)
├── common-lib/               # Shared DTOs, events, security, exceptions
├── docs/
│   ├── ARCHITECTURE.md       # Complete system architecture
│   ├── database/             # Database schemas & migrations
│   │   ├── database-schemas.sql
│   │   └── init-databases.sql
│   └── kafka-schemas/        # Kafka event schemas
│       └── kafka-events.md
├── eureka-server/            # Service discovery
├── infra/                    # Infrastructure configs
│   ├── grafana/
│   └── prometheus/
├── inventory-service/        # Inventory management
├── k8s/                      # Kubernetes manifests
│   ├── base/                 # Namespaces, ConfigMaps, Secrets
│   └── services/             # Service deployments
├── order-service/            # Order management with Saga
├── product-service/          # Product catalog
├── .github/workflows/        # CI/CD pipelines
├── frontend/                 # React + Vite + Tailwind UI
│   ├── src/
│   │   ├── components/ui/    # Reusable UI components
│   │   ├── pages/            # Login, Signup, Profile pages
│   │   ├── services/         # API integration (Axios)
│   │   ├── hooks/            # Custom React hooks
│   │   └── types/            # TypeScript types
│   ├── package.json
│   └── vite.config.ts
├── docker-compose.yml        # Local development stack
├── mysql-init.sql            # MySQL auth database schema
└── README.md                 # This file
```

---

## Learning Outcomes

This project demonstrates expertise in:

- **System Design**: Microservices, event-driven architecture, CQRS
- **Distributed Systems**: Sagas, eventual consistency, CAP theorem
- **Security**: JWT, RBAC, OAuth2, secure coding practices
- **Data Management**: Database-per-service, distributed transactions
- **Cloud Native**: Docker, Kubernetes, service mesh concepts
- **Observability**: Metrics, logging, tracing, alerting
- **Performance**: Caching strategies, asynchronous processing
- **DevOps**: CI/CD, infrastructure as code, containerization

---

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

---

## License

This project is licensed under the MIT License.

---

## Acknowledgments

Built as a portfolio project to demonstrate senior backend engineering capabilities. Designed for learning and interview preparation in system design and distributed systems.

**Keywords**: Java, Spring Boot, Microservices, Kafka, PostgreSQL, Redis, Docker, Kubernetes, JWT, Saga Pattern, Event-Driven Architecture, E-Commerce
