
CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,

    notification_reference VARCHAR(40) NOT NULL,

    insurer_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    policy_id BIGINT NULL,
    claim_id BIGINT NULL,

    channel VARCHAR(10) NOT NULL,
    event_type VARCHAR(40) NOT NULL,

    recipient VARCHAR(254) NOT NULL,
    subject VARCHAR(200) NULL,
    message_body TEXT NOT NULL,

    delivery_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    retry_count INT NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP(6) NULL,
    
    processing_started_at TIMESTAMP(6) NULL,

    last_error VARCHAR(1000) NULL,
    sent_at TIMESTAMP(6) NULL,

    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_notification_reference
        UNIQUE (notification_reference),

    CONSTRAINT fk_notification_insurer
        FOREIGN KEY (insurer_id)
        REFERENCES insurers(id),

    CONSTRAINT fk_notification_customer
        FOREIGN KEY (customer_id)
        REFERENCES customers(id),

    CONSTRAINT fk_notification_policy
        FOREIGN KEY (policy_id)
        REFERENCES policies(id),

    CONSTRAINT fk_notification_claim
        FOREIGN KEY (claim_id)
        REFERENCES claims(id),

    INDEX idx_notification_dispatch
        (delivery_status, next_attempt_at, created_at),

    INDEX idx_notification_customer
        (customer_id, created_at),

    INDEX idx_notification_insurer
        (insurer_id, created_at),

    INDEX idx_notification_event
        (event_type)
) ENGINE=InnoDB;
