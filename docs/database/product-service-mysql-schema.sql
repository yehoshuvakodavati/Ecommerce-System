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
    name        VARCHAR(100) NOT NULL,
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
