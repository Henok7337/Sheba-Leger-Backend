-- Meeting management tables for meeting workflow, attendance, and officer assignments.

CREATE TABLE IF NOT EXISTS meetings (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id               UUID NOT NULL REFERENCES vsla_groups(id),
    secretary_member_id    UUID REFERENCES members(id),
    chairperson_member_id  UUID REFERENCES members(id),
    treasurer_member_id    UUID REFERENCES members(id),
    scheduled_at           TIMESTAMPTZ,
    started_at             TIMESTAMPTZ NOT NULL,
    closed_at              TIMESTAMPTZ,
    status                 VARCHAR(20) NOT NULL CHECK (status IN ('IN_PROGRESS','CLOSED')),
    confirmed_start        BOOLEAN NOT NULL DEFAULT TRUE,
    close_note             VARCHAR(500),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS meeting_attendance (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    meeting_id    UUID NOT NULL REFERENCES meetings(id) ON DELETE CASCADE,
    member_id     UUID NOT NULL REFERENCES members(id),
    status        VARCHAR(10) NOT NULL CHECK (status IN ('PRESENT','LATE','ABSENT')),
    marked_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_meeting_member_attendance UNIQUE (meeting_id, member_id)
);

CREATE INDEX IF NOT EXISTS idx_meetings_group_id ON meetings(group_id);
CREATE INDEX IF NOT EXISTS idx_meetings_status ON meetings(status);
CREATE INDEX IF NOT EXISTS idx_meeting_attendance_meeting_id ON meeting_attendance(meeting_id);
CREATE INDEX IF NOT EXISTS idx_meeting_attendance_member_id ON meeting_attendance(member_id);

