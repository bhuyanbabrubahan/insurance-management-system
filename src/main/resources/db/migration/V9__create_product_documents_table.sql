
CREATE TABLE product_documents (

    id BIGINT NOT NULL AUTO_INCREMENT,

    product_id BIGINT NOT NULL,

    document_type VARCHAR(50) NOT NULL,

    document_reference VARCHAR(255) NOT NULL,

    original_file_name VARCHAR(255) NOT NULL,

    content_type VARCHAR(100) NOT NULL,

    file_size BIGINT NOT NULL,

    uploaded_by BIGINT NULL,

    uploaded_at TIMESTAMP(6) NOT NULL,

    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMP(6) NOT NULL,

    updated_at TIMESTAMP(6) NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_product_document_reference
        UNIQUE (document_reference),

    CONSTRAINT fk_product_documents_product
        FOREIGN KEY (product_id)
        REFERENCES insurance_products(id),

    INDEX idx_product_documents_product
        (product_id, is_deleted),

    INDEX idx_product_documents_type
        (document_type)
);
