-- The attendance policy now trusts the approved workplace geofence regardless
-- of whether coordinates came from EXIF or visible geotag OCR. Reconcile only
-- records that are still pending solely because of the former OCR-review rule.
UPDATE attendance_records ar
SET attendance_result = 'PRESENT',
    verification_status = 'VERIFIED',
    updated_at = CURRENT_TIMESTAMP
FROM attendance_evidence ae
WHERE ae.attendance_id = ar.id
  AND ar.attendance_result = 'PENDING_MENTOR_REVIEW'
  AND ae.photo_location_source = 'VISIBLE_GEOTAG_OCR'
  AND ae.location_verification_status = 'VERIFIED'
  AND ae.location_check_passed = TRUE
  AND ae.verification_reason = 'VISIBLE_GEOTAG_OCR_REVIEW_REQUIRED';

UPDATE attendance_evidence
SET verification_reason = 'VERIFIED_GEOFENCE'
WHERE photo_location_source = 'VISIBLE_GEOTAG_OCR'
  AND location_verification_status = 'VERIFIED'
  AND location_check_passed = TRUE
  AND verification_reason = 'VISIBLE_GEOTAG_OCR_REVIEW_REQUIRED';
