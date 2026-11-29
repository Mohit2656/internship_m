-- V63: Add academic_session_id to opportunities, second_internship_requests, and student_notifications

-- 1. Opportunities session isolation
ALTER TABLE opportunities 
ADD COLUMN IF NOT EXISTS academic_session_id BIGINT REFERENCES academic_sessions(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_opportunities_academic_session ON opportunities(academic_session_id);

-- Populate existing opportunities with the first/active academic session (id = 1)
UPDATE opportunities SET academic_session_id = 1 WHERE academic_session_id IS NULL;

-- 2. Second internship requests session isolation
ALTER TABLE second_internship_requests 
ADD COLUMN IF NOT EXISTS academic_session_id BIGINT REFERENCES academic_sessions(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_second_internship_requests_session ON second_internship_requests(academic_session_id);

-- Populate existing requests from the student's assigned session or fallback to 1
UPDATE second_internship_requests r
SET academic_session_id = COALESCE(u.academic_session_id, 1)
FROM users u
WHERE u.id = r.student_user_id AND r.academic_session_id IS NULL;

-- 3. Student / Admin notifications session isolation
ALTER TABLE student_notifications 
ADD COLUMN IF NOT EXISTS academic_session_id BIGINT REFERENCES academic_sessions(id) ON DELETE CASCADE;

CREATE INDEX IF NOT EXISTS idx_student_notifications_session ON student_notifications(academic_session_id);

-- Populate existing notifications with student's session or default session 1
UPDATE student_notifications sn
SET academic_session_id = COALESCE(u.academic_session_id, 1)
FROM users u
WHERE u.id = sn.student_user_id AND sn.academic_session_id IS NULL;

-- For admin notifications (where student_user_id is the admin user), default to 1
UPDATE student_notifications SET academic_session_id = 1 WHERE academic_session_id IS NULL;

