-- ============================================================
-- E-Commerce Microservices - Complete Database Schema
-- Run this script in MySQL to create all databases and tables
-- ============================================================

-- Create all databases
CREATE DATABASE IF NOT EXISTS user_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS product_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS cart_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS order_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS payment_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS notification_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- ============================================================
-- USER DATABASE
-- ============================================================
USE user_db;

CREATE TABLE IF NOT EXISTS users (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    first_name  VARCHAR(100) NOT NULL,
    last_name   VARCHAR(100) NOT NULL,
    email       VARCHAR(255) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    phone       VARCHAR(20),
    role        ENUM('CUSTOMER','ADMIN','VENDOR') NOT NULL DEFAULT 'CUSTOMER',
    active      TINYINT(1) NOT NULL DEFAULT 1,
    created_at  DATETIME(6),
    updated_at  DATETIME(6),
    INDEX idx_users_email (email),
    INDEX idx_users_role  (role)
);

-- Seed: Admin user (password: admin123)
INSERT IGNORE INTO users (first_name, last_name, email, password, role, active)
VALUES ('Admin', 'User', 'admin@ecommerce.com',
        '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8ioctEZbj4sR2HA.yGwTZ5.O.a7SC', 'ADMIN', 1);

-- ============================================================
-- PRODUCT DATABASE
-- ============================================================
USE product_db;

CREATE TABLE IF NOT EXISTS categories (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    INDEX idx_categories_name (name)
);

CREATE TABLE IF NOT EXISTS products (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    name           VARCHAR(255) NOT NULL,
    description    TEXT,
    price          DECIMAL(10,2) NOT NULL,
    stock_quantity INT NOT NULL DEFAULT 0,
    image_url      VARCHAR(500),
    sku            VARCHAR(100) UNIQUE,
    category_id    BIGINT,
    available      TINYINT(1) NOT NULL DEFAULT 1,
    created_at     DATETIME(6),
    updated_at     DATETIME(6),
    INDEX idx_products_category  (category_id),
    INDEX idx_products_sku       (sku),
    INDEX idx_products_available (available),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE SET NULL
);

-- Seed: Categories
INSERT IGNORE INTO categories (name, description) VALUES
    ('Electronics',  'Electronic gadgets and accessories'),
    ('Clothing',     'Apparel and fashion items'),
    ('Books',        'Books, e-books and magazines'),
    ('Home & Garden','Home decor and garden supplies'),
    ('Sports',       'Sports and outdoor equipment');

-- Seed: Products
INSERT IGNORE INTO products (name, description, price, stock_quantity, sku, category_id, available) VALUES
    ('iPhone 15 Pro',      'Apple iPhone 15 Pro 256GB',      999.99, 50, 'ELEC-001', 1, 1),
    ('Samsung Galaxy S24', 'Samsung Galaxy S24 128GB',       799.99, 40, 'ELEC-002', 1, 1),
    ('MacBook Air M2',     'Apple MacBook Air M2 8GB/256GB', 1099.99,20, 'ELEC-003', 1, 1),
    ('Nike Running Shoes', 'Nike Air Zoom Pegasus 40',       129.99,100, 'SPRT-001', 5, 1),
    ('Spring Boot Book',   'Spring Boot in Action - 2nd Ed', 49.99, 200, 'BOOK-001', 3, 1);

-- ============================================================
-- CART DATABASE
-- ============================================================
USE cart_db;

CREATE TABLE IF NOT EXISTS carts (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT NOT NULL UNIQUE,
    created_at DATETIME(6),
    updated_at DATETIME(6),
    INDEX idx_carts_user (user_id)
);

CREATE TABLE IF NOT EXISTS cart_items (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    cart_id      BIGINT NOT NULL,
    product_id   BIGINT NOT NULL,
    product_name VARCHAR(255),
    quantity     INT NOT NULL,
    unit_price   DECIMAL(10,2) NOT NULL,
    INDEX idx_cart_items_cart    (cart_id),
    INDEX idx_cart_items_product (product_id),
    CONSTRAINT fk_cart_items_cart FOREIGN KEY (cart_id) REFERENCES carts(id) ON DELETE CASCADE
);

-- ============================================================
-- ORDER DATABASE
-- ============================================================
USE order_db;

CREATE TABLE IF NOT EXISTS orders (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_number     VARCHAR(50) NOT NULL UNIQUE,
    user_id          BIGINT NOT NULL,
    status           ENUM('PENDING','CONFIRMED','PROCESSING','SHIPPED','DELIVERED','CANCELLED','REFUNDED') NOT NULL DEFAULT 'PENDING',
    total_amount     DECIMAL(12,2) NOT NULL,
    shipping_address TEXT,
    notes            TEXT,
    created_at       DATETIME(6),
    updated_at       DATETIME(6),
    INDEX idx_orders_user         (user_id),
    INDEX idx_orders_order_number (order_number),
    INDEX idx_orders_status       (status)
);

CREATE TABLE IF NOT EXISTS order_items (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id     BIGINT NOT NULL,
    product_id   BIGINT NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    quantity     INT NOT NULL,
    price        DECIMAL(10,2) NOT NULL,
    INDEX idx_order_items_order   (order_id),
    INDEX idx_order_items_product (product_id),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
);

-- ============================================================
-- PAYMENT DATABASE
-- ============================================================
USE payment_db;

CREATE TABLE IF NOT EXISTS payments (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id       BIGINT NOT NULL,
    user_id        BIGINT NOT NULL,
    amount         DECIMAL(12,2) NOT NULL,
    status         ENUM('PENDING','PROCESSING','COMPLETED','FAILED','REFUNDED','CANCELLED') NOT NULL DEFAULT 'PENDING',
    transaction_id VARCHAR(100) UNIQUE,
    payment_method ENUM('CREDIT_CARD','DEBIT_CARD','NET_BANKING','UPI','WALLET','COD'),
    failure_reason TEXT,
    paid_at        DATETIME(6),
    created_at     DATETIME(6),
    updated_at     DATETIME(6),
    INDEX idx_payments_order       (order_id),
    INDEX idx_payments_user        (user_id),
    INDEX idx_payments_transaction (transaction_id),
    INDEX idx_payments_status      (status)
);

-- ============================================================
-- NOTIFICATION DATABASE
-- ============================================================
USE notification_db;

CREATE TABLE IF NOT EXISTS notifications (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT,
    email          VARCHAR(255),
    subject        VARCHAR(255) NOT NULL,
    message        TEXT NOT NULL,
    type           ENUM('EMAIL','SMS','PUSH') NOT NULL DEFAULT 'EMAIL',
    status         ENUM('PENDING','SENT','FAILED') NOT NULL DEFAULT 'PENDING',
    reference_id   VARCHAR(100),
    reference_type VARCHAR(50),
    failure_reason TEXT,
    created_at     DATETIME(6),
    sent_at        DATETIME(6),
    INDEX idx_notifications_user      (user_id),
    INDEX idx_notifications_status    (status),
    INDEX idx_notifications_reference (reference_id, reference_type)
);
