-- Repair schema drift for SMS send records and transactions.
--
-- 1) Allow DISABLED SMS send status, matching SmsSendRecord.SmsSendStatus.
-- 2) Add transactions.meeting_id and its foreign key to meetings(id).

DO $$
DECLARE
    constraint_name text;
BEGIN
    FOR constraint_name IN
        SELECT tc.constraint_name
        FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS tc
        WHERE tc.table_name = 'sms_send_records'
          AND tc.constraint_type = 'CHECK'
    LOOP
        EXECUTE format('ALTER TABLE sms_send_records DROP CONSTRAINT IF EXISTS %I', constraint_name);
    END LOOP;
END $$;

ALTER TABLE sms_send_records
    ADD CONSTRAINT sms_send_records_status_check
    CHECK (status IN ('IN_PROGRESS','SENT','FAILED','DISABLED'));

ALTER TABLE transactions
    ADD COLUMN IF NOT EXISTS meeting_id UUID;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.table_constraints tc
        JOIN information_schema.key_column_usage kcu
            ON tc.constraint_name = kcu.constraint_name
           AND tc.table_schema = kcu.table_schema
        WHERE tc.constraint_type = 'FOREIGN KEY'
          AND tc.table_name = 'transactions'
          AND kcu.column_name = 'meeting_id'
    ) THEN
        ALTER TABLE transactions
            ADD CONSTRAINT fk_transactions_meeting
            FOREIGN KEY (meeting_id) REFERENCES meetings(id);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_transactions_meeting_id ON transactions(meeting_id);

