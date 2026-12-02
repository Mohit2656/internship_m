CREATE INDEX IF NOT EXISTS idx_att_loc_audit_student
    ON attendance_location_verification_audit (student_user_id);

CREATE INDEX IF NOT EXISTS idx_opportunity_interests_student
    ON opportunity_interests (student_user_id);

CREATE INDEX IF NOT EXISTS idx_student_skill_suggestions_profile
    ON student_skill_suggestions (professional_profile_id);
