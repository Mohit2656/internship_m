-- Historical attendance follows the active assignment. The same record may need
-- to be surfaced to a different mentor after a later reassignment.
ALTER TABLE mentor_notifications
    DROP CONSTRAINT IF EXISTS uk_mentor_notification_attendance;

ALTER TABLE mentor_notifications
    ADD CONSTRAINT uk_mentor_notification_attendance
    UNIQUE (mentor_user_id, attendance_id);
