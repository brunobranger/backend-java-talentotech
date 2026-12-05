-- Usuarios, asociación de carrito/orden y agregados de pago/envío.

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

ALTER TABLE carts ADD COLUMN user_id BIGINT NULL;
ALTER TABLE carts ADD CONSTRAINT fk_carts_user FOREIGN KEY (user_id) REFERENCES users (id);
CREATE INDEX idx_carts_user_status ON carts (user_id, status);

ALTER TABLE orders ADD COLUMN user_id BIGINT NULL;
ALTER TABLE orders ADD COLUMN recipient_name VARCHAR(255) NULL;
ALTER TABLE orders ADD COLUMN street VARCHAR(255) NULL;
ALTER TABLE orders ADD COLUMN city VARCHAR(255) NULL;
ALTER TABLE orders ADD COLUMN state VARCHAR(255) NULL;
ALTER TABLE orders ADD COLUMN postal_code VARCHAR(20) NULL;
ALTER TABLE orders ADD COLUMN country VARCHAR(100) NULL;
ALTER TABLE orders ADD COLUMN phone VARCHAR(50) NULL;
ALTER TABLE orders ADD CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id);
CREATE INDEX idx_orders_user ON orders (user_id);

CREATE TABLE payments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    public_id VARCHAR(36) NOT NULL,
    order_id BIGINT NOT NULL,
    provider VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    transaction_id VARCHAR(255) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_payments_public_id UNIQUE (public_id),
    CONSTRAINT fk_payments_order FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX idx_payments_order ON payments (order_id);
CREATE INDEX idx_payments_order_status ON payments (order_id, status);

CREATE TABLE shipments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    public_id VARCHAR(36) NOT NULL,
    order_id BIGINT NOT NULL,
    carrier VARCHAR(100) NOT NULL,
    tracking_number VARCHAR(255) NULL,
    status VARCHAR(20) NOT NULL,
    recipient_name VARCHAR(255) NULL,
    street VARCHAR(255) NULL,
    city VARCHAR(255) NULL,
    state VARCHAR(255) NULL,
    postal_code VARCHAR(20) NULL,
    country VARCHAR(100) NULL,
    phone VARCHAR(50) NULL,
    shipped_at DATETIME(6) NULL,
    delivered_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_shipments_public_id UNIQUE (public_id),
    CONSTRAINT uk_shipments_order UNIQUE (order_id),
    CONSTRAINT fk_shipments_order FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
