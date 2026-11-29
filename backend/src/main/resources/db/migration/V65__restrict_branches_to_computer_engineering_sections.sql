ALTER TABLE student_profiles DROP CONSTRAINT IF EXISTS chk_student_profiles_branch;

UPDATE student_profiles
SET branch = 'COMPUTER_ENGINEERING_A'
WHERE branch IS NOT NULL
  AND branch NOT IN ('COMPUTER_ENGINEERING_A', 'COMPUTER_ENGINEERING_B');

DELETE FROM opportunity_eligible_branches b
WHERE b.branch NOT IN ('COMPUTER_ENGINEERING_A', 'COMPUTER_ENGINEERING_B')
  AND EXISTS (
      SELECT 1
      FROM opportunity_eligible_branches existing
      WHERE existing.opportunity_id = b.opportunity_id
        AND existing.branch = 'COMPUTER_ENGINEERING_A'
  );

UPDATE opportunity_eligible_branches
SET branch = 'COMPUTER_ENGINEERING_A'
WHERE branch NOT IN ('COMPUTER_ENGINEERING_A', 'COMPUTER_ENGINEERING_B');

ALTER TABLE student_profiles
    ADD CONSTRAINT chk_student_profiles_branch CHECK (branch IN ('COMPUTER_ENGINEERING_A', 'COMPUTER_ENGINEERING_B'));

