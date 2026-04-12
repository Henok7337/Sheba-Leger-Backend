-- Ensure required notification templates exist and stay active/up-to-date.
INSERT INTO sms_templates (template_name, type, body, description, active)
VALUES
  ('meeting_reminder',
   'MEETING_REMINDER',
   'Dear {{memberName}}, reminder: your group meeting is in 24 hours on {{meetingDate}} at {{meetingTime}}. Please bring your contribution of {{amount}} ETB. - Sheba Ledger',
   'Meeting reminder template (triggered 24 hours before scheduled meeting)',
   TRUE),
  ('repayment_reminder',
   'REPAYMENT_REMINDER',
   'Dear {{memberName}}, your loan repayment of {{amount}} ETB is due in 3 days on {{dueDate}}. Please pay on time to avoid penalties. - Sheba Ledger',
   'Loan repayment due template (triggered 3 days before due date)',
   TRUE),
  ('contribution_confirmed',
   'CONTRIBUTION_CONFIRM',
   'Hi {{memberName}}, your contribution of {{amount}} ETB was received successfully. Updated savings balance: {{balance}} ETB. - Sheba Ledger',
   'Contribution confirmation template (triggered immediately after successful transaction)',
   TRUE),
  ('fraud_alert',
   'FRAUD_ALERT',
   'SECURITY ALERT: Suspicious activity has been detected on your account ({{memberName}}). If this was not you, contact your administrator immediately. - Sheba Ledger',
   'Security alert template (triggered when suspicious activity is detected)',
   TRUE)
ON CONFLICT (template_name) DO UPDATE
SET type = EXCLUDED.type,
    body = EXCLUDED.body,
    description = EXCLUDED.description,
    active = TRUE;
