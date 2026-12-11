
CREATE TABLE insurer_documents (

    id BIGINT NOT NULL AUTO_INCREMENT,

    insurer_id BIGINT NOT NULL,

    document_type VARCHAR(50) NOT NULL,

    document_reference VARCHAR(255) NOT NULL,

    original_file_name VARCHAR(255) NOT NULL,

    content_type VARCHAR(100) NOT NULL,

    file_size BIGINT NOT NULL,

    verification_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

    uploaded_at TIMESTAMP(6) NOT NULL,

    created_at TIMESTAMP(6) NOT NULL,

    updated_at TIMESTAMP(6) NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_insurer_document_reference
        UNIQUE (document_reference),

    CONSTRAINT fk_insurer_documents_insurer
        FOREIGN KEY (insurer_id)
        REFERENCES insurers(id),

    INDEX idx_insurer_documents_insurer_id (insurer_id),

    INDEX idx_insurer_documents_status (verification_status)
);
