package edu.institution.ims.weeklyprogress;

import edu.institution.ims.internship.*;
import edu.institution.ims.notification.*;
import edu.institution.ims.internship.storage.*;
import edu.institution.ims.monthlyprogress.*;
import edu.institution.ims.security.UserPrincipal;
import edu.institution.ims.user.UserRepository;
import edu.institution.ims.user.Role;
import edu.institution.ims.user.WorkflowUserLocks;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.*;

/**
 * Weekly progress is independent of monthly photo reports and GPS attendance.
 */
@Service
public class WeeklyProgressService {
    private final JdbcTemplate jdbc;
    private final InternshipDetailsRepository internships;
    private final NotificationService students;
    private final MentorNotificationService mentors;
    private final Clock clock;
    private final UserRepository users;
    private final FileStorageService storage;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private edu.institution.ims.academicsession.AcademicSessionService sessions;
    private final ProgressReportPdfValidator reportPdfs;
    private final WeeklyProgressPdfService generatedPdfs;

    public WeeklyProgressService(JdbcTemplate jdbc, InternshipDetailsRepository internships,
            NotificationService students, MentorNotificationService mentors, Clock clock, UserRepository users,
            FileStorageService storage, ProgressReportPdfValidator reportPdfs, WeeklyProgressPdfService generatedPdfs) {
        this.jdbc = jdbc;
        this.internships = internships;
        this.students = students;
        this.mentors = mentors;
        this.clock = clock;
        this.users = users;
        this.storage = storage;
        this.reportPdfs = reportPdfs;
        this.generatedPdfs = generatedPdfs;
    }

    public record Event(int revision, String eventType, Long actorId, String actorEmail,
            Instant performedAt, String workDescription, String reason) {
    }

    public record Week(Long id, Long internshipId, int internshipNumber, Long studentUserId, String studentName,
            String uid,
            String companyName, int weekNumber, LocalDate periodStart, LocalDate periodEnd, boolean active,
            String submissionStatus, String status, String workDescription, int revision, Instant submittedAt,
            Long reviewerId, String reviewerEmail, Instant reviewedAt, String rejectionReason,
            String reportPdfOriginalName, Long reportPdfSize,
            String photo1OriginalName, Long photo1Size, String photo2OriginalName, Long photo2Size,
            long attendanceSubmitted, long attendancePresent, long attendanceGpsVerified, List<Event> history) {
    }

    private record ValidatedPhoto(byte[] bytes, String originalName, String contentType, String extension, long size) {
    }

    public record Overview(Long internshipId, String companyName, LocalDate internshipStart,
            LocalDate internshipEnd, int totalWeeks, String calculationRule, List<Week> weeks) {
    }

    public record Warning(Long internshipId, Long studentUserId, String studentName, String message) {
    }

    public record Monitoring(List<Week> weeks, List<Warning> warnings) {
    }

    private record Bounds(Long id, int number, LocalDate start, LocalDate end, boolean active, boolean submitted) {
    }

