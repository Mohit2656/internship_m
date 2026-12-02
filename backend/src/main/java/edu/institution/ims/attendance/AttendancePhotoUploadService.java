package edu.institution.ims.attendance;

import edu.institution.ims.internship.*;
import edu.institution.ims.security.UserPrincipal;
import edu.institution.ims.user.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.*;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Service
public class AttendancePhotoUploadService {
    private static final Semaphore OCR_SEMAPHORE = new Semaphore(4);
    private final AttendanceRepository attendance;
    private final AttendanceEvidenceRepository evidence;
    private final InternshipDetailsRepository internships;
    private final UserRepository users;
    private final PhotoMetadataExtractor photoExtractor;
    private final GeotagOcrExtractor geotagOcrExtractor;
    private final AttendancePolicyService policies;
    private final Clock clock;
    private final AttendanceSubmissionService submissions;
    private final AttendanceLocationVerificationService locationVerification;
    @Autowired(required = false)
    private PlatformTransactionManager transactionManager;

    public AttendancePhotoUploadService(AttendanceRepository attendance,
                                       AttendanceEvidenceRepository evidence,
                                       InternshipDetailsRepository internships,
                                       UserRepository users,
                                       PhotoMetadataExtractor photoExtractor,
                                       GeotagOcrExtractor geotagOcrExtractor,
                                       AttendancePolicyService policies,
                                       Clock clock,
                                       AttendanceSubmissionService submissions,
                                       AttendanceLocationVerificationService locationVerification) {
        this.attendance = attendance;
        this.evidence = evidence;
        this.internships = internships;
        this.users = users;
        this.photoExtractor = photoExtractor;
        this.geotagOcrExtractor = geotagOcrExtractor;
        this.policies = policies;
        this.clock = clock;
        this.submissions = submissions;
        this.locationVerification = locationVerification;
    }

