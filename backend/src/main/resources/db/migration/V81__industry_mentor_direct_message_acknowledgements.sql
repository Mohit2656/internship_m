ALTER TABLE industry_mentor_direct_messages
    ADD COLUMN acknowledged_by_user_id BIGINT REFERENCES users(id);

ALTER TABLE industry_mentor_direct_messages
    ADD COLUMN acknowledged_at TIMESTAMP;

ALTER TABLE industry_mentor_direct_messages
    ADD COLUMN read_at TIMESTAMP;
