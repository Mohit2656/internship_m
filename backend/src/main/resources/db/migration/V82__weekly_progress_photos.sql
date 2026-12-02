ALTER TABLE weekly_progress_reports ADD COLUMN photo1_storage_key VARCHAR(255);
ALTER TABLE weekly_progress_reports ADD COLUMN photo1_original_name VARCHAR(255);
ALTER TABLE weekly_progress_reports ADD COLUMN photo1_content_type VARCHAR(100);
ALTER TABLE weekly_progress_reports ADD COLUMN photo1_size BIGINT;
ALTER TABLE weekly_progress_reports ADD COLUMN photo2_storage_key VARCHAR(255);
ALTER TABLE weekly_progress_reports ADD COLUMN photo2_original_name VARCHAR(255);
ALTER TABLE weekly_progress_reports ADD COLUMN photo2_content_type VARCHAR(100);
ALTER TABLE weekly_progress_reports ADD COLUMN photo2_size BIGINT;