    public AttendanceResponse submitUploadedPhoto(UserPrincipal principal, Long internshipId, MultipartFile photo) {
        LocalDate today = InternshipLifecycle.today(clock);

        // Phase 1: Read-only eligibility check (no PESSIMISTIC_WRITE lock or long DB tx during image/OCR work)
        runInTx(true, () -> {
            User student = users.findById(principal.id())
                    .or(() -> users.findByIdForAttendanceUpdate(principal.id()))
                    .filter(user -> user.getRole() == Role.STUDENT)
                    .orElseThrow(() -> error(HttpStatus.FORBIDDEN, "STUDENT_REQUIRED", "Only a student may submit attendance"));
            InternshipDetails internship = resolveEligibleInternship(student.getId(), internshipId);
            policies.requireAttendanceActive(internship, today);
            policies.requireSubmissionOpen(student.getId(), internship.getId(), today);
            ResolvedAttendancePolicy resolvedPolicy = policies.resolve(internship, today);
            if (internship.getInternshipMode() != InternshipMode.HYBRID && resolvedPolicy != null
                    && (resolvedPolicy.verificationMethod() == AttendanceVerificationMethod.REMOTE
                            || resolvedPolicy.verificationMethod() == AttendanceVerificationMethod.UNAVAILABLE)) {
                throw error(HttpStatus.CONFLICT, "ATTENDANCE_EVIDENCE_REQUIRED",
                        "Uploaded photo attendance is only permitted on office/geofence-verified workdays");
            }
            return null;
        });

        // Phase 2: EXIF extraction and bounded OCR outside any DB transaction
        PhotoMetadata exif = photoExtractor.extractAvailable(photo);
        PhotoMetadata metadata;
        if (exif.hasGpsCoordinates() && exif.hasCaptureDate() && exif.hasCaptureTime()) {
            metadata = exif;
        } else {
            try {
                GeotagOcrResult visible = extractVisibleGeotagBounded(photo);
                if (exif.hasGpsCoordinates()) {
                    BigDecimal disagreement = PhysicalVerificationPolicy.haversineMeters(
                            exif.latitude(), exif.longitude(), visible.latitude(), visible.longitude());
                    if (disagreement.compareTo(new BigDecimal("250")) > 0) {
                        throw error(HttpStatus.BAD_REQUEST, "PHOTO_LOCATION_CONTRADICTION",
                                "The visible geotag does not match the photo's GPS metadata.");
                    }
                }
                metadata = new PhotoMetadata(visible.captureDate(), visible.captureTime(),
                        visible.latitude(), visible.longitude(), PhotoLocationSource.VISIBLE_GEOTAG_OCR,
                        visible.extractedText(), visible.confidence());
            } catch (AttendanceException unreadableVisibleGeotag) {
                // Some sharing apps retain GPS but strip capture time. Preserve that GPS as
                // reviewable evidence instead of rejecting the upload solely because OCR failed.
                if (!exif.hasGpsCoordinates() || "PHOTO_LOCATION_CONTRADICTION".equals(unreadableVisibleGeotag.getCode()))
                    throw unreadableVisibleGeotag;
                metadata = exif;
            }
        }

        // Reject a conflicting visible/EXIF date. OCR date/time may be absent; in that
        // case the coordinate is retained as reviewable evidence, never auto-approved.
        if (metadata.captureDate() != null && !today.equals(metadata.captureDate())) {
            throw error(HttpStatus.BAD_REQUEST, "PHOTO_DATE_MISMATCH",
                    "Photo was captured on " + metadata.captureDate() + ", which does not match today's attendance date (" + today + "). Attendance requires a photo taken today.");
        }

        Instant captureInstant = metadata.captureDate() == null || metadata.captureTime() == null ? null
                : metadata.captureDate().atTime(metadata.captureTime())
                    .atZone(PhotoMetadataExtractor.INSTITUTIONAL_ZONE).toInstant();
        SubmissionLocation submissionLocation = SubmissionLocation.require(metadata.latitude(), metadata.longitude(), null);
        String contentType = photo.getContentType() != null ? photo.getContentType().toLowerCase() : "image/jpeg";
        long photoSize = photo.getSize();

        final PhotoMetadata resolvedMetadata = metadata;
        // Phase 3: Short transactional write phase with PESSIMISTIC_WRITE lock
        return runInTx(false, () -> {
            User student = users.findByIdForAttendanceUpdate(principal.id())
                    .filter(user -> user.getRole() == Role.STUDENT)
                    .orElseThrow(() -> error(HttpStatus.FORBIDDEN, "STUDENT_REQUIRED", "Only a student may submit attendance"));
            InternshipDetails internship = resolveEligibleInternship(student.getId(), internshipId);
            policies.requireAttendanceActive(internship, today);
            policies.requireSubmissionOpen(student.getId(), internship.getId(), today);

            InternshipLocation workplace = locationVerification.requireApprovedWorkplace(internship);
            BigDecimal distance = PhysicalVerificationPolicy.haversineMeters(resolvedMetadata.latitude(), resolvedMetadata.longitude(),
                    workplace.getLatitude(), workplace.getLongitude());

            boolean insideRadius = distance.compareTo(workplace.getGeofenceRadiusMeters()) <= 0;
            VerificationStatus verificationStatus = insideRadius ? VerificationStatus.VERIFIED : VerificationStatus.UNVERIFIED;
            VerificationReason verificationReason = insideRadius
                    ? VerificationReason.VERIFIED_GEOFENCE
                    : VerificationReason.OUTSIDE_GEOFENCE;

            AttendanceRecord record = submissions.record(student, internship, today,
                    verificationStatus, AttendanceSubmissionType.PHYSICAL_CAPTURE);

            ValidatedCameraImage validatedImage = new ValidatedCameraImage(
                    contentType,
                    photoSize,
                    resolvedMetadata.source() == PhotoLocationSource.EXIF ? captureInstant : null,
                    resolvedMetadata.source() == PhotoLocationSource.EXIF ? resolvedMetadata.latitude() : null,
                    resolvedMetadata.source() == PhotoLocationSource.EXIF ? resolvedMetadata.longitude() : null
            );

            PhysicalEvidenceInput evidenceInput = new PhysicalEvidenceInput(
                    resolvedMetadata.latitude(), resolvedMetadata.longitude(), null, validatedImage
            );

            VerificationDecision decision = new VerificationDecision(
                    verificationStatus,
                    verificationReason,
                    distance,
                    insideRadius,
                    true
            );

            Instant serverTime = clock.instant();
            AiVerificationDecision aiDecision = new AiVerificationDecision(
                    null, null, true, true, true, true, insideRadius,
                    resolvedMetadata.source() == PhotoLocationSource.EXIF ? "photo-upload-exif" : "photo-upload-visible-geotag-ocr",
                    serverTime, verificationReason
            );
            AttendanceEvidence capturedEvidence = new AttendanceEvidence(record, evidenceInput, workplace, decision, aiDecision, serverTime);
            capturedEvidence.recordPhotoMetadata(resolvedMetadata);

            locationVerification.saveUploadedPhoto(capturedEvidence, internship, submissionLocation, captureInstant,
                    insideRadius ? LocationVerificationStatus.VERIFIED : LocationVerificationStatus.OUTSIDE_RADIUS,
                    distance, insideRadius);

            record.finalizeSubmission(insideRadius);
            attendance.saveAndFlush(record);

            submissions.notifyMentor(record);

            // Photo bytes are NOT stored permanently; image stream is closed and discarded.
            return AttendanceService.response(record);
        });
    }

