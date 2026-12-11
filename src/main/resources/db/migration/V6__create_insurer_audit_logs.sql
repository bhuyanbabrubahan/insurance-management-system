
CREATE TABLE insurer_audit_logs (

    id BIGINT NOT NULL AUTO_INCREMENT,

    insurer_id BIGINT NOT NULL,

    action VARCHAR(50) NOT NULL,

    description VARCHAR(1000),

    old_value LONGTEXT,

    new_value LONGTEXT,

    performed_by BIGINT NULL,

    created_at TIMESTAMP(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    PRIMARY KEY (id),

    CONSTRAINT fk_insurer_audit_insurer
        FOREIGN KEY (insurer_id)
        REFERENCES insurers(id),

    INDEX idx_audit_insurer_created
        (insurer_id, created_at),

    INDEX idx_audit_action
        (action)

);
