CREATE TABLE policy_documents (
    id BIGINT NOT NULL AUTO_INCREMENT,
    policy_id BIGINT NOT NULL,
    claim_id BIGINT NULL,

    document_type VARCHAR(50) NOT NULL,
    document_reference VARCHAR(255) NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,

    uploaded_by BIGINT NULL,
    uploaded_at TIMESTAMP(6) NOT NULL,

    verification_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    verification_remarks VARCHAR(1000) NULL,
    reviewed_at TIMESTAMP(6) NULL,

    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_policy_document_reference
        UNIQUE (document_reference),

    CONSTRAINT fk_policy_document_policy
        FOREIGN KEY (policy_id) REFERENCES policies(id),

    INDEX idx_policy_documents_policy
        (policy_id, is_deleted, uploaded_at),

    INDEX idx_policy_documents_claim
        (claim_id),

    INDEX idx_policy_documents_verification
        (verification_status)
);