    /**
     * The parent lock serializes date edits, generation, submissions and reviews.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void synchronize(InternshipDetails internship) {
        lockInternship(internship.getId());
        LocalDate effectiveEnd = internship.isEarlyTerminated() && internship.getTerminatedAt() != null
                ? internship.getTerminatedAt().atZone(ZoneId.of("Asia/Kolkata")).toLocalDate()
                : internship.getEndDate();
        int count = InternshipDuration.generatedWeeks(internship.getStartDate(), effectiveEnd);
        // Normalize only this derived legacy value; retain dates and student
        // timestamps.
        jdbc.update("update internship_details set total_weeks=? where id=? and total_weeks<>?", count,
                internship.getId(), count);
        List<Bounds> existing = jdbc.query("select p.*, r.period_id as submitted_id from weekly_internship_periods p "
                + "left join weekly_progress_reports r on r.period_id=p.id where p.internship_id=? order by p.id",
                (rs, n) -> new Bounds(rs.getLong("id"), rs.getInt("week_number"),
                        rs.getDate("period_start").toLocalDate(),
                        rs.getDate("period_end").toLocalDate(), rs.getBoolean("active"),
                        rs.getObject("submitted_id") != null),
                internship.getId());
        int unchangedActive = 0;
        for (Bounds period : existing) {
            LocalDate start = internship.getStartDate().plusWeeks(period.number() - 1L);
            LocalDate end = start.plusDays(6).isAfter(effectiveEnd) ? effectiveEnd : start.plusDays(6);
            boolean unchanged = period.number() <= count && period.start().equals(start) && period.end().equals(end);
            if (unchanged && period.active())
                unchangedActive++;
            if (!unchanged && period.submitted() && !internship.isEarlyTerminated())
                throw error(HttpStatus.CONFLICT, "SUBMITTED_WEEK_DATE_CONFLICT",
                        "These dates would change submitted week " + period.number()
                                + ". Keep submitted reporting periods unchanged; later empty weeks can be adjusted.");
        }
        if (unchangedActive == count && existing.stream().filter(Bounds::active).count() == count)
            return;
        // Never remove historical rows, even when they have no report.
        jdbc.update("update weekly_internship_periods set active=false where internship_id=?", internship.getId());
        for (int number = 1; number <= count; number++) {
            LocalDate start = internship.getStartDate().plusWeeks(number - 1L);
            LocalDate end = start.plusDays(6).isAfter(effectiveEnd) ? effectiveEnd : start.plusDays(6);
            final int weekNumber = number;
            Optional<Bounds> retained = existing.stream()
                    .filter(p -> p.number() == weekNumber && p.start().equals(start) && p.end().equals(end))
                    .findFirst();
            if (retained.isPresent())
                jdbc.update("update weekly_internship_periods set active=true where id=?", retained.get().id());
            else
                jdbc.update(
                        "insert into weekly_internship_periods(internship_id,week_number,period_start,period_end,active,created_at) values (?,?,?,?,true,?)",
                        internship.getId(), number, start, end, Timestamp.from(clock.instant()));
        }
    }

    @Transactional
    public Overview ownOverview(UserPrincipal principal) {
        return ownOverview(principal, null);
    }

    @Transactional
    public Overview ownOverview(UserPrincipal principal, Long internshipId) {
        role(principal, "STUDENT");
        InternshipDetails internship = (internshipId == null ? internships.findForUpdateByStudentId(principal.id())
                : internships.findForUpdateByIdAndStudentId(internshipId, principal.id()))
                .orElseThrow(() -> error(HttpStatus.CONFLICT, "WEEKLY_PROGRESS_NOT_ELIGIBLE",
                        "Complete internship registration to generate weekly records"));
        eligible(internship);
        synchronize(internship);
        LocalDate effectiveEnd = internship.isEarlyTerminated() && internship.getTerminatedAt() != null
                ? internship.getTerminatedAt().atZone(ZoneId.of("Asia/Kolkata")).toLocalDate()
                : internship.getEndDate();
        return new Overview(internship.getId(), internship.getCompanyName(), internship.getStartDate(), effectiveEnd,
                InternshipDuration.weeks(internship.getStartDate(), effectiveEnd),
                "Both dates included; weeks = ceiling(internship days / 7). The final week ends on the internship end date.",
                weeks("i.id=?", internship.getId()));
    }

    @Transactional
    public List<Week> monitored(UserPrincipal principal, boolean admin) {
        return monitoring(principal, admin).weeks();
    }

    @Transactional
    public Monitoring monitoring(UserPrincipal principal, boolean admin) {
        return monitoring(principal, admin, null);
    }

    @Transactional
    public Monitoring monitoring(UserPrincipal principal, boolean admin, Long sessionId) {
        role(principal, admin ? "ADMIN" : "MENTOR");
        List<Warning> warnings = new ArrayList<>();
        Long targetSession = admin ? (sessionId != null ? sessionId : (sessions != null ? sessions.activeId() : null)) : sessionId;
        String sessionFilter = targetSession != null ? " and su.academic_session_id=" + targetSession : "";
        List<Long> ids = admin ? jdbc.queryForList(
                "select i.id from internship_details i join internship_onboarding o on o.id=i.onboarding_id "
                        + "where i.deleted_at is null and o.workflow_status='INTERNSHIP_DETAILS_COMPLETE' and exists(select 1 from users su where su.id=o.student_user_id and su.active=true"
                        + sessionFilter + ") order by i.id",
                Long.class)
                : jdbc.queryForList(
                        "select i.id from internship_details i join internship_onboarding o on o.id=i.onboarding_id "
                                + "join mentor_student_assignments a on a.student_user_id=o.student_user_id and a.active=true "
                                + "where i.deleted_at is null and a.mentor_user_id=? and o.workflow_status='INTERNSHIP_DETAILS_COMPLETE' and exists(select 1 from users su where su.id=o.student_user_id and su.active=true"
                                + sessionFilter + ") order by i.id",
                        Long.class, principal.id());
        // Backfill only registrations that do not yet have active weekly_internship_periods.
        List<Long> missingIds = ids.isEmpty() ? List.of()
                : new org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate(jdbc).queryForList(
                        "select i.id from internship_details i where i.id in (:ids) "
                                + "and not exists (select 1 from weekly_internship_periods p where p.internship_id=i.id and p.active=true)",
                        Map.of("ids", ids), Long.class);
        for (Long id : missingIds) {
            lockInternship(id);
            internships.findById(id).ifPresent(internship -> {
                LocalDate effectiveEnd = internship.isEarlyTerminated() && internship.getTerminatedAt() != null
                        ? internship.getTerminatedAt().atZone(ZoneId.of("Asia/Kolkata")).toLocalDate()
                        : internship.getEndDate();
                try {
                    InternshipDuration.generatedWeeks(internship.getStartDate(), effectiveEnd);
                    synchronize(internship);
                } catch (RuntimeException unsupported) {
                    Long studentId = internship.getOnboarding().getStudent().getId();
                    String name = jdbc.queryForObject(
                            "select coalesce(p.student_name,a.student_name,u.email) from users u left join student_profiles p on p.user_id=u.id left join student_accounts a on a.user_id=u.id where u.id=?",
                            String.class, studentId);
                    warnings.add(new Warning(id, studentId, name, "Weekly records need an internship date review: "
                            + unsupported.getMessage() + ". Existing internship records are preserved."));
                }
            });
        }
        List<Week> weekList = new ArrayList<>(admin
                ? weeks("i.deleted_at is null and exists(select 1 from users su where su.id=o.student_user_id and su.active=true"
                        + sessionFilter + ")")
                : weeks("i.deleted_at is null and exists(select 1 from users su where su.id=o.student_user_id and su.active=true"
                        + sessionFilter
                        + ") and exists(select 1 from mentor_student_assignments a where a.student_user_id=o.student_user_id and a.mentor_user_id=? and a.active=true)",
                        principal.id()));
        Set<Long> returnedInternshipIds = weekList.stream().map(Week::internshipId).filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());
        for (Long id : ids) {
            if (!returnedInternshipIds.contains(id)) {
                internships.findById(id).filter(internship -> !internship.isDeleted()).ifPresent(internship -> {
                    var student = internship.getOnboarding().getStudent();
                    var profile = student.getStudentProfile();
                    var account = student.getStudentAccount();
                    String studentName = profile != null && profile.getStudentName() != null ? profile.getStudentName()
                            : (account != null ? account.getStudentName() : student.getEmail());
                    String uid = profile != null && profile.getUid() != null ? profile.getUid()
                            : (account != null ? account.getUid() : null);
                    LocalDate effectiveEnd = internship.isEarlyTerminated() && internship.getTerminatedAt() != null
                            ? internship.getTerminatedAt().atZone(ZoneId.of("Asia/Kolkata")).toLocalDate()
                            : internship.getEndDate();
                    weekList.add(new Week(0L, internship.getId(), (int) internship.getOnboarding().getInternshipNumber(),
                            student.getId(), studentName, uid, internship.getCompanyName(), 0,
                            internship.getStartDate(), effectiveEnd, true, "UNSUBMITTED",
                            null, null, 0, null, null, null, null, null, null, null,
                            null, null, null, null, 0, 0, 0, List.of()));
                });
            }
        }
        return new Monitoring(weekList, warnings);
    }

    @Transactional
    public Week submit(UserPrincipal principal, Long id, Integer revision, String description) {
        return submitInternal(principal, id, revision, description, null, null, null, false);
    }

    @Transactional
    public Week submit(UserPrincipal principal, Long id, Integer revision, String description,
            MultipartFile reportPdf) {
        return submitInternal(principal, id, revision, description, reportPdf, null, null, false);
    }

    @Transactional
    public Week submit(UserPrincipal principal, Long id, Integer revision, String description,
            MultipartFile reportPdf, MultipartFile photo1, MultipartFile photo2) {
        return submitInternal(principal, id, revision, description, reportPdf, photo1, photo2, true);
    }

    private Week submitInternal(UserPrincipal principal, Long id, Integer revision, String description,
            MultipartFile reportPdf, MultipartFile photo1, MultipartFile photo2, boolean requirePhotos) {
        role(principal, "STUDENT");
        // Assignment changes lock mentor -> student. Attendance locks student before
        // inserting its internship FK. Follow both orders before taking the parent.
        Long observedMentor = assignedMentor(principal.id());
        if (observedMentor != null)
            users.findByIdForWorkflowRead(observedMentor).orElseThrow(WeeklyProgressService::notFound);
        if (!WorkflowUserLocks.student(jdbc, principal.id(), true))
            throw notFound();
        if (!Objects.equals(observedMentor, assignedMentor(principal.id())))
            throw error(HttpStatus.CONFLICT, "MENTOR_ASSIGNMENT_CHANGED",
                    "Your faculty mentor assignment changed; refresh and submit again");
        Long internshipId = jdbc.queryForList(
                "select p.internship_id from weekly_internship_periods p join internship_details i on i.id=p.internship_id "
                        + "join internship_onboarding o on o.id=i.onboarding_id where p.id=? and o.student_user_id=?",
                Long.class, id, principal.id())
                .stream().findFirst().orElseThrow(WeeklyProgressService::notFound);
        lockInternship(internshipId);
        InternshipDetails internship = internships.findById(internshipId).orElseThrow(WeeklyProgressService::notFound);
        eligible(internship);
        Week week = week(id);
        if (!week.active())
            throw error(HttpStatus.CONFLICT, "WEEK_ARCHIVED",
                    "This period was replaced after the internship dates changed");
        if (LocalDate.now(clock).isBefore(week.periodStart()))
            throw error(HttpStatus.CONFLICT, "WEEK_UPCOMING", "This internship week has not started yet");
        String work = description == null ? "" : description.strip();
        if (work.isBlank() || work.length() > 3000)
            throw error(HttpStatus.BAD_REQUEST, "WORK_DESCRIPTION_INVALID",
                    "Describe the work performed using 1 to 3000 characters");
        int next = 1;
        Instant at = clock.instant();
        ProgressReportPdfValidator.ValidatedPdf pdf = reportPdf == null || reportPdf.isEmpty() ? null
                : reportPdfs.validate(reportPdf);
        ValidatedPhoto vPhoto1 = photo1 == null || photo1.isEmpty() ? null : validatePhoto(photo1, "Photo 1");
        ValidatedPhoto vPhoto2 = photo2 == null || photo2.isEmpty() ? null : validatePhoto(photo2, "Photo 2");

        Map<String, Object> existingFiles = jdbc.queryForList(
                "select report_pdf_storage_key, photo1_storage_key, photo2_storage_key from weekly_progress_reports where period_id=?",
                id).stream().findFirst().orElse(Map.of());
        String previousPdfKey = (String) existingFiles.get("report_pdf_storage_key");
        String previousPhoto1Key = (String) existingFiles.get("photo1_storage_key");
        String previousPhoto2Key = (String) existingFiles.get("photo2_storage_key");

        if (requirePhotos) {
            boolean hasPhoto1 = vPhoto1 != null || (week.revision() > 0 && previousPhoto1Key != null);
            boolean hasPhoto2 = vPhoto2 != null || (week.revision() > 0 && previousPhoto2Key != null);
            if (!hasPhoto1 || !hasPhoto2) {
                throw error(HttpStatus.BAD_REQUEST, "WEEKLY_PHOTOS_REQUIRED",
                        "Two photos are required with each weekly progress report");
            }
        }

        String newPdfKey = pdf == null ? null : storeFile(pdf.bytes(), "pdf", "REPORT_PDF_READ_FAILED", "The uploaded PDF could not be read", previousPdfKey);
        String newPhoto1Key = vPhoto1 == null ? null : storeFile(vPhoto1.bytes(), vPhoto1.extension(), "WEEKLY_PHOTO_READ_FAILED", "Photo 1 could not be saved", previousPhoto1Key);
        String newPhoto2Key = vPhoto2 == null ? null : storeFile(vPhoto2.bytes(), vPhoto2.extension(), "WEEKLY_PHOTO_READ_FAILED", "Photo 2 could not be saved", previousPhoto2Key);

        if (week.revision() > 0) {
            if (!"REJECTED".equals(week.status()))
                throw error(HttpStatus.CONFLICT, "WEEK_ALREADY_SUBMITTED",
                        "Only a rejected weekly report may be corrected and resubmitted");
            requireRevision(week, revision);
            next = week.revision() + 1;
            jdbc.update(
                    "update weekly_progress_reports set work_description=?,revision=?,review_status='PENDING_MENTOR_REVIEW',submitted_at=?,reviewer_id=null,reviewed_at=null,rejection_reason=null,"
                            + "report_pdf_storage_key=coalesce(?,report_pdf_storage_key),report_pdf_original_name=coalesce(?,report_pdf_original_name),report_pdf_size=coalesce(?,report_pdf_size),"
                            + "photo1_storage_key=coalesce(?,photo1_storage_key),photo1_original_name=coalesce(?,photo1_original_name),photo1_content_type=coalesce(?,photo1_content_type),photo1_size=coalesce(?,photo1_size),"
                            + "photo2_storage_key=coalesce(?,photo2_storage_key),photo2_original_name=coalesce(?,photo2_original_name),photo2_content_type=coalesce(?,photo2_content_type),photo2_size=coalesce(?,photo2_size) where period_id=?",
                    work, next, Timestamp.from(at),
                    newPdfKey, pdf == null ? null : pdf.originalName(), pdf == null ? null : pdf.size(),
                    newPhoto1Key, vPhoto1 == null ? null : vPhoto1.originalName(), vPhoto1 == null ? null : vPhoto1.contentType(), vPhoto1 == null ? null : vPhoto1.size(),
                    newPhoto2Key, vPhoto2 == null ? null : vPhoto2.originalName(), vPhoto2 == null ? null : vPhoto2.contentType(), vPhoto2 == null ? null : vPhoto2.size(),
                    id);
        } else {
            jdbc.update(
                    "insert into weekly_progress_reports(period_id,work_description,revision,review_status,submitted_at,"
                            + "report_pdf_storage_key,report_pdf_original_name,report_pdf_size,"
                            + "photo1_storage_key,photo1_original_name,photo1_content_type,photo1_size,"
                            + "photo2_storage_key,photo2_original_name,photo2_content_type,photo2_size) "
                            + "values (?,?,1,'PENDING_MENTOR_REVIEW',?,?,?,?,?,?,?,?,?,?,?,?)",
                    id, work, Timestamp.from(at),
                    newPdfKey, pdf == null ? null : pdf.originalName(), pdf == null ? null : pdf.size(),
                    newPhoto1Key, vPhoto1 == null ? null : vPhoto1.originalName(), vPhoto1 == null ? null : vPhoto1.contentType(), vPhoto1 == null ? null : vPhoto1.size(),
                    newPhoto2Key, vPhoto2 == null ? null : vPhoto2.originalName(), vPhoto2 == null ? null : vPhoto2.contentType(), vPhoto2 == null ? null : vPhoto2.size());
        }
        event(id, next, "SUBMITTED", principal.id(), at, work, null);
        mentors.workflowSubmitted(principal.id(), "weekly-submitted:" + id + ":" + next, "WEEKLY_REPORT_SUBMITTED",
                "Weekly progress requires review",
                Objects.toString(week.studentName(), "Student") + " submitted week " + week.weekNumber()
                        + " at " + week.companyName() + ".",
                "/mentor/progress?tab=weekly&internshipId=" + internshipId + "#week-" + id, at);
        return week(id);
    }

    @Transactional(readOnly = true)
    public ProgressFileDownload ownAttachment(UserPrincipal principal, Long id) {
        requireStudentAccess(principal, id);
        return attachment(id);
    }

    @Transactional(readOnly = true)
    public ProgressFileDownload mentorAttachment(UserPrincipal principal, Long id) {
        requireMentorAccess(principal, id);
        return attachment(id);
    }

    @Transactional(readOnly = true)
    public ProgressFileDownload ownPhoto(UserPrincipal principal, Long id, int slot) {
        requireStudentAccess(principal, id);
        return photo(id, slot);
    }

    @Transactional(readOnly = true)
    public ProgressFileDownload mentorPhoto(UserPrincipal principal, Long id, int slot) {
        requireMentorAccess(principal, id);
        return photo(id, slot);
    }

    @Transactional(readOnly = true)
    public ProgressFileDownload adminPhoto(Long id, int slot) {
        return photo(id, slot);
    }

    private Week requireStudentAccess(UserPrincipal principal, Long id) {
        role(principal, "STUDENT");
        Week week = week(id);
        if (!Objects.equals(week.studentUserId(), principal.id()))
            throw notFound();
        return week;
    }

    private Week requireMentorAccess(UserPrincipal principal, Long id) {
        role(principal, "MENTOR");
        Week week = week(id);
        boolean isAssigned = jdbc.queryForObject(
                "select count(*) from mentor_student_assignments where student_user_id=? and mentor_user_id=? and active=true",
                Integer.class, week.studentUserId(), principal.id()) > 0;
        boolean isReviewer = Objects.equals(week.reviewerId(), principal.id());
        if (!isAssigned && !isReviewer)
            throw notFound();
        return week;
    }

    @Transactional(readOnly = true)
    public ProgressFileDownload ownPdf(UserPrincipal principal, Long id) {
        role(principal, "STUDENT");
        Week week = week(id);
        if (!Objects.equals(week.studentUserId(), principal.id()))
            throw notFound();
        return pdf(week);
    }

    @Transactional(readOnly = true)
    public ProgressFileDownload mentorPdf(UserPrincipal principal, Long id) {
        role(principal, "MENTOR");
        Week week = week(id);
        boolean isAssigned = jdbc.queryForObject(
                "select count(*) from mentor_student_assignments where student_user_id=? and mentor_user_id=? and active=true",
                Integer.class, week.studentUserId(), principal.id()) > 0;
        boolean isReviewer = Objects.equals(week.reviewerId(), principal.id());
        if (!isAssigned && !isReviewer)
            throw notFound();
        return pdf(week);
    }

    @Transactional(readOnly = true)
    public ProgressFileDownload adminPdf(Long id) {
        Week week = week(id);
        return pdf(week);
    }

    @Transactional(readOnly = true)
    public ProgressFileDownload adminAttachment(Long id) {
        return attachment(id);
    }

    private ProgressFileDownload pdf(Week week) {
        if (week.submittedAt() == null || week.workDescription() == null)
            throw notFound();
        boolean hasTwoInternships = jdbc.queryForObject(
                "select count(*) from second_internship_requests where student_user_id=? and status='APPROVED'",
                Integer.class, week.studentUserId()) > 0;
        String facultyMentor = jdbc.query(
                "select coalesce(mp.name, mu.email) from mentor_student_assignments a join users mu on mu.id=a.mentor_user_id left join mentor_profiles mp on mp.user_id=mu.id where a.student_user_id=? and a.active=true",
                (rs, rowNum) -> rs.getString(1), week.studentUserId()).stream().findFirst()
                .orElse(week.reviewerEmail());
        if (facultyMentor == null || facultyMentor.isBlank())
            facultyMentor = "Not assigned";
        Map<String, Object> photoKeys = jdbc.queryForList(
                "select photo1_storage_key, photo2_storage_key from weekly_progress_reports where period_id=?",
                week.id()).stream().findFirst().orElse(Map.of());
        byte[] photo1Bytes = loadStoredBytes((String) photoKeys.get("photo1_storage_key"));
        byte[] photo2Bytes = loadStoredBytes((String) photoKeys.get("photo2_storage_key"));
        String safeUid = Objects.toString(week.uid(), "Student").replaceAll("[^A-Za-z0-9_-]", "_");
        return ProgressFileDownload.bytes(
                generatedPdfs.generate(week, hasTwoInternships, facultyMentor, photo1Bytes, photo2Bytes),
                "Weekly_Progress_" + safeUid + "_Internship_" + week.internshipNumber() + "_Week_" + week.weekNumber()
                        + ".pdf",
                "application/pdf");
    }

    private byte[] loadStoredBytes(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return null;
        }
        try {
            StoredFile stored = storage.load(storageKey);
            try (InputStream in = stored.resource().getInputStream()) {
                return in.readAllBytes();
            }
        } catch (Exception ex) {
            return null;
        }
    }

    private ProgressFileDownload attachment(Long id) {
        Map<String, Object> row = jdbc.queryForList(
                "select report_pdf_storage_key,report_pdf_original_name from weekly_progress_reports where period_id=? and report_pdf_storage_key is not null",
                id)
                .stream().findFirst().orElseThrow(WeeklyProgressService::notFound);
        StoredFile stored = storage.load((String) row.get("report_pdf_storage_key"));
        return ProgressFileDownload.resource(stored.resource(), (String) row.get("report_pdf_original_name"),
                "application/pdf", stored.size());
    }

    private ProgressFileDownload photo(Long id, int slot) {
        if (slot != 1 && slot != 2) {
            throw error(HttpStatus.BAD_REQUEST, "INVALID_PHOTO_SLOT", "Photo slot must be 1 or 2");
        }
        String prefix = slot == 1 ? "photo1" : "photo2";
        Map<String, Object> row = jdbc.queryForList(
                "select " + prefix + "_storage_key as storage_key, "
                        + prefix + "_original_name as original_name, "
                        + prefix + "_content_type as content_type "
                        + "from weekly_progress_reports where period_id=? and " + prefix + "_storage_key is not null",
                id).stream().findFirst().orElseThrow(WeeklyProgressService::notFound);
        StoredFile stored = storage.load((String) row.get("storage_key"));
        String contentType = Objects.toString(row.get("content_type"), "image/jpeg");
        String originalName = Objects.toString(row.get("original_name"), prefix + ".jpg");
        return ProgressFileDownload.resource(stored.resource(), originalName, contentType, stored.size());
    }

    private ValidatedPhoto validatePhoto(MultipartFile file, String label) {
        if (file.getSize() > 10 * 1024 * 1024L) {
            throw error(HttpStatus.BAD_REQUEST, "WEEKLY_PHOTO_TOO_LARGE",
                    label + " must be 10 MiB or smaller");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw error(HttpStatus.BAD_REQUEST, "WEEKLY_PHOTO_READ_FAILED", label + " could not be read");
        }
        if (bytes.length == 0) {
            throw error(HttpStatus.BAD_REQUEST, "WEEKLY_PHOTO_EMPTY", label + " is empty");
        }
        String contentType;
        String ext;
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            contentType = "image/jpeg";
            ext = "jpg";
        } else if (bytes.length >= 8 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N'
                && bytes[3] == 'G') {
            contentType = "image/png";
            ext = "png";
        } else if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F'
                && bytes[3] == 'F' && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B'
                && bytes[11] == 'P') {
            contentType = "image/webp";
            ext = "webp";
        } else {
            throw error(HttpStatus.BAD_REQUEST, "INVALID_WEEKLY_PHOTO",
                    label + " must be a valid JPEG, PNG, or WebP image");
        }
        String original = Objects.requireNonNullElse(file.getOriginalFilename(), label.toLowerCase().replace(" ", "") + "." + ext);
        return new ValidatedPhoto(bytes, original, contentType, ext, bytes.length);
    }

    private String storeFile(byte[] bytes, String extension, String errorCode, String errorMsg, String previous) {
        String key;
        try (InputStream input = new ByteArrayInputStream(bytes)) {
            key = storage.store(input, extension);
        } catch (IOException exception) {
            throw error(HttpStatus.BAD_REQUEST, errorCode, errorMsg);
        }
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive())
            org.springframework.transaction.support.TransactionSynchronizationManager
                    .registerSynchronization(new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override
                        public void afterCompletion(int status) {
                            if (status != STATUS_COMMITTED)
                                storage.delete(key);
                            else if (previous != null && !previous.equals(key))
                                storage.delete(previous);
                        }
                    });
        return key;
    }

    @Transactional
    public Week review(UserPrincipal principal, Long id, int revision, boolean approved, String reason) {
        role(principal, "MENTOR");
        Long studentId = jdbc.queryForList(
                "select o.student_user_id from weekly_internship_periods p join internship_details i on i.id=p.internship_id "
                        + "join internship_onboarding o on o.id=i.onboarding_id where p.id=?",
                Long.class, id)
                .stream().findFirst().orElseThrow(WeeklyProgressService::notFound);
        users.findByIdForWorkflowRead(principal.id()).filter(user -> user.isActive() && user.getRole() == Role.MENTOR)
                .orElseThrow(WeeklyProgressService::notFound);
        if (!WorkflowUserLocks.student(jdbc, studentId, true))
            throw notFound();
        // Mentor SHARE -> student -> assignment -> parent, including notification FKs.
        if (jdbc.queryForList(
                "select id from mentor_student_assignments where student_user_id=? and mentor_user_id=? and active=true for update",
                Long.class, studentId, principal.id()).isEmpty())
            throw notFound();
        Long internshipId = jdbc.queryForObject("select internship_id from weekly_internship_periods where id=?",
                Long.class, id);
        lockInternship(internshipId);
        Week week = week(id);
        requireRevision(week, revision);
        if (!"PENDING_MENTOR_REVIEW".equals(week.status()))
            throw error(HttpStatus.CONFLICT, "WEEK_ALREADY_REVIEWED", "This weekly report is not awaiting review");
        String clean = approved ? null : reason == null ? "" : reason.strip();
        if (!approved && (clean.isBlank() || clean.length() > 1000))
            throw error(HttpStatus.BAD_REQUEST, "REJECTION_REASON_REQUIRED",
                    "Provide a rejection reason of 1 to 1000 characters");
        Instant at = clock.instant();
        String status = approved ? "APPROVED" : "REJECTED";
        jdbc.update(
                "update weekly_progress_reports set review_status=?,reviewer_id=?,reviewed_at=?,rejection_reason=? where period_id=?",
                status, principal.id(), Timestamp.from(at), clean, id);
        event(id, revision, status, principal.id(), at, week.workDescription(), clean);
        students.create(studentId, "weekly-reviewed:" + id + ":" + revision, "WEEKLY_REPORT_" + status,
                "Week " + week.weekNumber() + " progress " + (approved ? "approved" : "rejected"),
                approved ? "Your faculty mentor approved your weekly progress report."
                        : "Your faculty mentor rejected your weekly progress report. Review the feedback and resubmit.",
                clean, principal.email(),
                "/student/progress-reports?tab=weekly&internshipId=" + internshipId + "#week-" + id, at);
        return week(id);
    }

    private void event(Long id, int revision, String type, Long actorId, Instant at, String work, String reason) {
        jdbc.update(
                "insert into weekly_progress_events(period_id,revision,event_type,actor_id,performed_at,work_description,reason) values (?,?,?,?,?,?,?)",
                id, revision, type, actorId, Timestamp.from(at), work, reason);
    }

    private Long assignedMentor(Long studentId) {
        return jdbc.queryForList(
                "select mentor_user_id from mentor_student_assignments where student_user_id=? and active=true",
                Long.class, studentId).stream().findFirst().orElse(null);
    }

    private Week week(Long id) {
        return weeks("p.id=?", id).stream().findFirst().orElseThrow(WeeklyProgressService::notFound);
    }

    private List<Week> weeks(String scope, Object... args) {
        Map<Long, List<Event>> histories = new HashMap<>();
        jdbc.query(
                "select e.*,actor.email from weekly_progress_events e join weekly_internship_periods p on p.id=e.period_id "
                        + "join internship_details i on i.id=p.internship_id join internship_onboarding o on o.id=i.onboarding_id "
                        + "left join weekly_progress_reports r on r.period_id=p.id "
                        + "join users actor on actor.id=e.actor_id where " + scope + " order by e.period_id,e.id",
                (org.springframework.jdbc.core.RowCallbackHandler) rs -> histories
                        .computeIfAbsent(rs.getLong("period_id"), ignored -> new ArrayList<>())
                        .add(new Event(rs.getInt("revision"), rs.getString("event_type"), rs.getLong("actor_id"),
                                rs.getString("email"),
                                instant(rs, "performed_at"), rs.getString("work_description"), rs.getString("reason"))),
                args);
        return jdbc.query(
                "select p.*,o.student_user_id,o.internship_number,coalesce(sp.student_name,sa.student_name,u.email) as student_name,coalesce(sp.uid,sa.uid) as uid,i.company_name,"
                        + "r.review_status,r.work_description,r.revision,r.submitted_at,r.reviewer_id,r.reviewed_at,r.rejection_reason,r.report_pdf_original_name,r.report_pdf_size,"
                        + "r.photo1_original_name,r.photo1_size,r.photo2_original_name,r.photo2_size,reviewer.email as reviewer_email,"
                        + "(select count(*) from attendance_records a where a.internship_id=i.id and a.attendance_date between p.period_start and p.period_end and a.deleted_at is null and a.submission_type<>'AUTO_ABSENT') as attendance_submitted,"
                        + "(select count(*) from attendance_records a where a.internship_id=i.id and a.attendance_date between p.period_start and p.period_end and a.deleted_at is null and a.attendance_result='PRESENT') as attendance_present,"
                        + "(select count(*) from attendance_records a join attendance_evidence e on e.attendance_id=a.id where a.internship_id=i.id and a.attendance_date between p.period_start and p.period_end and a.deleted_at is null and e.location_verification_status='VERIFIED') as attendance_verified "
                        + "from weekly_internship_periods p join internship_details i on i.id=p.internship_id join internship_onboarding o on o.id=i.onboarding_id "
                        + "join users u on u.id=o.student_user_id left join student_profiles sp on sp.user_id=u.id left join student_accounts sa on sa.user_id=u.id "
                        + "left join weekly_progress_reports r on r.period_id=p.id left join users reviewer on reviewer.id=r.reviewer_id where "
                        + scope
                        + " order by student_name,p.internship_id,p.active desc,p.week_number,p.id",
                (rs, n) -> mapWeek(rs, histories.getOrDefault(rs.getLong("id"), List.of())), args);
    }

    private Week mapWeek(ResultSet rs, List<Event> events) throws SQLException {
        Long id = rs.getLong("id");
        LocalDate start = rs.getDate("period_start").toLocalDate();
        String status = rs.getString("review_status");
        boolean active = rs.getBoolean("active");
        return new Week(id, rs.getLong("internship_id"), rs.getInt("internship_number"), rs.getLong("student_user_id"),
                rs.getString("student_name"), rs.getString("uid"),
                rs.getString("company_name"), rs.getInt("week_number"), start, rs.getDate("period_end").toLocalDate(),
                active,
                status == null ? "NOT_SUBMITTED" : "SUBMITTED",
                status == null
                        ? (!active ? "ARCHIVED" : LocalDate.now(clock).isBefore(start) ? "UPCOMING" : "AVAILABLE")
                        : status,
                rs.getString("work_description"), rs.getInt("revision"), instant(rs, "submitted_at"),
                rs.getObject("reviewer_id") == null ? null : rs.getLong("reviewer_id"),
                rs.getString("reviewer_email"), instant(rs, "reviewed_at"), rs.getString("rejection_reason"),
                rs.getString("report_pdf_original_name"),
                rs.getObject("report_pdf_size") == null ? null : rs.getLong("report_pdf_size"),
                rs.getString("photo1_original_name"),
                rs.getObject("photo1_size") == null ? null : rs.getLong("photo1_size"),
                rs.getString("photo2_original_name"),
                rs.getObject("photo2_size") == null ? null : rs.getLong("photo2_size"),
                rs.getLong("attendance_submitted"),
                rs.getLong("attendance_present"), rs.getLong("attendance_verified"), events);
    }

    private static Instant instant(ResultSet rs, String name) throws SQLException {
        Timestamp value = rs.getTimestamp(name);
        return value == null ? null : value.toInstant();
    }

    private void lockInternship(Long id) {
        if (jdbc.queryForList("select id from internship_details where id=? for update", Long.class, id).isEmpty())
            throw notFound();
    }

    private static void eligible(InternshipDetails internship) {
        if (internship.getOnboarding().getWorkflowStatus() != WorkflowStatus.INTERNSHIP_DETAILS_COMPLETE)
            throw error(HttpStatus.CONFLICT, "WEEKLY_PROGRESS_NOT_ELIGIBLE",
                    "Complete internship registration before submitting weekly progress");
    }

    private static void requireRevision(Week week, Integer revision) {
        if (revision == null || revision != week.revision())
            throw error(HttpStatus.CONFLICT, "WEEK_REVISION_CHANGED",
                    "This report changed; refresh it before continuing");
    }

    private static void role(UserPrincipal principal, String expected) {
        if (principal == null || !principal.active() || !expected.equals(principal.role()))
            throw error(HttpStatus.FORBIDDEN, "FORBIDDEN", expected + " access required");
    }

    private static InternshipDetailsException notFound() {
        return error(HttpStatus.NOT_FOUND, "WEEK_NOT_FOUND", "Weekly record was not found");
    }

    private static InternshipDetailsException error(HttpStatus status, String code, String message) {
        return new InternshipDetailsException(status, code, message);
    }
}