    private GeotagOcrResult extractVisibleGeotagBounded(MultipartFile photo) {
        boolean acquired = false;
        try {
            acquired = OCR_SEMAPHORE.tryAcquire(30, TimeUnit.SECONDS);
            if (!acquired) {
                throw error(HttpStatus.SERVICE_UNAVAILABLE, "OCR_BUSY",
                        "Photo verification is busy. Please try again in a few seconds.");
            }
            return geotagOcrExtractor.extract(photo);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "OCR_INTERRUPTED",
                    "Photo verification was interrupted. Please try again.");
        } finally {
            if (acquired) {
                OCR_SEMAPHORE.release();
            }
        }
    }

    private InternshipDetails resolveEligibleInternship(Long studentId, Long internshipId) {
        InternshipDetails internship = internshipId == null
                ? eligibleInternship(studentId)
                : internships.findByIdAndOnboardingStudentId(internshipId, studentId)
                        .orElseThrow(() -> error(HttpStatus.CONFLICT, "ATTENDANCE_NOT_ELIGIBLE", "Selected internship is unavailable"));
        if (internship.isEarlyTerminated()) {
            throw error(HttpStatus.CONFLICT, "INTERNSHIP_TERMINATED", "This internship has ended early and cannot accept attendance.");
        }
        if (internship.isDeleted()) {
            throw error(HttpStatus.CONFLICT, "INTERNSHIP_DELETED", "This internship is no longer active.");
        }
        return internship;
    }

    private <T> T runInTx(boolean readOnly, Supplier<T> action) {
        if (transactionManager == null) {
            return action.get();
        }
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setReadOnly(readOnly);
        return tx.execute(status -> action.get());
    }

    private InternshipDetails eligibleInternship(Long studentId) {
        InternshipDetails internship = internships.findByOnboardingStudentId(studentId)
                .orElseThrow(() -> error(HttpStatus.CONFLICT, "ATTENDANCE_NOT_ELIGIBLE",
                        "Complete internship registration before submitting attendance"));
        if (internship.getOnboarding().getWorkflowStatus() != WorkflowStatus.INTERNSHIP_DETAILS_COMPLETE) {
            throw error(HttpStatus.CONFLICT, "ATTENDANCE_NOT_ELIGIBLE",
                    "Complete internship registration before submitting attendance");
        }
        return internship;
    }

    private static AttendanceException error(HttpStatus status, String code, String message) {
        return new AttendanceException(status, code, message);
    }
}
