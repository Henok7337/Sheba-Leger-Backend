CREATE TABLE IF NOT EXISTS loan_documents (
    id UUID PRIMARY KEY,
    loan_id UUID NOT NULL,
    document_type VARCHAR(20) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(128) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    uploaded_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_loan_documents_loan_type UNIQUE (loan_id, document_type),
    CONSTRAINT fk_loan_documents_loan
        FOREIGN KEY (loan_id) REFERENCES loans (id) ON DELETE CASCADE,
    CONSTRAINT chk_loan_documents_type
        CHECK (document_type IN ('AGREEMENT', 'HOME_PLAN'))
);
