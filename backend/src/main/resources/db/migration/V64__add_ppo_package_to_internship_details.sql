-- Add ppo_package (offered package in INR) to internship_details
ALTER TABLE internship_details ADD COLUMN IF NOT EXISTS ppo_package DECIMAL(14,2);
CREATE INDEX IF NOT EXISTS idx_internship_details_ppo_package ON internship_details (ppo_package);

-- Seed existing PPO offers with realistic packages
UPDATE internship_details SET ppo_package = 2400000.00 WHERE id = 7 AND full_time_employment_offered = true;
UPDATE internship_details SET ppo_package = 1500000.00 WHERE id = 6 AND full_time_employment_offered = true;
UPDATE internship_details SET ppo_package = 1800000.00 WHERE id = 9 AND full_time_employment_offered = true;
UPDATE internship_details SET ppo_package = 1200000.00 WHERE id = 11 AND full_time_employment_offered = true;
UPDATE internship_details SET ppo_package = 1000000.00 WHERE full_time_employment_offered = true AND ppo_package IS NULL;
