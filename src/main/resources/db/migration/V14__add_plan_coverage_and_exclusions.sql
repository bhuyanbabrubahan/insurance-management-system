
CREATE TABLE plan_coverages (
    id BIGINT NOT NULL AUTO_INCREMENT,
    plan_id BIGINT NOT NULL,
    coverage_code VARCHAR(50) NOT NULL,
    coverage_name VARCHAR(150) NOT NULL,
    description VARCHAR(2000),
    coverage_limit DECIMAL(15,2) NOT NULL,
    deductible_amount DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_plan_coverage_code
        UNIQUE (plan_id, coverage_code),

    CONSTRAINT fk_plan_coverages_plan
        FOREIGN KEY (plan_id)
        REFERENCES insurance_plans(id),

    CONSTRAINT chk_coverage_limit
        CHECK (coverage_limit > 0),

    CONSTRAINT chk_coverage_deductible
        CHECK (
            deductible_amount >= 0
            AND deductible_amount <= coverage_limit
        ),

    INDEX idx_plan_coverages_plan (plan_id)
);

CREATE TABLE plan_exclusions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    coverage_id BIGINT NOT NULL,
    exclusion_code VARCHAR(50) NOT NULL,
    exclusion_name VARCHAR(150) NOT NULL,
    description VARCHAR(2000),
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_coverage_exclusion_code
        UNIQUE (coverage_id, exclusion_code),

    CONSTRAINT fk_plan_exclusions_coverage
        FOREIGN KEY (coverage_id)
        REFERENCES plan_coverages(id),

    INDEX idx_plan_exclusions_coverage (coverage_id)
);
