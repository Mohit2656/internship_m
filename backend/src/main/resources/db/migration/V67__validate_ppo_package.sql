-- PPO packages are annual INR values and are meaningful only for accepted PPO offers.
UPDATE internship_details
SET ppo_package = NULL
WHERE full_time_employment_offered IS DISTINCT FROM TRUE;

ALTER TABLE internship_details
    ADD CONSTRAINT ck_internship_details_ppo_package
    CHECK (ppo_package IS NULL OR (full_time_employment_offered = TRUE AND ppo_package > 0));
