
-- -----------------------------------------------------
-- 1. PLAN PRICING CONFIGURATION
-- -----------------------------------------------------

CREATE TABLE plan_pricing_configurations (

    id BIGINT NOT NULL AUTO_INCREMENT,

    plan_id BIGINT NOT NULL,

    base_sum_insured DECIMAL(15,2) NOT NULL,

    tax_rate DECIMAL(5,2) NOT NULL DEFAULT 0.00,

    applicable_charges DECIMAL(15,2) NOT NULL DEFAULT 0.00,

    created_at TIMESTAMP(6) NOT NULL,

    updated_at TIMESTAMP(6) NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_plan_pricing_plan
        UNIQUE (plan_id),

    CONSTRAINT fk_plan_pricing_plan
        FOREIGN KEY (plan_id)
        REFERENCES insurance_plans(id),

    CONSTRAINT chk_pricing_base_sum
        CHECK (base_sum_insured > 0),

    CONSTRAINT chk_pricing_tax
        CHECK (tax_rate >= 0 AND tax_rate <= 100),

    CONSTRAINT chk_pricing_charges
        CHECK (applicable_charges >= 0)
);


-- -----------------------------------------------------
-- 2. PREMIUM QUOTES
-- -----------------------------------------------------

CREATE TABLE premium_quotes (

    id BIGINT NOT NULL AUTO_INCREMENT,

    quote_number VARCHAR(40) NOT NULL,

    insurer_id BIGINT NOT NULL,

    customer_id BIGINT NOT NULL,

    plan_id BIGINT NOT NULL,

    sum_insured DECIMAL(15,2) NOT NULL,

    base_premium DECIMAL(15,2) NOT NULL,

    tax_rate DECIMAL(5,2) NOT NULL,

    tax_amount DECIMAL(15,2) NOT NULL,

    applicable_charges DECIMAL(15,2) NOT NULL,

    total_premium DECIMAL(15,2) NOT NULL,

    premium_frequency VARCHAR(30) NOT NULL,

    quote_status VARCHAR(20) NOT NULL DEFAULT 'QUOTED',

    valid_until TIMESTAMP(6) NOT NULL,

    created_at TIMESTAMP(6) NOT NULL,

    updated_at TIMESTAMP(6) NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_premium_quote_number
        UNIQUE (quote_number),

    CONSTRAINT fk_quote_insurer
        FOREIGN KEY (insurer_id) REFERENCES insurers(id),

    CONSTRAINT fk_quote_customer
        FOREIGN KEY (customer_id) REFERENCES customers(id),

    CONSTRAINT fk_quote_plan
        FOREIGN KEY (plan_id) REFERENCES insurance_plans(id),

    INDEX idx_quote_customer (customer_id),

    INDEX idx_quote_insurer (insurer_id),

    INDEX idx_quote_status (quote_status),

    INDEX idx_quote_expiry (valid_until)
);


-- -----------------------------------------------------
-- 3. POLICIES
-- -----------------------------------------------------

CREATE TABLE policies (

    id BIGINT NOT NULL AUTO_INCREMENT,

    policy_number VARCHAR(40) NOT NULL,

    quote_id BIGINT NOT NULL,

    insurer_id BIGINT NOT NULL,

    customer_id BIGINT NOT NULL,

    plan_id BIGINT NOT NULL,

    sum_insured DECIMAL(15,2) NOT NULL,

    base_premium DECIMAL(15,2) NOT NULL,

    tax_rate DECIMAL(5,2) NOT NULL,

    tax_amount DECIMAL(15,2) NOT NULL,

    applicable_charges DECIMAL(15,2) NOT NULL,

    total_premium DECIMAL(15,2) NOT NULL,

    premium_frequency VARCHAR(30) NOT NULL,

    policy_start_date DATE NOT NULL,

    policy_end_date DATE NOT NULL,

    policy_status VARCHAR(30) NOT NULL,

    issued_at TIMESTAMP(6) NULL,

    created_at TIMESTAMP(6) NOT NULL,

    updated_at TIMESTAMP(6) NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_policy_number
        UNIQUE (policy_number),

    CONSTRAINT uk_policy_quote
        UNIQUE (quote_id),

    CONSTRAINT fk_policy_quote
        FOREIGN KEY (quote_id) REFERENCES premium_quotes(id),

    CONSTRAINT fk_policy_insurer
        FOREIGN KEY (insurer_id) REFERENCES insurers(id),

    CONSTRAINT fk_policy_customer
        FOREIGN KEY (customer_id) REFERENCES customers(id),

    CONSTRAINT fk_policy_plan
        FOREIGN KEY (plan_id) REFERENCES insurance_plans(id),

    CONSTRAINT chk_policy_dates
        CHECK (policy_end_date >= policy_start_date),

    INDEX idx_policy_insurer (insurer_id),

    INDEX idx_policy_customer (customer_id),

    INDEX idx_policy_plan (plan_id),

    INDEX idx_policy_status (policy_status)
);


-- -----------------------------------------------------
-- 4. PAYMENTS
-- -----------------------------------------------------

CREATE TABLE payments (

    id BIGINT NOT NULL AUTO_INCREMENT,

    payment_reference VARCHAR(40) NOT NULL,

    receipt_number VARCHAR(40) NULL,

    policy_id BIGINT NOT NULL,

    insurer_id BIGINT NOT NULL,

    amount DECIMAL(15,2) NOT NULL,

    payment_method VARCHAR(30) NOT NULL,

    payment_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    provider_reference VARCHAR(100) NULL,

    failure_reason VARCHAR(1000) NULL,

    initiated_at TIMESTAMP(6) NOT NULL,

    paid_at TIMESTAMP(6) NULL,

    created_at TIMESTAMP(6) NOT NULL,

    updated_at TIMESTAMP(6) NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_payment_reference
        UNIQUE (payment_reference),

    CONSTRAINT uk_payment_receipt
        UNIQUE (receipt_number),

    CONSTRAINT fk_payment_policy
        FOREIGN KEY (policy_id) REFERENCES policies(id),

    CONSTRAINT fk_payment_insurer
        FOREIGN KEY (insurer_id) REFERENCES insurers(id),

    CONSTRAINT chk_payment_amount
        CHECK (amount > 0),

    INDEX idx_payment_policy (policy_id),

    INDEX idx_payment_insurer (insurer_id),

    INDEX idx_payment_status (payment_status),

    INDEX idx_payment_initiated (initiated_at)
);
