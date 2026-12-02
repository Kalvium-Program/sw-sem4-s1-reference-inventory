-- Inventory and Purchase Management: schema

CREATE TABLE roles (
    id   BIGSERIAL PRIMARY KEY,
    name VARCHAR(20) NOT NULL UNIQUE CHECK (name IN ('ADMIN', 'MANAGER', 'STAFF'))
);

CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles (id),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE suppliers (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(100) NOT NULL UNIQUE,
    email      VARCHAR(120),
    phone      VARCHAR(20),
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE products (
    id            BIGSERIAL PRIMARY KEY,
    sku           VARCHAR(30)    NOT NULL UNIQUE,
    name          VARCHAR(120)   NOT NULL,
    category      VARCHAR(40)    NOT NULL,
    price         NUMERIC(10, 2) NOT NULL CHECK (price > 0),
    stock         INTEGER        NOT NULL DEFAULT 0 CHECK (stock >= 0),
    reorder_level INTEGER        NOT NULL DEFAULT 0 CHECK (reorder_level >= 0),
    supplier_id   BIGINT         NOT NULL REFERENCES suppliers (id),
    active        BOOLEAN        NOT NULL DEFAULT TRUE,
    version       BIGINT         NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ    NOT NULL DEFAULT now()
);
CREATE INDEX idx_products_category ON products (category);
CREATE INDEX idx_products_supplier ON products (supplier_id);

CREATE TABLE purchase_requests (
    id            BIGSERIAL PRIMARY KEY,
    product_id    BIGINT       NOT NULL REFERENCES products (id),
    quantity      INTEGER      NOT NULL CHECK (quantity > 0),
    status        VARCHAR(20)  NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'RECEIVED', 'CANCELLED')),
    reason        VARCHAR(300) NOT NULL,
    requested_by  BIGINT       NOT NULL REFERENCES users (id),
    decided_by    BIGINT       REFERENCES users (id),
    decision_note VARCHAR(300),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    decided_at    TIMESTAMPTZ,
    received_at   TIMESTAMPTZ
);
CREATE INDEX idx_requests_status ON purchase_requests (status);
CREATE INDEX idx_requests_requested_by ON purchase_requests (requested_by);

CREATE TABLE stock_movements (
    id                   BIGSERIAL PRIMARY KEY,
    product_id           BIGINT       NOT NULL REFERENCES products (id),
    type                 VARCHAR(20)  NOT NULL CHECK (type IN ('RECEIPT', 'ADJUSTMENT')),
    quantity_change      INTEGER      NOT NULL CHECK (quantity_change <> 0),
    balance_after        INTEGER      NOT NULL CHECK (balance_after >= 0),
    note                 VARCHAR(200),
    reference_request_id BIGINT       REFERENCES purchase_requests (id),
    created_by           VARCHAR(50)  NOT NULL,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_movements_product ON stock_movements (product_id, created_at DESC);
