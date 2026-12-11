
CREATE TABLE insurers (

    id BIGINT NOT NULL AUTO_INCREMENT,

    insurer_code VARCHAR(30) NOT NULL,

    company_name VARCHAR(150) NOT NULL,

    registration_number VARCHAR(100) NOT NULL,

    contact_email VARCHAR(150) NOT NULL,

    contact_phone VARCHAR(20) NOT NULL,

    address VARCHAR(500) NOT NULL,

    status VARCHAR(30) NOT NULL,

    created_at TIMESTAMP(6) NOT NULL,

    updated_at TIMESTAMP(6),

    PRIMARY KEY (id),

    CONSTRAINT uk_insurer_code
        UNIQUE (insurer_code),

    CONSTRAINT uk_insurer_registration_number
        UNIQUE (registration_number),

    INDEX idx_insurer_status (status),

    INDEX idx_insurer_company_name (company_name)

);
