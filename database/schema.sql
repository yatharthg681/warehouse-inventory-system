CREATE DATABASE IF NOT EXISTS warehouse_db;
USE warehouse_db;

CREATE TABLE IF NOT EXISTS item (
    item_id BIGINT NOT NULL AUTO_INCREMENT,
    item_code VARCHAR(50) NOT NULL,
    item_name VARCHAR(150) NOT NULL,
    category VARCHAR(100) NULL,
    unit VARCHAR(50) NOT NULL,
    reorder_level DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_item PRIMARY KEY (item_id),
    CONSTRAINT uq_item_code UNIQUE (item_code),
    CONSTRAINT chk_item_reorder_level CHECK (reorder_level >= 0),
    INDEX idx_item_name (item_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS warehouse (
    warehouse_id BIGINT NOT NULL AUTO_INCREMENT,
    warehouse_code VARCHAR(50) NOT NULL,
    warehouse_name VARCHAR(150) NOT NULL,
    address VARCHAR(255) NULL,
    city VARCHAR(100) NULL,
    contact_person VARCHAR(100) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_warehouse PRIMARY KEY (warehouse_id),
    CONSTRAINT uq_warehouse_code UNIQUE (warehouse_code),
    INDEX idx_warehouse_name (warehouse_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS stock_receipt (
    receipt_id BIGINT NOT NULL AUTO_INCREMENT,
    receipt_number VARCHAR(50) NOT NULL,
    item_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    receipt_date DATE NOT NULL,
    quantity DECIMAL(12,2) NOT NULL,
    reference_number VARCHAR(100) NULL,
    remarks VARCHAR(500) NULL,
    CONSTRAINT pk_stock_receipt PRIMARY KEY (receipt_id),
    CONSTRAINT uq_receipt_number UNIQUE (receipt_number),
    CONSTRAINT fk_receipt_item FOREIGN KEY (item_id) REFERENCES item (item_id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_receipt_warehouse FOREIGN KEY (warehouse_id) REFERENCES warehouse (warehouse_id)
        ON DELETE RESTRICT,
    CONSTRAINT chk_receipt_quantity CHECK (quantity > 0),
    INDEX idx_receipt_item_warehouse (item_id, warehouse_id),
    INDEX idx_receipt_date (receipt_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS stock_issue (
    issue_id BIGINT NOT NULL AUTO_INCREMENT,
    issue_number VARCHAR(50) NOT NULL,
    item_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    issue_date DATE NOT NULL,
    quantity DECIMAL(12,2) NOT NULL,
    issued_to VARCHAR(150) NOT NULL,
    purpose VARCHAR(500) NULL,
    CONSTRAINT pk_stock_issue PRIMARY KEY (issue_id),
    CONSTRAINT uq_issue_number UNIQUE (issue_number),
    CONSTRAINT fk_issue_item FOREIGN KEY (item_id) REFERENCES item (item_id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_issue_warehouse FOREIGN KEY (warehouse_id) REFERENCES warehouse (warehouse_id)
        ON DELETE RESTRICT,
    CONSTRAINT chk_issue_quantity CHECK (quantity > 0),
    INDEX idx_issue_item_warehouse (item_id, warehouse_id),
    INDEX idx_issue_date (issue_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS stock_transfer (
    transfer_id BIGINT NOT NULL AUTO_INCREMENT,
    transfer_number VARCHAR(50) NOT NULL,
    item_id BIGINT NOT NULL,
    from_warehouse_id BIGINT NOT NULL,
    to_warehouse_id BIGINT NOT NULL,
    transfer_date DATE NOT NULL,
    quantity DECIMAL(12,2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT pk_stock_transfer PRIMARY KEY (transfer_id),
    CONSTRAINT uq_transfer_number UNIQUE (transfer_number),
    CONSTRAINT fk_transfer_item FOREIGN KEY (item_id) REFERENCES item (item_id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_transfer_from_warehouse FOREIGN KEY (from_warehouse_id) REFERENCES warehouse (warehouse_id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_transfer_to_warehouse FOREIGN KEY (to_warehouse_id) REFERENCES warehouse (warehouse_id)
        ON DELETE RESTRICT,
    CONSTRAINT chk_transfer_quantity CHECK (quantity > 0),
    CONSTRAINT chk_transfer_warehouses CHECK (from_warehouse_id <> to_warehouse_id),
    CONSTRAINT chk_transfer_status CHECK (status IN ('PENDING', 'COMPLETED', 'CANCELLED')),
    INDEX idx_transfer_item_from (item_id, from_warehouse_id, status),
    INDEX idx_transfer_item_to (item_id, to_warehouse_id, status),
    INDEX idx_transfer_date (transfer_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
