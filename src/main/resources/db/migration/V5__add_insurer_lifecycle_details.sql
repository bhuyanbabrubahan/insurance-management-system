ALTER TABLE insurers
ADD COLUMN status_remarks VARCHAR(1000) NULL,
ADD COLUMN status_changed_at TIMESTAMP NULL;
