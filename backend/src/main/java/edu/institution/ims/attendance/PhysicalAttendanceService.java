package edu.institution.ims.attendance;

import edu.institution.ims.internship.*;
import edu.institution.ims.security.UserPrincipal;
import edu.institution.ims.user.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.time.*;

@Service
public class PhysicalAttendanceService {
    private final AttendanceRepository attendance;
    private final AttendanceEvidenceRepository evidence;
    private final InternshipDetailsRepository internships;
    private final UserRepository users;
    private final CameraImageValidator imageValidator;
    private final AttendancePolicyService policies;
    private final AiVerificationService aiVerification;
    private final Clock clock;
    private final AttendanceSubmissionService submissions;
    private final AttendanceLocationVerificationService locationVerification;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private edu.institution.ims.googledrive.AttendanceDriveArchiveService driveArchive;

    public PhysicalAttendanceService(AttendanceRepository attendance, AttendanceEvidenceRepository evidence,
            InternshipDetailsRepository internships, UserRepository users, CameraImageValidator imageValidator,
            AttendancePolicyService policies,
            AiVerificationService aiVerification, Clock clock, AttendanceSubmissionService submissions,
            AttendanceLocationVerificationService locationVerification) {
        this.attendance = attendance;
        this.evidence = evidence;
        this.internships = internships;
        this.users = users;
        this.imageValidator = imageValidator;
        this.policies = policies;
        this.aiVerification = aiVerification;
        this.clock = clock;
        this.submissions = submissions;
        this.locationVerification = locationVerification;
    }

    @Transactional
    public AttendanceResponse submitToday(UserPrincipal principal, MultipartFile photo,
            AiVerificationEvidenceRequest aiEvidence,
            BigDecimal latitude, BigDecimal longitude, BigDecimal accuracyMeters) {
        return submitToday(principal, photo, aiEvidence, latitude, longitude, accuracyMeters, null);
    }

    @Transactional
    public AttendanceResponse submitToday(UserPrincipal principal, MultipartFile photo,
            AiVerificationEvidenceRequest aiEvidence, BigDecimal latitude, BigDecimal longitude,
            BigDecimal accuracyMeters, Instant locationCapturedAt) {
        return submitToday(principal,null,photo,aiEvidence,latitude,longitude,accuracyMeters,locationCapturedAt);
    }
    @Transactional
    public AttendanceResponse submitToday(UserPrincipal principal,Long internshipId, MultipartFile photo,
            AiVerificationEvidenceRequest aiEvidence, BigDecimal latitude, BigDecimal longitude,
            BigDecimal accuracyMeters, Instant locationCapturedAt) {
        ValidatedCameraImage image = imageValidator.validate(photo);
        User student = users.findByIdForAttendanceUpdate(principal.id()).filter(user -> user.getRole() == Role.STUDENT)
                .orElseThrow(() -> error(HttpStatus.FORBIDDEN, "STUDENT_REQUIRED", "Only a student may submit attendance"));
        InternshipDetails internship = internshipId==null?eligibleInternship(student.getId()):internships.findByIdAndOnboardingStudentId(internshipId,student.getId())
                .orElseThrow(() -> error(HttpStatus.CONFLICT,"ATTENDANCE_NOT_ELIGIBLE","Selected internship is unavailable"));
        LocalDate today = edu.institution.ims.internship.InternshipLifecycle.today(clock);
        policies.requireAttendanceActive(internship, today);
        policies.requireSubmissionOpen(student.getId(), internship.getId(), today);
        ResolvedAttendancePolicy policy = policies.resolve(internship, today);
        if (internship.getInternshipMode() != InternshipMode.HYBRID && policy.verificationMethod() != AttendanceVerificationMethod.PHYSICAL) {
            throw policy.verificationMethod() == AttendanceVerificationMethod.REMOTE
                    ? error(HttpStatus.CONFLICT, "REMOTE_ATTENDANCE_REQUIRED", "Today's attendance requires remote evidence")
                    : error(HttpStatus.CONFLICT, "HYBRID_SCHEDULE_NOT_CONFIGURED",
                            "Today's hybrid work mode has not been configured");
        }
        // Resolve the selected internship's current mentor approval before consuming
        // liveness evidence or creating any attendance/evidence rows.
        locationVerification.requireApprovedWorkplace(internship);
        SubmissionLocation submitted = SubmissionLocation.require(latitude, longitude, accuracyMeters);
        locationVerification.validateCaptureTime(locationCapturedAt);
        AiVerificationDecision aiDecision = aiVerification.evaluate(principal, internship, today, aiEvidence);

        Instant serverTime = clock.instant();
        PhysicalEvidenceInput input = new PhysicalEvidenceInput(submitted.latitude(), submitted.longitude(), submitted.accuracyMeters(), image);
        VerificationDecision decision = new VerificationDecision(
                aiDecision.accepted() ? VerificationStatus.VERIFIED : VerificationStatus.UNVERIFIED,
                aiDecision.reason(), null, null, null);
        AttendanceRecord record = submissions.record(student, internship, today,
                decision.status(), AttendanceSubmissionType.PHYSICAL_CAPTURE);
        AttendanceEvidence savedEvidence = new AttendanceEvidence(record, input, null, decision, aiDecision, serverTime);
        locationVerification.save(savedEvidence,
                internship, submitted, locationCapturedAt, true, accuracyMeters);
        record.finalizeSubmission(AttendanceReviewResponse.submissionVerificationPassed(record));
        attendance.saveAndFlush(record);
        if (driveArchive != null && photo != null) {
            try {
                driveArchive.enqueueCameraSubmission(record, savedEvidence, photo.getBytes(),
                        "PHYSICAL_CAPTURE", edu.institution.ims.googledrive.EvidenceKind.CAMERA_PHOTO);
            } catch (java.io.IOException ignored) {}
        }
        submissions.notifyMentor(record);
        return AttendanceService.response(record);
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

    private static void requireWithinInternship(InternshipDetails internship, LocalDate date) {
        if (date.isBefore(internship.getStartDate()) || date.isAfter(internship.getEndDate())) {
            throw error(HttpStatus.CONFLICT, "ATTENDANCE_OUTSIDE_INTERNSHIP_PERIOD",
                    "Attendance is available only during the registered internship period");
        }
    }

    private static AttendanceException error(HttpStatus status, String code, String message) {
        return new AttendanceException(status, code, message);
    }
}
