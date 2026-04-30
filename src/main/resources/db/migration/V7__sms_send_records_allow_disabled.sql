-- Allow DISABLED status for SMS send records.
ALTER TABLE sms_send_records
    DROP CONSTRAINT IF EXISTS sms_send_records_status_check;

ALTER TABLE sms_send_records
    ADD CONSTRAINT sms_send_records_status_check
    CHECK (status IN ('IN_PROGRESS','SENT','FAILED','DISABLED'));

