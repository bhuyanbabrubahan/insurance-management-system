ALTER TABLE insurance_products
    ADD COLUMN submitted_at TIMESTAMP(6) NULL,
    ADD COLUMN decision_at TIMESTAMP(6) NULL,
    ADD COLUMN decision_remarks VARCHAR(1000) NULL;