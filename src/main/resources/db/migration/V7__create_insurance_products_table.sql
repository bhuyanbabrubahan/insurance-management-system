CREATE TABLE insurance_products (

    id BIGINT NOT NULL AUTO_INCREMENT,

    insurer_id BIGINT NOT NULL,

    product_name VARCHAR(150) NOT NULL,

    product_code VARCHAR(50) NOT NULL,

    product_category VARCHAR(30) NOT NULL,

    description VARCHAR(2000),

    effective_from DATE NOT NULL,

    effective_to DATE NOT NULL,

    status VARCHAR(30) NOT NULL,

    created_at TIMESTAMP(6) NOT NULL,

    updated_at TIMESTAMP(6) NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_product_insurer_code
        UNIQUE (insurer_id, product_code),

    CONSTRAINT fk_insurance_products_insurer
        FOREIGN KEY (insurer_id)
        REFERENCES insurers(id),

    INDEX idx_product_insurer (insurer_id),

    INDEX idx_product_category (product_category),

    INDEX idx_product_status (status)

);