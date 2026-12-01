-- Clear seeded/estimated PPO package amounts from V64 so only student-submitted values are counted.
-- If a student has not submitted their PPO package amount, it must remain NULL.
UPDATE internship_details SET ppo_package = NULL WHERE id = 6 AND ppo_package = 1500000.00;
UPDATE internship_details SET ppo_package = NULL WHERE id = 7 AND ppo_package = 2400000.00;
UPDATE internship_details SET ppo_package = NULL WHERE id = 9 AND ppo_package = 1800000.00;
UPDATE internship_details SET ppo_package = NULL WHERE id = 11 AND ppo_package = 1200000.00;
