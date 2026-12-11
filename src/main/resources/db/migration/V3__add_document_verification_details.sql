
ALTER TABLE insurer_documents
ADD COLUMN verification_remarks VARCHAR(1000) NULL;

ALTER TABLE insurer_documents
ADD COLUMN reviewed_at TIMESTAMP(6) NULL;
