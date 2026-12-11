ALTER TABLE insurance_products
    ADD COLUMN activated_at TIMESTAMP(6) NULL,
    ADD COLUMN deactivated_at TIMESTAMP(6) NULL;