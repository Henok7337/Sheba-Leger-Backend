-- V9__add_meeting_foreign_keys.sql
-- Adds meeting_id foreign key support to transactions table
-- Replaces the runtime schema repair listener for Flyway-managed migrations

-- Add meeting_id column if it doesn't exist
ALTER TABLE transactions 
ADD COLUMN IF NOT EXISTS meeting_id UUID;

-- Add foreign key constraint for meeting reference
-- Using DO block for idempotency to avoid errors if constraint already exists
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint 
        WHERE conname = 'fk_transactions_meeting'
    ) THEN
        ALTER TABLE transactions
            ADD CONSTRAINT fk_transactions_meeting
            FOREIGN KEY (meeting_id) REFERENCES meetings(id)
            ON DELETE SET NULL;
    END IF;
END $$;

-- Create index for foreign key queries
CREATE INDEX IF NOT EXISTS idx_transactions_meeting_id ON transactions(meeting_id);

-- Add check constraint for SMS send records status if not already present
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'sms_send_records') THEN
        -- Drop existing check constraints that may not include DISABLED status
        ALTER TABLE sms_send_records 
        DROP CONSTRAINT IF EXISTS sms_send_records_status_check;
        
        -- Add updated constraint that includes DISABLED status
        ALTER TABLE sms_send_records 
        ADD CONSTRAINT sms_send_records_status_check 
        CHECK (status IN ('IN_PROGRESS','SENT','FAILED','DISABLED'));
    END IF;
END $$;
