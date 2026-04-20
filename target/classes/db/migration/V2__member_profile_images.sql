CREATE TABLE IF NOT EXISTS member_profile_images (
    id UUID PRIMARY KEY,
    member_id UUID NOT NULL UNIQUE,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(128) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    uploaded_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_member_profile_images_member
        FOREIGN KEY (member_id) REFERENCES members (id) ON DELETE CASCADE
);

