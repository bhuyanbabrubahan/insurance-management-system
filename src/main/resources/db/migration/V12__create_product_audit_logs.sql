CREATE TABLE product_audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,

    product_id BIGINT NOT NULL,
    insurer_id BIGINT NOT NULL,
    actor_id BIGINT NULL,

    action VARCHAR(50) NOT NULL,
    details VARCHAR(1000) NULL,

    old_values TEXT NULL,
    new_values TEXT NULL,

    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NULL,

    PRIMARY KEY (id),

    CONSTRAINT fk_product_audit_product
        FOREIGN KEY (product_id)
        REFERENCES insurance_products(id),

    INDEX idx_product_audit_product_created
        (product_id, created_at),

    INDEX idx_product_audit_insurer
        (insurer_id),

    INDEX idx_product_audit_action
        (action),

    INDEX idx_product_audit_actor
        (actor_id)
);