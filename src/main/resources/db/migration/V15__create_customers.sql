CREATE TABLE customers (

    id BIGINT NOT NULL AUTO_INCREMENT,

    customer_code VARCHAR(40) NOT NULL,

    insurer_id BIGINT NOT NULL,

    full_name VARCHAR(150) NOT NULL,

    email VARCHAR(150) NOT NULL,

    phone VARCHAR(20) NOT NULL,

    alternate_phone VARCHAR(20),

    date_of_birth DATE,

    gender VARCHAR(20),

    address VARCHAR(500),

    city VARCHAR(100),

    state VARCHAR(100),

    postal_code VARCHAR(20),

    country VARCHAR(100),

    kyc_status VARCHAR(30) NOT NULL
        DEFAULT 'NOT_SUBMITTED',

    kyc_remarks VARCHAR(1000),

    customer_status VARCHAR(20) NOT NULL
        DEFAULT 'ACTIVE',

    created_at TIMESTAMP(6) NOT NULL,

    updated_at TIMESTAMP(6),

    PRIMARY KEY (id),

    CONSTRAINT uk_customer_code
        UNIQUE (customer_code),

    CONSTRAINT uk_customer_insurer_email
        UNIQUE (insurer_id, email),

    CONSTRAINT fk_customer_insurer
        FOREIGN KEY (insurer_id)
        REFERENCES insurers(id),

    INDEX idx_customer_insurer (insurer_id),

    INDEX idx_customer_name (full_name),

    INDEX idx_customer_phone (phone),

    INDEX idx_customer_kyc (kyc_status),

    INDEX idx_customer_status (customer_status)

);
