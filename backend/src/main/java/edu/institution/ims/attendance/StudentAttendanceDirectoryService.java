package edu.institution.ims.attendance;

import edu.institution.ims.internship.*;
import edu.institution.ims.mentor.*;
import edu.institution.ims.security.UserPrincipal;
import edu.institution.ims.user.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class StudentAttendanceDirectoryService {
    private final UserRepository users;
    private final MentorStudentAssignmentRepository assignments;
    private final MentorProfileRepository mentorProfiles;
    private final InternshipDetailsRepository internships;
    private final AttendanceRepository attendance;
    private final AttendancePolicyService policies;
    private final AttendanceCalendarProperties calendar;
    private final Clock clock;
    private final AttendanceDailyExceptionRepository exceptions;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private edu.institution.ims.academicsession.AcademicSessionService sessions;

    @org.springframework.beans.factory.annotation.Autowired
    public StudentAttendanceDirectoryService(UserRepository users, MentorStudentAssignmentRepository assignments,
            MentorProfileRepository mentorProfiles,
            InternshipDetailsRepository internships, AttendanceRepository attendance, AttendancePolicyService policies,
            AttendanceCalendarProperties calendar, Clock clock,
            AttendanceDailyExceptionRepository exceptions) {
        this.users = users;
        this.assignments = assignments;
        this.mentorProfiles = mentorProfiles;
        this.internships = internships;
        this.attendance = attendance;
        this.policies = policies;
        this.calendar = calendar;
        this.clock = clock;
        this.exceptions = exceptions;
    }

    public StudentAttendanceDirectoryService(UserRepository users, MentorStudentAssignmentRepository assignments,
            MentorProfileRepository mentorProfiles,
            InternshipDetailsRepository internships, AttendanceRepository attendance, AttendancePolicyService policies,
            AttendanceCalendarProperties calendar, Clock clock) {
        this(users, assignments, mentorProfiles, internships, attendance, policies, calendar, clock, null);
    }

    public record Totals(long submittedDays, long presentDays, long absentDays, long leaveDays, long halfDays,
            long holidays, long workingDays, long pendingDays, long totalDays, BigDecimal percentage,
            long approvedHolidayDays, long approvedExtraWorkingDays) {
        public Totals(long submittedDays, long presentDays, long absentDays, long leaveDays, long halfDays,
                long holidays, long workingDays, long pendingDays, long totalDays, BigDecimal percentage) {
            this(submittedDays, presentDays, absentDays, leaveDays, halfDays, holidays, workingDays, pendingDays,
                    totalDays, percentage, 0, 0);
        }

        public Totals(long presentDays, long absentDays, long totalDays, BigDecimal percentage) {
            this(presentDays, presentDays, absentDays, 0, 0, 0, totalDays, 0, totalDays, percentage, 0, 0);
        }
    }

    public record ReviewTotals(long submitted, long gpsVerified, long pending, long approved, long rejected,
            long manualReview) {
    }

    public record StudentRow(Long studentUserId, Long internshipId, Integer internshipNumber, String uid,
            String studentName, String branch,
            String facultyMentor, String company, String workflowStatus, Totals attendance,
            ReviewTotals reviewSummary) {
    }

    public record InternshipSummary(Long id, int internshipNumber, String companyName, String internshipMode) {
    }

    public record ExceptionSummary(Long id, String exceptionDate, String exceptionType, String reason, String status) {
    }

    public record History(Long studentUserId, String attendanceZone, Totals totals, List<AttendanceResponse> records,
            List<InternshipSummary> internships, Long selectedInternshipId, String workingDays,
            List<ExceptionSummary> exceptions) {
        public History(Long studentUserId, String attendanceZone, Totals totals, List<AttendanceResponse> records,
                List<InternshipSummary> internships, Long selectedInternshipId) {
            this(studentUserId, attendanceZone, totals, records, internships, selectedInternshipId, null, List.of());
        }
    }

    public List<StudentRow> students(UserPrincipal principal) {
        return students(principal, null);
    }

    public List<StudentRow> students(UserPrincipal principal, Long sessionId) {
        requireRole(principal);
        Long targetSession = principal.role().equals("ADMIN") 
                ? (sessionId != null ? sessionId : (sessions != null ? sessions.activeId() : null)) 
                : null;
        List<MentorStudentAssignment> current = principal.role().equals("ADMIN") ? assignments.findAllByActiveTrue()
                : assignments.findAllByMentorIdAndActiveTrueOrderByStudentEmailAsc(principal.id());
        // Start from accounts/active assignments, never from a one-to-many attendance
        // join.
        Map<Long, User> unique = new LinkedHashMap<>();
        if (principal.role().equals("ADMIN")) users.findAllByRoleOrderByEmailAsc(Role.STUDENT)
                .stream().filter(User::isActive)
                .filter(student -> targetSession == null || java.util.Objects.equals(student.getAcademicSessionId(), targetSession))
                .forEach(student -> unique.put(student.getId(), student));
        else current.stream().filter(a -> a.getStudent().isActive()).forEach(assignment -> unique.put(assignment.getStudent().getId(), assignment.getStudent()));
        if (unique.isEmpty()) return List.of();
        Map<Long, String> mentorNames = mentorProfiles.findAllByOrderByNameAsc().stream()
                .filter(p -> p.getUser() != null && p.getName() != null && !p.getName().isBlank())
                .collect(Collectors.toMap(p -> p.getUser().getId(), p -> p.getName().trim(), (a, b) -> a));
        Map<Long, String> mentors = new HashMap<>();
        current.forEach(a -> {
            String name = mentorNames.get(a.getMentor().getId());
            mentors.put(a.getStudent().getId(), name != null && !name.isBlank() ? name : null);
        });
        Map<Long, List<InternshipDetails>> details = internships.findAllByOnboardingStudentIdIn(unique.keySet())
                .stream()
                .collect(Collectors.groupingBy(i -> i.getOnboarding().getStudent().getId()));
        Map<Long, List<AttendanceRecord>> records = attendance
                .findAllByStudentIdInOrderByAttendanceDateAscIdAsc(unique.keySet())
                .stream().collect(Collectors.groupingBy(r -> r.getStudent().getId()));
        List<Long> allInternshipIds = details.values().stream()
                .flatMap(List::stream)
                .filter(i -> !i.isDeleted() && i.getId() != null)
                .map(InternshipDetails::getId)
                .distinct()
                .toList();
        Map<Long, Map<LocalDate, Set<String>>> exceptionLookup = (exceptions != null && !allInternshipIds.isEmpty())
                ? buildExceptionLookup(exceptions.findAllByInternshipIdInOrderByExceptionDateDesc(allInternshipIds))
                : Map.of();
        Map<Long, Boolean> hybridConfiguredByInternship = new HashMap<>();
        Map<String, Boolean> policyReadyCache = new HashMap<>();
        return unique.values().stream().flatMap(student -> {
            var profile = student.getStudentProfile();
            var account = student.getStudentAccount();
            String authoritativeUid = profile != null && profile.getUid() != null && !profile.getUid().isBlank()
                    ? profile.getUid().trim()
                    : (account != null && account.getUid() != null && !account.getUid().contains("@") && !account.getUid().isBlank()
                        ? account.getUid().trim() : null);
            List<InternshipDetails> owned = details.getOrDefault(student.getId(), List.of()).stream()
                    .filter(i -> !i.isDeleted())
                    .sorted(Comparator.comparing(i -> i.getOnboarding().getInternshipNumber())).toList();
            String branchLabel = profile == null || profile.getBranch() == null ? null : profile.getBranch().getLabel();
            if (owned.isEmpty())
                return java.util.stream.Stream.of(new StudentRow(student.getId(), null, null, authoritativeUid,
                        profile != null ? profile.getStudentName() : account == null ? null : account.getStudentName(),
                        branchLabel, mentors.get(student.getId()),
                        null, "NOT_SECURED",
                        totals(List.of(), null, exceptionLookup, hybridConfiguredByInternship, policyReadyCache),
                        reviewTotals(List.of())));
            return owned.stream().map(internship -> {
                List<AttendanceRecord> scoped = records.getOrDefault(student.getId(), List.of()).stream()
                        .filter(r -> r.getInternship() != null && r.getInternship().getId().equals(internship.getId()))
                        .toList();
                return new StudentRow(student.getId(), internship.getId(),
                        (int) internship.getOnboarding().getInternshipNumber(), authoritativeUid,
                        profile != null ? profile.getStudentName() : account == null ? null : account.getStudentName(),
                        branchLabel, mentors.get(student.getId()),
                        internship.getCompanyName(),
                        internship.getOnboarding().getWorkflowStatus().name(),
                        totals(scoped, internship, exceptionLookup, hybridConfiguredByInternship, policyReadyCache),
                        reviewTotals(scoped));
            });
        }).toList();
    }

    public History history(UserPrincipal principal, Long studentId) {
        return history(principal, studentId, null);
    }

    public History history(UserPrincipal principal, Long studentId, Long requestedInternshipId) {
        if (principal != null && principal.role().equals("STUDENT")) {
            if (!principal.id().equals(studentId)) {
                throw new AttendanceException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                        "You can only view your own attendance history");
            }
        } else {
            requireRole(principal);
            if (principal != null && principal.role().equals("MENTOR")
                    && assignments.findByStudentIdAndActiveTrue(studentId)
                            .filter(a -> a.getMentor().getId().equals(principal.id())).isEmpty())
                throw new AttendanceException(HttpStatus.FORBIDDEN, "STUDENT_NOT_ASSIGNED",
                        "This student is not assigned to you");
        }
        users.findById(studentId).filter(u -> u.getRole() == Role.STUDENT).orElseThrow(
                () -> new AttendanceException(HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND", "Student not found"));

        List<InternshipDetails> studentInternships = internships
                .findAllByOnboardingStudentIdOrderByOnboardingInternshipNumber(studentId);
        List<InternshipSummary> internshipSummaries = studentInternships.stream()
                .map(i -> new InternshipSummary(i.getId(), i.getOnboarding().getInternshipNumber(), i.getCompanyName(),
                        i.getInternshipMode() == null ? null : i.getInternshipMode().name()))
                .toList();

        InternshipDetails selectedInternship = null;
        if (requestedInternshipId != null) {
            selectedInternship = studentInternships.stream()
                    .filter(i -> i.getId().equals(requestedInternshipId))
                    .findFirst()
                    .orElseThrow(() -> new AttendanceException(HttpStatus.NOT_FOUND, "INTERNSHIP_NOT_FOUND",
                            "Internship was not found for this student"));
        } else if (!studentInternships.isEmpty()) {
            selectedInternship = studentInternships.get(0);
        }

        List<AttendanceRecord> records;
        if (selectedInternship != null) {
            records = attendance.findAllByStudentIdAndInternshipIdOrderByAttendanceDateAscIdAsc(studentId,
                    selectedInternship.getId());
        } else {
            records = attendance.findAllByStudentIdInOrderByAttendanceDateAscIdAsc(List.of(studentId));
        }

        Long selectedId = selectedInternship != null ? selectedInternship.getId() : null;
        String workingDays = selectedInternship != null ? selectedInternship.getWorkingDays() : null;
        List<AttendanceDailyException> rawExceptions = (exceptions != null && selectedInternship != null)
                ? exceptions.findAllByInternshipIdOrderByExceptionDateDesc(selectedInternship.getId())
                : List.of();
        List<ExceptionSummary> exceptionList = rawExceptions.stream()
                .map(e -> new ExceptionSummary(
                        e.getId(),
                        e.getExceptionDate() != null ? e.getExceptionDate().toString() : "",
                        e.getExceptionType() != null ? e.getExceptionType().name() : "",
                        e.getReason(),
                        e.getStatus() != null ? e.getStatus().name() : ""))
                .toList();
        return new History(studentId, clock.getZone().getId(),
                totals(records, selectedInternship, buildExceptionLookup(rawExceptions), new HashMap<>(), new HashMap<>()),
                records.stream().map(AttendanceService::response).toList(), internshipSummaries, selectedId,
                workingDays, exceptionList);
    }

    public Totals totals(List<AttendanceRecord> records) {
        return totals(records, null);
    }

    public Totals totals(List<AttendanceRecord> records, InternshipDetails fallbackInternship) {
        Map<Long, Map<LocalDate, Set<String>>> exceptionLookup = Map.of();
        if (exceptions != null) {
            Set<Long> ids = new HashSet<>();
            if (fallbackInternship != null && fallbackInternship.getId() != null) {
                ids.add(fallbackInternship.getId());
            }
            for (AttendanceRecord r : records) {
                if (r.getInternship() != null && r.getInternship().getId() != null) {
                    ids.add(r.getInternship().getId());
                }
            }
            if (!ids.isEmpty()) {
                exceptionLookup = buildExceptionLookup(
                        exceptions.findAllByInternshipIdInOrderByExceptionDateDesc(new ArrayList<>(ids)));
            }
        }
        return totals(records, fallbackInternship, exceptionLookup, new HashMap<>(), new HashMap<>());
    }

    private Totals totals(List<AttendanceRecord> records, InternshipDetails fallbackInternship,
            Map<Long, Map<LocalDate, Set<String>>> exceptionLookup,
            Map<Long, Boolean> hybridConfiguredByInternship,
            Map<String, Boolean> policyReadyCache) {
        LocalDate today = edu.institution.ims.internship.InternshipLifecycle.today(clock);
        InternshipDetails internship = fallbackInternship;
        if (internship == null) {
            for (AttendanceRecord r : records) {
                if (r.getInternship() != null) {
                    internship = r.getInternship();
                    break;
                }
            }
        }

        // 1. Student actual submissions (non-automatic, non-deleted, within date
        // bounds)
        Set<LocalDate> submittedDates = new HashSet<>();
        for (AttendanceRecord record : records) {
            if (record.getDeletedAt() != null || record.isAutomaticAbsent())
                continue;
            var curInternship = record.getInternship() != null ? record.getInternship() : internship;
            LocalDate date = record.getAttendanceDate();
            LocalDate effectiveEnd = effectiveEndDate(curInternship);
            if (curInternship != null && curInternship.getStartDate() != null
                    && date.isBefore(curInternship.getStartDate()))
                continue;
            if (effectiveEnd != null && date.isAfter(effectiveEnd))
                continue;
            submittedDates.add(date);
        }
        long submittedDays = submittedDates.size();

        // 2. Scheduled working days & calendar counts up to today (capped at early termination if applicable)
        long workingDays = 0;
        long holidays = 0;
        long leaveDays = 0;
        long approvedHolidayDays = 0;
        long approvedExtraWorkingDays = 0;
        LocalDate internshipEffectiveEnd = effectiveEndDate(internship);
        if (internship != null && internship.getStartDate() != null && internshipEffectiveEnd != null
                && !today.isBefore(internship.getStartDate()) && !internshipEffectiveEnd.isBefore(internship.getStartDate())) {
            LocalDate windowEnd = internshipEffectiveEnd.isBefore(today) ? internshipEffectiveEnd : today;
            Long studentId = !records.isEmpty() && records.get(0).getStudent() != null
                    ? records.get(0).getStudent().getId()
                    : (internship.getOnboarding() != null && internship.getOnboarding().getStudent() != null
                            ? internship.getOnboarding().getStudent().getId()
                            : null);
            for (LocalDate d = internship.getStartDate(); !d.isAfter(windowEnd); d = d.plusDays(1)) {
                boolean workingDay = isWorkingDay(internship, d);
                boolean holiday = calendar.getHolidays().contains(d);
                boolean leave = studentId != null && calendar.isExcluded(studentId, d);
                boolean approvedHoliday = hasException(exceptionLookup, internship.getId(), d,
                        AttendanceExceptionType.COMPANY_HOLIDAY, AttendanceExceptionStatus.APPROVED);
                boolean approvedExtra = hasException(exceptionLookup, internship.getId(), d,
                        AttendanceExceptionType.EXTRA_WORKDAY, AttendanceExceptionStatus.APPROVED);

                if (approvedHoliday)
                    approvedHolidayDays++;
                if (holiday || approvedHoliday)
                    holidays++;
                if (leave)
                    leaveDays++;
                if (approvedExtra)
                    approvedExtraWorkingDays++;

                if ((workingDay || approvedExtra) && !holiday && !leave && !approvedHoliday
                        && isTrackedWorkingPolicy(internship, d, hybridConfiguredByInternship, policyReadyCache)) {
                    workingDays++;
                }
            }
        }

        // 3. Status mapping on applicable working days (each submission counts individually, up to 2 per day)
        long pendingCount = 0;
        long present = 0;
        long absent = 0;
        Set<LocalDate> extraWorkDatesWithPresent = new HashSet<>();
        for (AttendanceRecord record : records) {
            if (record.getDeletedAt() != null)
                continue;
            LocalDate date = record.getAttendanceDate();
            var curInternship = record.getInternship() != null ? record.getInternship() : internship;
            if (curInternship == null)
                continue;
            LocalDate curEffectiveEnd = effectiveEndDate(curInternship);
            if (date.isAfter(today)
                    || (curInternship.getStartDate() != null && date.isBefore(curInternship.getStartDate()))
                    || (curEffectiveEnd != null && date.isAfter(curEffectiveEnd)))
                continue;

            // If date is a declared holiday (pending or approved), it must not be PRESENT or ABSENT
            boolean isHolidayException = hasException(exceptionLookup, curInternship.getId(), date,
                    AttendanceExceptionType.COMPANY_HOLIDAY, AttendanceExceptionStatus.APPROVED)
                    || hasException(exceptionLookup, curInternship.getId(), date,
                            AttendanceExceptionType.COMPANY_HOLIDAY, AttendanceExceptionStatus.PENDING);
            if (isHolidayException)
                continue;

            // Exclude if institutional student leave
            if (calendar.isExcluded(record.getStudent().getId(), date)
                    || !isTrackedWorkingPolicy(curInternship, date, hybridConfiguredByInternship, policyReadyCache))
                continue;

            boolean isScheduledWorkingDay = isWorkingDay(curInternship, date);
            boolean isApprovedExtraWork = hasException(exceptionLookup, curInternship.getId(), date,
                    AttendanceExceptionType.EXTRA_WORKDAY, AttendanceExceptionStatus.APPROVED);

            if (record.getAttendanceResult() == AttendanceResult.PENDING_MENTOR_REVIEW) {
                pendingCount++;
                continue;
            }
            if (record.getAttendanceResult() != AttendanceResult.PRESENT
                    && record.getAttendanceResult() != AttendanceResult.ABSENT)
                continue;

            if (record.getAttendanceResult() == AttendanceResult.PRESENT) {
                // Valid finalized PRESENT record counts on scheduled working days or approved
                // extra workdays
                if (isScheduledWorkingDay || isApprovedExtraWork) {
                    present++;
                    if (!isScheduledWorkingDay) {
                        extraWorkDatesWithPresent.add(date);
                    }
                }
            } else if (record.getAttendanceResult() == AttendanceResult.ABSENT || record.isAutomaticAbsent()) {
                // Absent is counted on scheduled working days or approved extra workdays
                if (isScheduledWorkingDay || isApprovedExtraWork) {
                    absent++;
                }
            }
        }
        long pendingDays = pendingCount;
        long total = present + absent;
        long totalExtraWorkingDays = Math.max(approvedExtraWorkingDays, (long) extraWorkDatesWithPresent.size());
        return new Totals(submittedDays, present, absent, leaveDays, 0, holidays, workingDays, pendingDays, total,
                total == 0 ? null
                        : BigDecimal.valueOf(present * 100).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP),
                approvedHolidayDays, totalExtraWorkingDays);
    }

    private static Map<Long, Map<LocalDate, Set<String>>> buildExceptionLookup(List<AttendanceDailyException> list) {
        if (list == null || list.isEmpty()) {
            return Map.of();
        }
        Map<Long, Map<LocalDate, Set<String>>> lookup = new HashMap<>();
        for (AttendanceDailyException e : list) {
            if (e.getInternship() == null || e.getInternship().getId() == null || e.getExceptionDate() == null
                    || e.getExceptionType() == null || e.getStatus() == null) {
                continue;
            }
            lookup.computeIfAbsent(e.getInternship().getId(), k -> new HashMap<>())
                    .computeIfAbsent(e.getExceptionDate(), k -> new HashSet<>())
                    .add(e.getExceptionType().name() + ":" + e.getStatus().name());
        }
        return lookup;
    }

    private boolean hasException(Map<Long, Map<LocalDate, Set<String>>> lookup, Long internshipId,
            LocalDate date, AttendanceExceptionType type, AttendanceExceptionStatus status) {
        if (date == null) {
            return false;
        }
        if (internshipId == null) {
            return exceptions != null && exceptions.existsByInternshipIdAndExceptionDateAndExceptionTypeAndStatus(
                    null, date, type, status);
        }
        if (lookup == null) {
            return false;
        }
        Map<LocalDate, Set<String>> byDate = lookup.get(internshipId);
        if (byDate == null) {
            return false;
        }
        Set<String> keys = byDate.get(date);
        return keys != null && keys.contains(type.name() + ":" + status.name());
    }

    private boolean isTrackedWorkingPolicy(InternshipDetails internship, LocalDate date,
            Map<Long, Boolean> hybridConfiguredByInternship, Map<String, Boolean> policyReadyCache) {
        if (internship.getInternshipMode() != InternshipMode.HYBRID) {
            return policies.resolve(internship, date).configurationReady();
        }
        Long id = internship.getId();
        String cacheKey = id != null && date != null ? id + ":" + date.getDayOfWeek().name() : null;
        boolean resolvedReady = cacheKey != null
                ? policyReadyCache.computeIfAbsent(cacheKey, k -> policies.resolve(internship, date).configurationReady())
                : policies.resolve(internship, date).configurationReady();
        if (resolvedReady) {
            return true;
        }
        boolean configured = id != null && hybridConfiguredByInternship.computeIfAbsent(id,
                policies::hasConfiguredHybridSchedule);
        return !configured;
    }

    private static LocalDate effectiveEndDate(InternshipDetails internship) {
        if (internship == null) return null;
        if (internship.isEarlyTerminated() && internship.getTerminatedAt() != null) {
            LocalDate terminated = internship.getTerminatedAt().atZone(java.time.ZoneId.of("Asia/Kolkata")).toLocalDate();
            if (internship.getEndDate() == null || terminated.isBefore(internship.getEndDate())) {
                return terminated;
            }
        }
        return internship.getEndDate();
    }
    private static boolean isWorkingDay(InternshipDetails internship, LocalDate date) {
        if (internship == null || date == null)
            return false;
        if (internship.getWorkingDays() == null) {
            return date.getDayOfWeek() != DayOfWeek.SATURDAY && date.getDayOfWeek() != DayOfWeek.SUNDAY;
        }
        return internship.isWorkingDay(date);
    }

    private ReviewTotals reviewTotals(List<AttendanceRecord> records) {
        var submitted = records.stream().filter(r -> !r.isAutomaticAbsent() && r.getDeletedAt() == null).toList();
        return new ReviewTotals(submitted.size(),
                submitted.stream().filter(r -> r.getEvidence() != null
                        && r.getEvidence().getLocationVerificationStatus() == LocationVerificationStatus.VERIFIED)
                        .count(),
                submitted.stream()
                        .filter(r -> r.getAttendanceResult() == AttendanceResult.PENDING_MENTOR_REVIEW
                                && AttendanceReviewResponse.from(r).status() == AttendanceReviewStatus.PENDING)
                        .count(),
                submitted.stream()
                        .filter(r -> AttendanceReviewResponse.from(r).status() == AttendanceReviewStatus.APPROVED)
                        .count(),
                submitted.stream()
                        .filter(r -> AttendanceReviewResponse.from(r).status() == AttendanceReviewStatus.REJECTED)
                        .count(),
                submitted.stream()
                        .filter(r -> AttendanceReviewResponse.from(r).status() == AttendanceReviewStatus.MANUAL_REVIEW)
                        .count());
    }

    private void requireRole(UserPrincipal principal) {
        if (principal == null || !principal.active()
                || !(principal.role().equals("ADMIN") || principal.role().equals("MENTOR")))
            throw new AttendanceException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Admin or faculty mentor access required");
    }
}
