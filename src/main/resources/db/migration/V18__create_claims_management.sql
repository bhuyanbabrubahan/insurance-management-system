
CREATE TABLE claims (

    id BIGINT NOT NULL AUTO_INCREMENT,

    claim_number VARCHAR(40) NOT NULL,
    policy_id BIGINT NOT NULL,
    insurer_id BIGINT NOT NULL,

    claim_type VARCHAR(50) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    incident_date DATE NOT NULL,

    claimed_amount DECIMAL(15,2) NOT NULL,
    approved_amount DECIMAL(15,2) NULL,

    claim_status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',

    review_started_at TIMESTAMP(6) NULL,
    decision_at TIMESTAMP(6) NULL,
    reviewed_by BIGINT NULL,
    review_remarks VARCHAR(1000) NULL,

    settlement_reference VARCHAR(100) NULL,
    settled_at TIMESTAMP(6) NULL,
    settled_by BIGINT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_claim_number
        UNIQUE (claim_number),

    CONSTRAINT uk_claim_settlement_reference
        UNIQUE (settlement_reference),

    CONSTRAINT fk_claim_policy
        FOREIGN KEY (policy_id)
        REFERENCES policies(id),

    CONSTRAINT fk_claim_insurer
        FOREIGN KEY (insurer_id)
        REFERENCES insurers(id),

    CONSTRAINT chk_claim_amount
        CHECK (claimed_amount > 0),

    CONSTRAINT chk_claim_approved_amount
        CHECK (
            approved_amount IS NULL
            OR approved_amount > 0
        ),

    INDEX idx_claim_policy (policy_id),
    INDEX idx_claim_insurer_status (insurer_id, claim_status),
    INDEX idx_claim_incident_date (incident_date),
    INDEX idx_claim_created_at (created_at)
);
