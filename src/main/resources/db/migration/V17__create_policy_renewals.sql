
CREATE TABLE policy_renewals (
    id BIGINT NOT NULL AUTO_INCREMENT,

    old_policy_id BIGINT NOT NULL,
    quote_id BIGINT NOT NULL,
    renewed_policy_id BIGINT NULL,

    renewal_number INT NOT NULL,
    renewal_status VARCHAR(30) NOT NULL DEFAULT 'REQUESTED',

    eligible_from DATE NOT NULL,
    requested_at TIMESTAMP(6) NOT NULL,
    completed_at TIMESTAMP(6) NULL,

    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_policy_renewal_number
        UNIQUE (old_policy_id, renewal_number),

    CONSTRAINT uk_policy_renewal_quote
        UNIQUE (quote_id),

    CONSTRAINT uk_policy_renewed_policy
        UNIQUE (renewed_policy_id),

    CONSTRAINT fk_renewal_old_policy
        FOREIGN KEY (old_policy_id) REFERENCES policies(id),

    CONSTRAINT fk_renewal_quote
        FOREIGN KEY (quote_id) REFERENCES premium_quotes(id),

    CONSTRAINT fk_renewal_new_policy
        FOREIGN KEY (renewed_policy_id) REFERENCES policies(id),

    INDEX idx_renewal_status (renewal_status),
    INDEX idx_renewal_old_policy (old_policy_id),
    INDEX idx_renewal_requested_at (requested_at)
);
