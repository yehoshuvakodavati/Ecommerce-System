-- ============================================================================
-- CommerceFlow - Complete Database Schemas
-- Database Per Service Pattern
-- PostgreSQL 15+
-- ============================================================================

-- ============================================================================
-- 1. AUTH DATABASE (auth_db)
-- ============================================================================
CREATE DATABASE auth_db;
\c auth_db;

CREATE TABLE roles (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(50) NOT NULL UNIQUE,
    description TEXT,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE permissions (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    resource    VARCHAR(50) NOT NULL,
    action      VARCHAR(50) NOT NULL,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE role_permissions (
    role_id       BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    first_name      VARCHAR(100),
    last_name       VARCHAR(100),
    phone           VARCHAR(20),
    is_active       BOOLEAN DEFAULT TRUE,
    is_email_verified BOOLEAN DEFAULT FALSE,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_login_at   TIMESTAMP
);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    granted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    granted_by BIGINT,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE refresh_tokens (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(255) NOT NULL UNIQUE,
    device_info VARCHAR(255),
    ip_address  INET,
    expires_at  TIMESTAMP NOT NULL,
    revoked_at  TIMESTAMP,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_expires ON refresh_tokens(expires_at);

CREATE TABLE password_reset_tokens (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(255) NOT NULL UNIQUE,
    expires_at  TIMESTAMP NOT NULL,
    used_at     TIMESTAMP,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_pw_reset_tokens_user ON password_reset_tokens(user_id);
CREATE INDEX idx_pw_reset_tokens_expires ON password_reset_tokens(expires_at);

CREATE TABLE email_verifications (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(255) NOT NULL UNIQUE,
    email       VARCHAR(255) NOT NULL,
    expires_at  TIMESTAMP NOT NULL,
    verified_at TIMESTAMP,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_active ON users(is_active) WHERE is_active = TRUE;

-- Seed data
INSERT INTO roles (name, description) VALUES
('CUSTOMER', 'Standard customer role'),
('SELLER', 'Can list and sell products'),
('ADMIN', 'Full system administration');

INSERT INTO permissions (name, resource, action) VALUES
('user:read', 'user', 'read'),
('user:write', 'user', 'write'),
('product:read', 'product', 'read'),
('product:write', 'product', 'write'),
('order:read', 'order', 'read'),
('order:write', 'order', 'write'),
('admin:full', 'admin', 'full');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'CUSTOMER' AND p.action = 'read';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'SELLER' AND (p.resource IN ('product','order') OR p.action = 'read');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ADMIN';

-- ============================================================================
-- 2. USER DATABASE (user_db)
-- ============================================================================
CREATE DATABASE user_db;
\c user_db;

CREATE TABLE user_profiles (
    id              BIGSERIAL PRIMARY KEY,
    auth_user_id    BIGINT NOT NULL UNIQUE,
    username        VARCHAR(50) UNIQUE,
    bio             TEXT,
    avatar_url      VARCHAR(500),
    date_of_birth   DATE,
    gender          VARCHAR(20),
    preferred_language VARCHAR(10) DEFAULT 'en',
    currency        VARCHAR(3) DEFAULT 'USD',
    timezone        VARCHAR(50) DEFAULT 'UTC',
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE addresses (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES user_profiles(auth_user_id) ON DELETE CASCADE,
    type            VARCHAR(20) NOT NULL CHECK (type IN ('SHIPPING', 'BILLING')),
    label           VARCHAR(50),
    recipient_name  VARCHAR(200) NOT NULL,
    street_address  VARCHAR(255) NOT NULL,
    apartment_suite VARCHAR(50),
    city            VARCHAR(100) NOT NULL,
    state_province  VARCHAR(100) NOT NULL,
    postal_code     VARCHAR(20) NOT NULL,
    country         VARCHAR(2) NOT NULL DEFAULT 'US',
    phone           VARCHAR(20),
    is_default      BOOLEAN DEFAULT FALSE,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE user_preferences (
    id                      BIGSERIAL PRIMARY KEY,
    user_id                 BIGINT NOT NULL REFERENCES user_profiles(auth_user_id) ON DELETE CASCADE,
    email_marketing         BOOLEAN DEFAULT TRUE,
    sms_notifications       BOOLEAN DEFAULT TRUE,
    push_notifications      BOOLEAN DEFAULT TRUE,
    order_updates_email     BOOLEAN DEFAULT TRUE,
    order_updates_sms       BOOLEAN DEFAULT FALSE,
    promotional_emails      BOOLEAN DEFAULT TRUE,
    created_at              TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE user_activity_logs (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    activity    VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50),
    entity_id   BIGINT,
    metadata    JSONB,
    ip_address  INET,
    user_agent  TEXT,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_activity_user ON user_activity_logs(user_id);
CREATE INDEX idx_activity_created ON user_activity_logs(created_at);
CREATE INDEX idx_addresses_user ON addresses(user_id);

-- ============================================================================
-- 3. PRODUCT DATABASE (product_db)
-- ============================================================================
CREATE DATABASE product_db;
\c product_db;

CREATE TABLE brands (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    slug        VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    logo_url    VARCHAR(500),
    website     VARCHAR(255),
    is_active   BOOLEAN DEFAULT TRUE,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_brands_slug ON brands(slug);

CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    parent_id   BIGINT REFERENCES categories(id),
    name        VARCHAR(100) NOT NULL,
    slug        VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    image_url   VARCHAR(500),
    sort_order  INT DEFAULT 0,
    is_active   BOOLEAN DEFAULT TRUE,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_categories_parent ON categories(parent_id);
CREATE INDEX idx_categories_slug ON categories(slug);
CREATE INDEX idx_categories_active ON categories(is_active) WHERE is_active = TRUE;

CREATE TABLE products (
    id              BIGSERIAL PRIMARY KEY,
    seller_id       BIGINT NOT NULL,
    brand_id        BIGINT REFERENCES brands(id),
    sku             VARCHAR(100) NOT NULL UNIQUE,
    name            VARCHAR(255) NOT NULL,
    slug            VARCHAR(255) NOT NULL UNIQUE,
    description     TEXT,
    short_description VARCHAR(500),
    price           DECIMAL(15,2) NOT NULL,
    compare_price   DECIMAL(15,2),
    cost_price      DECIMAL(15,2),
    weight_kg       DECIMAL(8,3),
    is_active       BOOLEAN DEFAULT TRUE,
    is_featured     BOOLEAN DEFAULT FALSE,
    avg_rating      DECIMAL(2,1) DEFAULT 0.0,
    review_count    INT DEFAULT 0,
    seo_title       VARCHAR(70),
    seo_description VARCHAR(160),
    meta_keywords   VARCHAR(255),
    version         BIGINT NOT NULL DEFAULT 0,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_products_seller ON products(seller_id);
CREATE INDEX idx_products_brand ON products(brand_id);
CREATE INDEX idx_products_active ON products(is_active) WHERE is_active = TRUE;
CREATE INDEX idx_products_featured ON products(is_featured) WHERE is_featured = TRUE;
CREATE INDEX idx_products_slug ON products(slug);
CREATE INDEX idx_products_price ON products(price);
CREATE INDEX idx_products_created ON products(created_at DESC);

CREATE TABLE product_categories (
    product_id  BIGINT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES categories(id) ON DELETE CASCADE,
    is_primary  BOOLEAN DEFAULT FALSE,
    PRIMARY KEY (product_id, category_id)
);
CREATE INDEX idx_pc_category ON product_categories(category_id);

CREATE TABLE product_variants (
    id              BIGSERIAL PRIMARY KEY,
    product_id      BIGINT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    sku             VARCHAR(100) NOT NULL UNIQUE,
    name            VARCHAR(100),
    price_adjustment DECIMAL(10,2) DEFAULT 0.00,
    weight_adjustment DECIMAL(8,3) DEFAULT 0.000,
    is_active       BOOLEAN DEFAULT TRUE,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_variants_product ON product_variants(product_id);

CREATE TABLE product_attributes (
    id          BIGSERIAL PRIMARY KEY,
    product_id  BIGINT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    name        VARCHAR(100) NOT NULL,
    value       VARCHAR(255) NOT NULL,
    display_order INT DEFAULT 0,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_attrs_product ON product_attributes(product_id);

CREATE TABLE product_images (
    id          BIGSERIAL PRIMARY KEY,
    product_id  BIGINT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    variant_id  BIGINT REFERENCES product_variants(id) ON DELETE SET NULL,
    url         VARCHAR(500) NOT NULL,
    alt_text    VARCHAR(255),
    sort_order  INT DEFAULT 0,
    is_primary  BOOLEAN DEFAULT FALSE,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_images_product ON product_images(product_id);

-- ============================================================================
-- 4. INVENTORY DATABASE (inventory_db)
-- ============================================================================
CREATE DATABASE inventory_db;
\c inventory_db;

CREATE TABLE warehouses (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    code            VARCHAR(20) NOT NULL UNIQUE,
    address         TEXT NOT NULL,
    city            VARCHAR(100),
    country         VARCHAR(2) DEFAULT 'US',
    is_active       BOOLEAN DEFAULT TRUE,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE inventory_items (
    id                  BIGSERIAL PRIMARY KEY,
    product_id          BIGINT NOT NULL,
    variant_id          BIGINT,
    warehouse_id        BIGINT REFERENCES warehouses(id),
    sku                 VARCHAR(100) NOT NULL,
    quantity_available  INT NOT NULL DEFAULT 0 CHECK (quantity_available >= 0),
    quantity_reserved   INT NOT NULL DEFAULT 0 CHECK (quantity_reserved >= 0),
    reorder_level       INT NOT NULL DEFAULT 10,
    reorder_quantity    INT NOT NULL DEFAULT 50,
    version             BIGINT DEFAULT 0,
    last_restocked_at   TIMESTAMP,
    updated_at          TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(product_id, variant_id, warehouse_id)
);
CREATE INDEX idx_inv_product ON inventory_items(product_id);
CREATE INDEX idx_inv_variant ON inventory_items(variant_id);
CREATE INDEX idx_inv_warehouse ON inventory_items(warehouse_id);
CREATE INDEX idx_inv_low_stock ON inventory_items(quantity_available)
    WHERE quantity_available <= reorder_level;

CREATE TABLE stock_reservations (
    id              BIGSERIAL PRIMARY KEY,
    product_id      BIGINT NOT NULL,
    variant_id      BIGINT,
    order_id        BIGINT NOT NULL,
    quantity        INT NOT NULL CHECK (quantity > 0),
    reserved_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at      TIMESTAMP NOT NULL,
    status          VARCHAR(20) DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'USED', 'RELEASED', 'EXPIRED')),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_reservations_order ON stock_reservations(order_id);
CREATE INDEX idx_reservations_expires ON stock_reservations(expires_at)
    WHERE status = 'ACTIVE';

CREATE TABLE stock_movements (
    id              BIGSERIAL PRIMARY KEY,
    inventory_item_id BIGINT NOT NULL REFERENCES inventory_items(id),
    type            VARCHAR(20) NOT NULL CHECK (type IN ('IN', 'OUT', 'ADJUSTMENT', 'RESERVE', 'RELEASE', 'RETURN')),
    quantity        INT NOT NULL,
    previous_qty    INT NOT NULL,
    new_qty         INT NOT NULL,
    reference_type  VARCHAR(50),
    reference_id    BIGINT,
    reason          TEXT,
    performed_by    BIGINT,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_movements_item ON stock_movements(inventory_item_id);
CREATE INDEX idx_movements_reference ON stock_movements(reference_type, reference_id);
CREATE INDEX idx_movements_created ON stock_movements(created_at DESC);

CREATE TABLE inventory_thresholds (
    id              BIGSERIAL PRIMARY KEY,
    product_id      BIGINT NOT NULL,
    variant_id      BIGINT,
    warehouse_id    BIGINT REFERENCES warehouses(id),
    min_stock       INT NOT NULL DEFAULT 0,
    max_stock       INT,
    alert_enabled   BOOLEAN DEFAULT TRUE,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(product_id, variant_id, warehouse_id)
);

-- ============================================================================
-- 5. CART DATABASE (cart_db)
-- ============================================================================
CREATE DATABASE cart_db;
\c cart_db;

CREATE TABLE carts (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT,
    session_id      VARCHAR(255),
    status          VARCHAR(20) DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'CONVERTED', 'ABANDONED', 'EXPIRED')),
    currency        VARCHAR(3) DEFAULT 'USD',
    subtotal        DECIMAL(15,2) DEFAULT 0.00,
    discount_total  DECIMAL(15,2) DEFAULT 0.00,
    tax_total       DECIMAL(15,2) DEFAULT 0.00,
    grand_total     DECIMAL(15,2) DEFAULT 0.00,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at      TIMESTAMP,
    converted_at    TIMESTAMP,
    CONSTRAINT user_or_session CHECK (user_id IS NOT NULL OR session_id IS NOT NULL)
);
CREATE INDEX idx_carts_user ON carts(user_id) WHERE status = 'ACTIVE';
CREATE INDEX idx_carts_session ON carts(session_id) WHERE status = 'ACTIVE';
CREATE INDEX idx_carts_expires ON carts(expires_at) WHERE status = 'ACTIVE';

CREATE TABLE cart_items (
    id              BIGSERIAL PRIMARY KEY,
    cart_id         BIGINT NOT NULL REFERENCES carts(id) ON DELETE CASCADE,
    product_id      BIGINT NOT NULL,
    variant_id      BIGINT,
    sku             VARCHAR(100) NOT NULL,
    product_name    VARCHAR(255) NOT NULL,
    product_image   VARCHAR(500),
    quantity        INT NOT NULL DEFAULT 1 CHECK (quantity > 0),
    unit_price      DECIMAL(15,2) NOT NULL,
    total_price     DECIMAL(15,2) NOT NULL,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(cart_id, product_id, variant_id)
);
CREATE INDEX idx_cart_items_cart ON cart_items(cart_id);

CREATE TABLE cart_coupons (
    id          BIGSERIAL PRIMARY KEY,
    cart_id     BIGINT NOT NULL REFERENCES carts(id) ON DELETE CASCADE,
    code        VARCHAR(50) NOT NULL,
    discount_amount DECIMAL(15,2) DEFAULT 0.00,
    discount_percent DECIMAL(5,2) DEFAULT 0.00,
    applied_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE cart_abandonment_logs (
    id          BIGSERIAL PRIMARY KEY,
    cart_id     BIGINT NOT NULL REFERENCES carts(id),
    user_id     BIGINT,
    email       VARCHAR(255),
    triggered_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    reminder_sent_at TIMESTAMP,
    converted   BOOLEAN DEFAULT FALSE
);
CREATE INDEX idx_abandonment_triggered ON cart_abandonment_logs(triggered_at);

-- ============================================================================
-- 6. ORDER DATABASE (order_db)
-- ============================================================================
CREATE DATABASE order_db;
\c order_db;

CREATE TABLE orders (
    id              BIGSERIAL PRIMARY KEY,
    order_number    VARCHAR(50) NOT NULL UNIQUE,
    user_id         BIGINT NOT NULL,
    status          VARCHAR(20) DEFAULT 'CREATED' CHECK (status IN ('CREATED','VALIDATING','PAYMENT_PENDING','PAID','PROCESSING','SHIPPED','DELIVERED','COMPLETED','CANCELLED','REFUNDED','RETURNED')),
    currency        VARCHAR(3) DEFAULT 'USD',
    subtotal        DECIMAL(15,2) NOT NULL,
    shipping_cost   DECIMAL(15,2) DEFAULT 0.00,
    tax_amount      DECIMAL(15,2) DEFAULT 0.00,
    discount_amount DECIMAL(15,2) DEFAULT 0.00,
    grand_total     DECIMAL(15,2) NOT NULL,
    items_count     INT NOT NULL DEFAULT 0,
    notes           TEXT,
    internal_notes  TEXT,
    placed_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    paid_at         TIMESTAMP,
    shipped_at      TIMESTAMP,
    delivered_at    TIMESTAMP,
    cancelled_at    TIMESTAMP,
    cancel_reason   VARCHAR(255),
    version         BIGINT DEFAULT 0,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_orders_user ON orders(user_id);
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_orders_number ON orders(order_number);
CREATE INDEX idx_orders_placed ON orders(placed_at DESC);
CREATE INDEX idx_orders_paid ON orders(paid_at) WHERE status = 'PAID';

CREATE TABLE order_items (
    id              BIGSERIAL PRIMARY KEY,
    order_id        BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id      BIGINT NOT NULL,
    variant_id      BIGINT,
    sku             VARCHAR(100) NOT NULL,
    product_name    VARCHAR(255) NOT NULL,
    product_image   VARCHAR(500),
    quantity        INT NOT NULL CHECK (quantity > 0),
    unit_price      DECIMAL(15,2) NOT NULL,
    total_price     DECIMAL(15,2) NOT NULL,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_order_items_order ON order_items(order_id);
CREATE INDEX idx_order_items_product ON order_items(product_id);

CREATE TABLE shipping_details (
    id              BIGSERIAL PRIMARY KEY,
    order_id        BIGINT NOT NULL UNIQUE REFERENCES orders(id) ON DELETE CASCADE,
    recipient_name  VARCHAR(200) NOT NULL,
    street_address  VARCHAR(255) NOT NULL,
    apartment_suite VARCHAR(50),
    city            VARCHAR(100) NOT NULL,
    state_province  VARCHAR(100) NOT NULL,
    postal_code     VARCHAR(20) NOT NULL,
    country         VARCHAR(2) NOT NULL DEFAULT 'US',
    phone           VARCHAR(20),
    carrier         VARCHAR(50),
    tracking_number VARCHAR(100),
    shipped_at      TIMESTAMP,
    estimated_delivery TIMESTAMP,
    delivered_at    TIMESTAMP,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_shipping_tracking ON shipping_details(tracking_number);

CREATE TABLE order_status_history (
    id          BIGSERIAL PRIMARY KEY,
    order_id    BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    from_status VARCHAR(50),
    to_status   VARCHAR(50) NOT NULL,
    changed_by  BIGINT,
    reason      TEXT,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_status_history_order ON order_status_history(order_id);
CREATE INDEX idx_status_history_created ON order_status_history(created_at DESC);

CREATE TABLE returns (
    id              BIGSERIAL PRIMARY KEY,
    order_id        BIGINT NOT NULL REFERENCES orders(id),
    order_item_id   BIGINT NOT NULL REFERENCES order_items(id),
    status          VARCHAR(20) DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'SHIPPED', 'RECEIVED', 'REFUNDED', 'CLOSED')),
    reason          VARCHAR(100) NOT NULL,
    description     TEXT,
    requested_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    resolved_at     TIMESTAMP,
    refund_amount   DECIMAL(15,2),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_returns_order ON returns(order_id);

CREATE TABLE invoices (
    id              BIGSERIAL PRIMARY KEY,
    order_id        BIGINT NOT NULL REFERENCES orders(id),
    invoice_number  VARCHAR(50) NOT NULL UNIQUE,
    amount          DECIMAL(15,2) NOT NULL,
    tax_amount      DECIMAL(15,2) DEFAULT 0.00,
    issued_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    pdf_url         VARCHAR(500),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_invoices_order ON invoices(order_id);
CREATE INDEX idx_invoices_number ON invoices(invoice_number);

-- ============================================================================
-- 7. PAYMENT DATABASE (payment_db)
-- ============================================================================
CREATE DATABASE payment_db;
\c payment_db;

CREATE TABLE payment_methods (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    type            VARCHAR(20) NOT NULL CHECK (type IN ('CREDIT_CARD','DEBIT_CARD','WALLET','COD','BANK_TRANSFER')),
    provider        VARCHAR(50) NOT NULL,
    provider_token  VARCHAR(255),
    last_four       VARCHAR(4),
    expiry_month    INT,
    expiry_year     INT,
    card_brand      VARCHAR(20),
    billing_name    VARCHAR(200),
    is_default      BOOLEAN DEFAULT FALSE,
    is_active       BOOLEAN DEFAULT TRUE,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_pm_user ON payment_methods(user_id);

CREATE TABLE payments (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    order_id        BIGINT NOT NULL,
    payment_method_id BIGINT REFERENCES payment_methods(id),
    amount          DECIMAL(15,2) NOT NULL,
    currency        VARCHAR(3) DEFAULT 'USD',
    status          VARCHAR(20) DEFAULT 'PENDING' CHECK (status IN ('PENDING','PROCESSING','COMPLETED','FAILED','REFUNDED','CANCELLED')),
    provider        VARCHAR(50) NOT NULL,
    provider_txn_id VARCHAR(255),
    provider_response TEXT,
    error_code      VARCHAR(50),
    error_message   TEXT,
    processed_at    TIMESTAMP,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_payments_user ON payments(user_id);
CREATE INDEX idx_payments_order ON payments(order_id);
CREATE INDEX idx_payments_status ON payments(status);
CREATE INDEX idx_payments_provider_txn ON payments(provider_txn_id);

CREATE TABLE transactions (
    id              BIGSERIAL PRIMARY KEY,
    payment_id      BIGINT NOT NULL REFERENCES payments(id),
    type            VARCHAR(20) NOT NULL CHECK (type IN ('AUTHORIZE', 'CAPTURE', 'REFUND', 'VOID', 'CHARGEBACK')),
    amount          DECIMAL(15,2) NOT NULL,
    currency        VARCHAR(3) DEFAULT 'USD',
    status          VARCHAR(20) NOT NULL,
    provider_txn_id VARCHAR(255),
    metadata        TEXT,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_transactions_payment ON transactions(payment_id);

CREATE TABLE refunds (
    id              BIGSERIAL PRIMARY KEY,
    payment_id      BIGINT NOT NULL REFERENCES payments(id),
    order_id        BIGINT NOT NULL,
    amount          DECIMAL(15,2) NOT NULL,
    reason          VARCHAR(100) NOT NULL,
    status          VARCHAR(20) DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED')),
    provider_refund_id VARCHAR(255),
    processed_at    TIMESTAMP,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_refunds_payment ON refunds(payment_id);

CREATE TABLE fraud_checks (
    id              BIGSERIAL PRIMARY KEY,
    payment_id      BIGINT NOT NULL REFERENCES payments(id),
    risk_score      DECIMAL(3,2) NOT NULL,
    risk_level      VARCHAR(20) NOT NULL CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    rules_triggered JSONB,
    decision        VARCHAR(20) NOT NULL CHECK (decision IN ('ALLOW', 'REVIEW', 'BLOCK')),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================================
-- 8. NOTIFICATION DATABASE (notification_db)
-- ============================================================================
CREATE DATABASE notification_db;
\c notification_db;

CREATE TABLE notification_templates (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    channel     VARCHAR(20) NOT NULL CHECK (channel IN ('EMAIL', 'SMS', 'PUSH', 'IN_APP')),
    subject     VARCHAR(255),
    body        TEXT NOT NULL,
    variables   TEXT,
    is_active   BOOLEAN DEFAULT TRUE,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE notification_preferences (
    id                      BIGSERIAL PRIMARY KEY,
    user_id                 BIGINT NOT NULL UNIQUE,
    email_order_updates     BOOLEAN DEFAULT TRUE,
    email_promotions        BOOLEAN DEFAULT TRUE,
    email_security          BOOLEAN DEFAULT TRUE,
    sms_order_updates       BOOLEAN DEFAULT FALSE,
    sms_security            BOOLEAN DEFAULT TRUE,
    push_all                BOOLEAN DEFAULT TRUE,
    quiet_hours_start       TIME,
    quiet_hours_end         TIME,
    created_at              TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE notifications (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    type            VARCHAR(50) NOT NULL,
    channel         VARCHAR(20) NOT NULL,
    template_id     BIGINT REFERENCES notification_templates(id),
    subject         VARCHAR(255),
    body            TEXT,
    data            TEXT,
    is_read         BOOLEAN DEFAULT FALSE,
    read_at         TIMESTAMP,
    sent_at         TIMESTAMP,
    delivered_at    TIMESTAMP,
    failed_at       TIMESTAMP,
    failure_reason  TEXT,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_notif_user ON notifications(user_id);
CREATE INDEX idx_notif_unread ON notifications(user_id, is_read) WHERE is_read = FALSE;
CREATE INDEX idx_notif_created ON notifications(created_at DESC);

CREATE TABLE delivery_logs (
    id              BIGSERIAL PRIMARY KEY,
    notification_id BIGINT NOT NULL REFERENCES notifications(id),
    attempt         INT NOT NULL DEFAULT 1,
    status          VARCHAR(20) NOT NULL,
    provider        VARCHAR(50),
    provider_msg_id VARCHAR(255),
    response        TEXT,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_dl_notification ON delivery_logs(notification_id);

CREATE TABLE email_queue (
    id              BIGSERIAL PRIMARY KEY,
    to_address      VARCHAR(255) NOT NULL,
    subject         VARCHAR(255) NOT NULL,
    body_html       TEXT,
    body_text       TEXT,
    template_id     BIGINT REFERENCES notification_templates(id),
    template_data   TEXT,
    priority        INT DEFAULT 5,
    attempts        INT DEFAULT 0,
    max_attempts    INT DEFAULT 3,
    status          VARCHAR(20) DEFAULT 'PENDING',
    scheduled_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    sent_at         TIMESTAMP,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_email_queue_status ON email_queue(status, scheduled_at);

-- CQRS read model: notification service's local projection of users,
-- populated from user-created Kafka events so it can resolve userId -> email.
CREATE TABLE user_profiles (
    user_id     BIGINT PRIMARY KEY,
    email       VARCHAR(255) NOT NULL,
    first_name  VARCHAR(100),
    last_name   VARCHAR(100),
    username    VARCHAR(50),
    phone       VARCHAR(20),
    role        VARCHAR(100),
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================================
-- 9. REVIEW DATABASE (review_db)
-- ============================================================================
CREATE DATABASE review_db;
\c review_db;

CREATE TABLE reviews (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    product_id      BIGINT NOT NULL,
    order_id        BIGINT,
    rating          INT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    title           VARCHAR(200),
    content         TEXT NOT NULL,
    is_verified_purchase BOOLEAN DEFAULT FALSE,
    is_visible      BOOLEAN DEFAULT FALSE,
    moderation_status VARCHAR(20) DEFAULT 'PENDING' CHECK (moderation_status IN ('PENDING', 'APPROVED', 'REJECTED')),
    moderation_note TEXT,
    moderated_by    BIGINT,
    moderated_at    TIMESTAMP,
    helpful_count   INT DEFAULT 0,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_reviews_product ON reviews(product_id, moderation_status, is_visible);
CREATE INDEX idx_reviews_user ON reviews(user_id);
CREATE INDEX idx_reviews_order ON reviews(order_id);
CREATE INDEX idx_reviews_created ON reviews(created_at DESC);
CREATE INDEX idx_reviews_pending ON reviews(moderation_status) WHERE moderation_status = 'PENDING';

CREATE TABLE review_votes (
    id          BIGSERIAL PRIMARY KEY,
    review_id   BIGINT NOT NULL REFERENCES reviews(id) ON DELETE CASCADE,
    user_id     BIGINT NOT NULL,
    is_helpful  BOOLEAN NOT NULL,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(review_id, user_id)
);
CREATE INDEX idx_votes_review ON review_votes(review_id);

CREATE TABLE review_media (
    id          BIGSERIAL PRIMARY KEY,
    review_id   BIGINT NOT NULL REFERENCES reviews(id) ON DELETE CASCADE,
    url         VARCHAR(500) NOT NULL,
    type        VARCHAR(20) CHECK (type IN ('IMAGE', 'VIDEO')),
    sort_order  INT DEFAULT 0,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_media_review ON review_media(review_id);

CREATE TABLE aggregated_ratings (
    id              BIGSERIAL PRIMARY KEY,
    product_id      BIGINT NOT NULL UNIQUE,
    avg_rating      DECIMAL(2,1) DEFAULT 0.0,
    total_reviews   INT DEFAULT 0,
    rating_1_count  INT DEFAULT 0,
    rating_2_count  INT DEFAULT 0,
    rating_3_count  INT DEFAULT 0,
    rating_4_count  INT DEFAULT 0,
    rating_5_count  INT DEFAULT 0,
    last_calculated TIMESTAMP,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_agg_product ON aggregated_ratings(product_id);

-- ============================================================================
-- 10. RECOMMENDATION DATABASE (recommendation_db)
-- ============================================================================
CREATE DATABASE recommendation_db;
\c recommendation_db;

CREATE TABLE user_product_interactions (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    product_id      BIGINT NOT NULL,
    interaction_type VARCHAR(20) NOT NULL CHECK (interaction_type IN ('VIEW', 'CLICK', 'ADD_TO_CART', 'PURCHASE', 'WISHLIST', 'REVIEW')),
    weight          DECIMAL(4,2) NOT NULL,
    context         JSONB,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(user_id, product_id, interaction_type, DATE(created_at))
);
CREATE INDEX idx_upi_user ON user_product_interactions(user_id);
CREATE INDEX idx_upi_product ON user_product_interactions(product_id);
CREATE INDEX idx_upi_type ON user_product_interactions(interaction_type);

CREATE TABLE product_similarities (
    id              BIGSERIAL PRIMARY KEY,
    product_a_id    BIGINT NOT NULL,
    product_b_id    BIGINT NOT NULL,
    similarity_score DECIMAL(5,4) NOT NULL,
    algorithm       VARCHAR(50) NOT NULL,
    computed_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(product_a_id, product_b_id, algorithm)
);
CREATE INDEX idx_sim_a ON product_similarities(product_a_id);
CREATE INDEX idx_sim_score ON product_similarities(similarity_score DESC);

CREATE TABLE frequent_itemsets (
    id              BIGSERIAL PRIMARY KEY,
    antecedent_ids  BIGINT[] NOT NULL,
    consequent_ids  BIGINT[] NOT NULL,
    support         DECIMAL(5,4) NOT NULL,
    confidence      DECIMAL(5,4) NOT NULL,
    lift            DECIMAL(5,4) NOT NULL,
    computed_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE user_embeddings (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL UNIQUE,
    embedding       VECTOR(128),
    model_version   VARCHAR(20) NOT NULL,
    computed_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_ue_user ON user_embeddings(user_id);

CREATE TABLE recommendation_results (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT,
    session_id      VARCHAR(255),
    recommendation_type VARCHAR(50) NOT NULL,
    product_ids     BIGINT[] NOT NULL,
    scores          DECIMAL(5,4)[],
    generated_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at      TIMESTAMP NOT NULL
);
CREATE INDEX idx_rec_user ON recommendation_results(user_id, recommendation_type);
CREATE INDEX idx_rec_expires ON recommendation_results(expires_at);

-- ============================================================================
-- 11. ANALYTICS DATABASE (analytics_db) - TimescaleDB
-- ============================================================================
CREATE DATABASE analytics_db;
\c analytics_db;

CREATE EXTENSION IF NOT EXISTS timescaledb;

CREATE TABLE events (
    id              BIGSERIAL,
    event_time      TIMESTAMPTZ NOT NULL,
    event_type      VARCHAR(50) NOT NULL,
    user_id         BIGINT,
    session_id      VARCHAR(255),
    page_url        VARCHAR(500),
    product_id      BIGINT,
    metadata        JSONB,
    device_type     VARCHAR(20),
    browser         VARCHAR(50),
    os              VARCHAR(50),
    country         VARCHAR(2),
    ip_address      INET
);

SELECT create_hypertable('events', 'event_time', chunk_time_interval => INTERVAL '1 day');

CREATE INDEX idx_events_type_time ON events(event_type, event_time DESC);
CREATE INDEX idx_events_user ON events(user_id, event_time DESC);
CREATE INDEX idx_events_product ON events(product_id, event_time DESC);
CREATE INDEX idx_events_session ON events(session_id, event_time DESC);

CREATE MATERIALIZED VIEW daily_sales_summary AS
SELECT
    time_bucket('1 day', event_time) AS bucket,
    event_type,
    COUNT(*) as event_count,
    COUNT(DISTINCT user_id) as unique_users
FROM events
WHERE event_type IN ('purchase', 'add_to_cart', 'view')
GROUP BY bucket, event_type
WITH DATA;

CREATE TABLE metrics_snapshots (
    id              BIGSERIAL PRIMARY KEY,
    snapshot_time   TIMESTAMPTZ NOT NULL,
    metric_name     VARCHAR(100) NOT NULL,
    metric_value    DECIMAL(18,4) NOT NULL,
    dimensions      JSONB,
    UNIQUE(snapshot_time, metric_name, dimensions)
);

SELECT create_hypertable('metrics_snapshots', 'snapshot_time', chunk_time_interval => INTERVAL '1 day');
