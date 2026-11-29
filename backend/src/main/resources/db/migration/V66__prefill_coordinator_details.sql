-- Prefill default coordinator details for all students
UPDATE student_profiles
SET
  internship_coordinator_name = 'Dr. Pallavi Wankhede',
  internship_coordinator_contact = '+91 9970425086',
  cdc_coordinator_name = 'Prof. Dhirajkumar Gupta',
  cdc_coordinator_contact = '+91 80872 19909';

ALTER TABLE student_profiles ALTER COLUMN internship_coordinator_name SET DEFAULT 'Dr. Pallavi Wankhede';
ALTER TABLE student_profiles ALTER COLUMN internship_coordinator_contact SET DEFAULT '+91 9970425086';
ALTER TABLE student_profiles ALTER COLUMN cdc_coordinator_name SET DEFAULT 'Prof. Dhirajkumar Gupta';
ALTER TABLE student_profiles ALTER COLUMN cdc_coordinator_contact SET DEFAULT '+91 80872 19909';
