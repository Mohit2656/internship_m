-- Allow MENTOR users to also have an academic_session_id
ALTER TABLE users DROP CONSTRAINT IF EXISTS ck_session_role;
ALTER TABLE users DROP CONSTRAINT IF EXISTS ck_student_session_role;
ALTER TABLE users ADD CONSTRAINT ck_session_role CHECK (academic_session_id IS NULL OR role IN ('STUDENT', 'MENTOR'));

-- Associate existing mentors and students with the active session (1) if not already set
UPDATE users SET academic_session_id = 1 WHERE academic_session_id IS NULL AND role IN ('STUDENT', 'MENTOR');
