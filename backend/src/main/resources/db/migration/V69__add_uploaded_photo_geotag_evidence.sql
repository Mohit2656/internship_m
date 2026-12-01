ALTER TABLE attendance_evidence ADD COLUMN photo_location_source VARCHAR(30);
ALTER TABLE attendance_evidence ADD COLUMN ocr_extracted_text VARCHAR(4000);
ALTER TABLE attendance_evidence ADD COLUMN ocr_confidence NUMERIC(5, 2);

ALTER TABLE attendance_evidence
    ADD CONSTRAINT chk_attendance_evidence_photo_location_source
        CHECK (photo_location_source IS NULL OR photo_location_source IN ('EXIF', 'VISIBLE_GEOTAG_OCR'));
ALTER TABLE attendance_evidence
    ADD CONSTRAINT chk_attendance_evidence_ocr_confidence
        CHECK (ocr_confidence IS NULL OR (ocr_confidence >= 0 AND ocr_confidence <= 100));
