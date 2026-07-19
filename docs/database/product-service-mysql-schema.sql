-- ============================================================================
-- CommerceFlow - Product Service MySQL Schema
-- Database-per-service pattern. Mirrors the canonical product_db design but
-- in MySQL 8.0 syntax (AUTO_INCREMENT, no partial indexes, ENUM columns,
-- InnoDB + utf8mb4), extended with the Session-5 master-prompt domain fields:
--   * status            (ACTIVE / OUT_OF_STOCK / DISCONTINUED)
--   * discount_percentage
--   * stock_quantity     (denormalized; kept in sync from inventory-service
--                         via the inventory-updated / inventory-out-of-stock
--                         Kafka events — single source of truth is inventory)
--   * avg_rating         (master-prompt "average_rating"; kept in sync from
--                         review-service via review-created events)
-- ----------------------------------------------------------------------------
-- NOTE: This diverges from CLAUDE.md's "other services use PostgreSQL"
-- convention by explicit user decision (Session 5). Product service runs on
-- the shared MySQL instance (docker-compose `mysql`, host port 3307).
-- ============================================================================

CREATE DATABASE IF NOT EXISTS product_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE product_db;

-- ----------------------------------------------------------------------------
-- brands
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS brands (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    slug        VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    logo_url    VARCHAR(500),
    website     VARCHAR(255),
    is_active   BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_brands_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- categories (self-referencing hierarchy via parent_id)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS categories (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    parent_id   BIGINT NULL,
    name        VARCHAR(100) NOT NULL UNIQUE,
    slug        VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    image_url   VARCHAR(500),
    sort_order  INT NOT NULL DEFAULT 0,
    is_active   BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_categories_parent FOREIGN KEY (parent_id)
        REFERENCES categories(id) ON DELETE SET NULL,
    INDEX idx_categories_parent (parent_id),
    INDEX idx_categories_slug (slug),
    INDEX idx_categories_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- products (aggregate root)
--   Master-prompt alignment fields:
--     status              ENUM (ACTIVE, OUT_OF_STOCK, DISCONTINUED)
--     discount_percentage DECIMAL(5,2)  -- 0.00 - 100.00
--     stock_quantity      INT           -- denormalized from inventory-service
--     avg_rating          DECIMAL(2,1)  -- master-prompt "average_rating"
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS products (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    seller_id           BIGINT NOT NULL,
    brand_id            BIGINT NULL,
    sku                 VARCHAR(100) NOT NULL UNIQUE,
    name                VARCHAR(255) NOT NULL,
    slug                VARCHAR(255) NOT NULL UNIQUE,
    description         TEXT,
    short_description   VARCHAR(500),
    price               DECIMAL(15,2) NOT NULL,
    compare_price       DECIMAL(15,2) NULL,
    cost_price          DECIMAL(15,2) NULL,
    weight_kg           DECIMAL(8,3) NULL,
    -- Master-prompt domain fields
    status              ENUM('ACTIVE','OUT_OF_STOCK','DISCONTINUED') NOT NULL DEFAULT 'ACTIVE',
    discount_percentage DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    stock_quantity      INT NOT NULL DEFAULT 0,
    avg_rating          DECIMAL(2,1) NOT NULL DEFAULT 0.0,
    -- Catalog flags
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    is_featured         BOOLEAN NOT NULL DEFAULT FALSE,
    review_count        INT NOT NULL DEFAULT 0,
    -- SEO
    seo_title           VARCHAR(70),
    seo_description     VARCHAR(160),
    meta_keywords       VARCHAR(255),
    -- Optimistic locking
    version             BIGINT NOT NULL DEFAULT 0,
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_products_brand FOREIGN KEY (brand_id)
        REFERENCES brands(id) ON DELETE SET NULL,
    CONSTRAINT chk_products_price CHECK (price >= 0),
    CONSTRAINT chk_products_discount CHECK (discount_percentage >= 0 AND discount_percentage <= 100),
    CONSTRAINT chk_products_stock CHECK (stock_quantity >= 0),
    INDEX idx_products_seller (seller_id),
    INDEX idx_products_brand (brand_id),
    INDEX idx_products_active (is_active),
    INDEX idx_products_featured (is_featured),
    INDEX idx_products_status (status),
    INDEX idx_products_slug (slug),
    INDEX idx_products_price (price),
    INDEX idx_products_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- product_categories (many-to-many join with is_primary flag)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS product_categories (
    product_id  BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    is_primary  BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (product_id, category_id),
    CONSTRAINT fk_pc_product FOREIGN KEY (product_id)
        REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT fk_pc_category FOREIGN KEY (category_id)
        REFERENCES categories(id) ON DELETE CASCADE,
    INDEX idx_pc_category (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- product_variants
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS product_variants (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id        BIGINT NOT NULL,
    sku               VARCHAR(100) NOT NULL UNIQUE,
    name              VARCHAR(100),
    price_adjustment  DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    weight_adjustment DECIMAL(8,3) NOT NULL DEFAULT 0.000,
    is_active         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_variants_product FOREIGN KEY (product_id)
        REFERENCES products(id) ON DELETE CASCADE,
    INDEX idx_variants_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- product_attributes (free-form key/value pairs)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS product_attributes (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id    BIGINT NOT NULL,
    name          VARCHAR(100) NOT NULL,
    value         VARCHAR(255) NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_attrs_product FOREIGN KEY (product_id)
        REFERENCES products(id) ON DELETE CASCADE,
    INDEX idx_attrs_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- product_images (a product has many images; one may be primary)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS product_images (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id  BIGINT NOT NULL,
    variant_id  BIGINT NULL,
    url         VARCHAR(500) NOT NULL,
    alt_text    VARCHAR(255),
    sort_order  INT NOT NULL DEFAULT 0,
    is_primary  BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_images_product FOREIGN KEY (product_id)
        REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT fk_images_variant FOREIGN KEY (variant_id)
        REFERENCES product_variants(id) ON DELETE SET NULL,
    INDEX idx_images_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- Seed categories (so the customer store + admin dashboard aren't empty)
-- ----------------------------------------------------------------------------
INSERT INTO categories (name, slug, description, sort_order, is_active) VALUES
('Electronics', 'electronics', 'Gadgets, computers, and accessories', 1, TRUE),
('Audio', 'audio', 'Headphones, speakers, and microphones', 2, TRUE),
('Wearables', 'wearables', 'Smartwatches and fitness trackers', 3, TRUE),
('Home & Kitchen', 'home-kitchen', 'Appliances and home goods', 4, TRUE),
('Books', 'books', 'Print and digital books', 5, TRUE)
ON DUPLICATE KEY UPDATE name = VALUES(name);

-- ----------------------------------------------------------------------------
-- Seed brands
-- ----------------------------------------------------------------------------
INSERT INTO brands (name, slug, description, is_active) VALUES
('Acme', 'acme', 'Acme Corporation — general merchandise', TRUE),
('Northwind', 'northwind', 'Northwind Traders — electronics & audio', TRUE)
ON DUPLICATE KEY UPDATE name = VALUES(name);

-- ----------------------------------------------------------------------------
-- Seed products (sample catalog spanning categories)
--   Category/brand FKs are resolved by slug via subqueries so the inserts are
--   independent of auto-increment gaps and safe to re-run (ON DUPLICATE KEY
--   UPDATE on the unique sku).
-- ----------------------------------------------------------------------------
INSERT INTO products
    (sku, name, slug, description, short_description, seller_id, brand_id,
     price, compare_price, status, discount_percentage, stock_quantity,
     is_active, is_featured, seo_title, seo_description)
VALUES
    ('LAPTOP-PRO-15', 'Pro Laptop 15"', 'pro-laptop-15',
     '15-inch laptop with 16GB RAM and 512GB SSD.',
     'Powerful 15" laptop for work and play.',
     1, (SELECT id FROM brands WHERE slug = 'acme'),
     1299.99, 1499.99, 'ACTIVE', 13.34, 25,
     TRUE, TRUE, 'Pro Laptop 15"', 'Buy the Pro Laptop 15 inch.'),

    ('MOUSE-WIRELESS', 'Wireless Mouse', 'wireless-mouse',
     'Ergonomic 2.4GHz wireless mouse with USB-C charging.',
     'Comfortable wireless mouse.',
     1, (SELECT id FROM brands WHERE slug = 'acme'),
     29.99, 39.99, 'ACTIVE', 25.00, 150,
     TRUE, FALSE, 'Wireless Mouse', 'Ergonomic wireless mouse.'),

    ('HEADPHONE-ANC', 'ANC Headphones', 'anc-headphones',
     'Over-ear headphones with active noise cancellation.',
     'Noise-cancelling over-ear headphones.',
     2, (SELECT id FROM brands WHERE slug = 'northwind'),
     199.99, 249.99, 'ACTIVE', 20.00, 0,
     TRUE, TRUE, 'ANC Headphones', 'Active noise-cancelling headphones.'),

    ('SMARTWATCH-V2', 'Smartwatch V2', 'smartwatch-v2',
     'Fitness-tracking smartwatch with 7-day battery life.',
     '7-day battery smartwatch.',
     2, (SELECT id FROM brands WHERE slug = 'northwind'),
     249.00, NULL, 'OUT_OF_STOCK', 0.00, 0,
     TRUE, FALSE, 'Smartwatch V2', 'Smartwatch V2 fitness tracker.'),

    ('BLENDER-1000W', '1000W Blender', 'blender-1000w',
     'High-power kitchen blender with glass jug.',
     'Powerful 1000W kitchen blender.',
     1, (SELECT id FROM brands WHERE slug = 'acme'),
     89.99, 109.99, 'DISCONTINUED', 18.18, 0,
     FALSE, FALSE, '1000W Blender', '1000W kitchen blender.')
ON DUPLICATE KEY UPDATE name = VALUES(name);

-- ----------------------------------------------------------------------------
-- Seed product -> category associations (primary category per product)
-- ----------------------------------------------------------------------------
INSERT INTO product_categories (product_id, category_id, is_primary)
SELECT p.id, c.id, TRUE
FROM products p
JOIN categories c ON (
    (p.sku = 'LAPTOP-PRO-15'  AND c.slug = 'electronics') OR
    (p.sku = 'MOUSE-WIRELESS' AND c.slug = 'electronics') OR
    (p.sku = 'HEADPHONE-ANC'  AND c.slug = 'audio')       OR
    (p.sku = 'SMARTWATCH-V2'  AND c.slug = 'wearables')   OR
    (p.sku = 'BLENDER-1000W'  AND c.slug = 'home-kitchen')
)
ON DUPLICATE KEY UPDATE is_primary = VALUES(is_primary);

