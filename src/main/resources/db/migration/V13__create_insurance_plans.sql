CREATE TABLE insurance_plans (
    id BIGINT NOT NULL AUTO_INCREMENT,

    product_id BIGINT NOT NULL,

    plan_code VARCHAR(50) NOT NULL,
    plan_name VARCHAR(150) NOT NULL,
    description VARCHAR(2000),

    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',

    base_premium DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    premium_frequency VARCHAR(30) NOT NULL DEFAULT 'ANNUAL',

    min_entry_age INT NOT NULL DEFAULT 18,
    max_entry_age INT NOT NULL DEFAULT 65,

    min_sum_insured DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    max_sum_insured DECIMAL(15,2) NOT NULL DEFAULT 0.00,

    eligibility_criteria VARCHAR(2000),

    submitted_at TIMESTAMP(6) NULL,
    decision_at TIMESTAMP(6) NULL,
    decision_remarks VARCHAR(1000),

    activated_at TIMESTAMP(6) NULL,

    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NULL,

    CONSTRAINT pk_insurance_plans PRIMARY KEY (id),

    CONSTRAINT uk_plan_product_code
        UNIQUE (product_id, plan_code),

    CONSTRAINT fk_plan_product
        FOREIGN KEY (product_id)
        REFERENCES insurance_products(id),

    INDEX idx_plans_product (product_id),
    INDEX idx_plans_status (status),
    INDEX idx_plans_code (plan_code),
    INDEX idx_plans_name (plan_name)
);

CREATE TABLE plan_audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,

    plan_id BIGINT NOT NULL,
    action VARCHAR(60) NOT NULL,
    description VARCHAR(1000) NOT NULL,

    old_value LONGTEXT,
    new_value LONGTEXT,

    performed_by BIGINT,
    created_at TIMESTAMP(6) NOT NULL,

    PRIMARY KEY (id),

    INDEX idx_plan_audit_plan (plan_id),
    INDEX idx_plan_audit_action (action),
    INDEX idx_plan_audit_created (created_at),

    CONSTRAINT fk_plan_audit_plan
        FOREIGN KEY (plan_id)
        REFERENCES insurance_plans(id)
);