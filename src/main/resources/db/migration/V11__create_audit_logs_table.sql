-- Create audit_logs table for AuditLog entity
CREATE TABLE IF NOT EXISTS public.audit_logs (
    log_id BIGINT PRIMARY KEY,
    actor_id VARCHAR(200) NOT NULL,
    actor_name VARCHAR(200),
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id UUID,
    pre_value JSONB,
    post_value JSONB,
    checksum VARCHAR(64),
    ip_address VARCHAR(50),
    device_id VARCHAR(100),
    event_timestamp TIMESTAMP NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create sequence for audit_log_seq
CREATE SEQUENCE IF NOT EXISTS public.audit_log_seq START WITH 1 INCREMENT BY 1;

-- Create index for performance
CREATE INDEX IF NOT EXISTS idx_audit_logs_actor_id ON public.audit_logs(actor_id);
CREATE INDEX IF NOT EXISTS idx_audit_logs_entity_type ON public.audit_logs(entity_type);
CREATE INDEX IF NOT EXISTS idx_audit_logs_event_timestamp ON public.audit_logs(event_timestamp DESC);
