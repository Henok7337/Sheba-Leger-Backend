-- Add unique constraint to prevent duplicate fraud alerts for the same transaction and rule
ALTER TABLE fraud_alerts ADD CONSTRAINT uk_fraud_alert_tx_rule UNIQUE (transaction_id, rule_id);