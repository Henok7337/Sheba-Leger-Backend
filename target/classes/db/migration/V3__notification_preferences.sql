CREATE TABLE IF NOT EXISTS notification_preferences (
    id UUID PRIMARY KEY,
    member_id UUID NOT NULL UNIQUE,
    email_notifications BOOLEAN NOT NULL DEFAULT FALSE,
    sms_notifications BOOLEAN NOT NULL DEFAULT FALSE,
    fraud_alerts BOOLEAN NOT NULL DEFAULT FALSE,
    weekly_summary_reports BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notification_preferences_member
        FOREIGN KEY (member_id) REFERENCES members (id) ON DELETE CASCADE
);

