package edu.institution.ims.industrymentor;

import edu.institution.ims.academicsession.AcademicSessionService;
import edu.institution.ims.internship.InternshipDetails;
import edu.institution.ims.internship.InternshipDetailsRepository;
import edu.institution.ims.mentor.MentorProfile;
import edu.institution.ims.mentor.MentorProfileRepository;
import edu.institution.ims.mentor.MentorStudentAssignment;
import edu.institution.ims.mentor.MentorStudentAssignmentRepository;
import edu.institution.ims.notification.MentorNotificationService;
import edu.institution.ims.notification.NotificationService;
import edu.institution.ims.security.UserPrincipal;
import edu.institution.ims.studentprofile.StudentProfile;
import edu.institution.ims.user.Role;
import edu.institution.ims.user.StudentAccount;
import edu.institution.ims.user.User;
import edu.institution.ims.user.UserRepository;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
public class IndustryMentorTaskFeedbackService {
    public record StudentInternshipOption(
            short internshipNumber,
            String companyName
    ) {}

    public record IndustryMentorStudentRow(
            Long userId,
            String name,
            String uid,
            String email,
            String mobileNumber,
            String localAddress,
            String branchLabel,
            Integer semester,
            long taskCount,
            long feedbackCount,
            List<StudentInternshipOption> internships
    ) {}

    public record CreateTaskRequest(
            @NotBlank(message = "Task title is required") @Size(max = 200) String title,
            @Size(max = 2000) String description,
            LocalDate dueDate,
            @Pattern(regexp = "LOW|MEDIUM|HIGH", message = "Priority must be LOW, MEDIUM, or HIGH") String priority
    ) {}

    public record UpdateTaskProgressRequest(
            @NotBlank(message = "Status is required")
            @Pattern(regexp = "ASSIGNED|IN_PROGRESS|COMPLETED", message = "Status must be ASSIGNED, IN_PROGRESS, or COMPLETED")
            String status,
            @Size(max = 1000) String progressNotes
    ) {}

    public record TaskResponse(
            Long id,
            Long industryMentorUserId,
            String industryMentorName,
            String industryMentorEmail,
            String companyName,
            Long studentUserId,
            String studentName,
            String studentUid,
            String studentEmail,
            Long academicSessionId,
            String title,
            String description,
            LocalDate dueDate,
            String priority,
            String status,
            String progressNotes,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record CreateFeedbackRequest(
            @Min(value = 1, message = "Internship number must be 1 or 2")
            @Max(value = 2, message = "Internship number must be 1 or 2")
            Short internshipNumber,
            @Min(value = 1, message = "Rating must be between 1 and 5")
            @Max(value = 5, message = "Rating must be between 1 and 5")
            Short rating,
            @NotBlank(message = "Feedback is required") @Size(max = 2000) String feedbackText,
            @Size(max = 1000) String strengths,
            @Size(max = 1000) String areasForImprovement
    ) {}

    public record ReplyFeedbackRequest(
            @NotBlank(message = "Reply text is required") @Size(max = 2000) String replyText
    ) {}

    public record FeedbackReplyItem(
            Long id,
            Long repliedByUserId,
            String repliedByName,
            String repliedByRole,
            String replyText,
            Instant repliedAt
    ) {}

    public record FeedbackAcknowledgementItem(
            Long acknowledgedByUserId,
            String acknowledgedByName,
            String acknowledgedByRole,
            Instant acknowledgedAt
    ) {}

    public record FeedbackResponse(
            Long id,
            Long industryMentorUserId,
            String industryMentorName,
            String industryMentorEmail,
            String companyName,
            Long studentUserId,
            String studentName,
            String studentUid,
            String studentEmail,
            String internshipCompanyName,
            Long academicSessionId,
            short internshipNumber,
            Short rating,
            String feedbackText,
            String strengths,
            String areasForImprovement,
            Instant createdAt,
            boolean acknowledged,
            Instant acknowledgedAt,
            List<FeedbackReplyItem> replies,
            List<FeedbackAcknowledgementItem> acknowledgements
    ) {}

    private final IndustryMentorStudentAssignmentRepository imAssignments;
    private final MentorStudentAssignmentRepository facultyAssignments;
    private final IndustryMentorProfileRepository imProfiles;
    private final IndustryMentorTaskRepository tasks;
    private final IndustryMentorFeedbackRepository feedbackRepo;

    @Autowired(required = false)
    private AcademicSessionService sessions;

    @Autowired(required = false)
    private NotificationService notifications;

    @Autowired(required = false)
    private MentorNotificationService mentorNotifications;

    @Autowired(required = false)
    private IndustryMentorFeedbackAcknowledgementRepository acknowledgements;

    @Autowired(required = false)
    private IndustryMentorFeedbackReplyRepository repliesRepo;

    @Autowired(required = false)
    private MentorProfileRepository facultyProfiles;

    @Autowired(required = false)
    private UserRepository users;

    @Autowired(required = false)
    private InternshipDetailsRepository internshipDetails;

    @Autowired(required = false)
    private PlatformTransactionManager transactionManager;

    @Autowired(required = false)
    private edu.institution.ims.common.SchedulerLockService schedulerLockService;

    public IndustryMentorTaskFeedbackService(
            IndustryMentorStudentAssignmentRepository imAssignments,
            MentorStudentAssignmentRepository facultyAssignments,
            IndustryMentorProfileRepository imProfiles,
            IndustryMentorTaskRepository tasks,
            IndustryMentorFeedbackRepository feedbackRepo) {
        this.imAssignments = imAssignments;
        this.facultyAssignments = facultyAssignments;
        this.imProfiles = imProfiles;
        this.tasks = tasks;
        this.feedbackRepo = feedbackRepo;
    }

    @Transactional(readOnly = true)
    public List<IndustryMentorStudentRow> listAssignedStudents(UserPrincipal principal) {
        requireRole(principal, Role.INDUSTRY_MENTOR);
        List<User> students = imAssignments.findAllByIndustryMentorIdAndActiveTrueOrderByStudentEmailAsc(principal.id()).stream()
                .map(IndustryMentorStudentAssignment::getStudent)
                .filter(User::isActive)
                .toList();
        if (students.isEmpty()) {
            return List.of();
        }
        List<Long> studentIds = students.stream().map(User::getId).toList();
        Map<Long, Long> taskCounts = toCountMap(tasks.countGroupedByMentorAndStudentIds(principal.id(), studentIds));
        Map<Long, Long> feedbackCounts = toCountMap(feedbackRepo.countGroupedByMentorAndStudentIds(principal.id(), studentIds));
        Map<Long, List<StudentInternshipOption>> internshipsByStudent = new HashMap<>();
        if (internshipDetails != null) {
            for (InternshipDetails d : internshipDetails.findAllByOnboardingStudentIdIn(studentIds)) {
                if (!d.isDeleted() && d.getOnboarding() != null && d.getOnboarding().getStudent() != null) {
                    internshipsByStudent
                            .computeIfAbsent(d.getOnboarding().getStudent().getId(), k -> new ArrayList<>())
                            .add(new StudentInternshipOption(
                                    (short) d.getOnboarding().getInternshipNumber(),
                                    blankToNull(d.getCompanyName())));
                }
            }
            internshipsByStudent.values().forEach(list -> list.sort(Comparator.comparingInt(StudentInternshipOption::internshipNumber)));
        }
        return students.stream()
                .map(student -> {
                    StudentProfile p = student.getStudentProfile();
                    StudentAccount a = student.getStudentAccount();
                    String name = p != null && blankToNull(p.getStudentName()) != null
                            ? p.getStudentName()
                            : (a != null ? a.getStudentName() : null);
                    String uid = p != null && blankToNull(p.getUid()) != null
                            ? p.getUid()
                            : (a != null ? a.getUid() : null);
                    String email = p != null && blankToNull(p.getInstituteEmail()) != null
                            ? p.getInstituteEmail()
                            : student.getEmail();
                    String mobile = p != null ? blankToNull(p.getPhoneNumber()) : null;
                    String address = p != null
                            ? (blankToNull(p.getCurrentAddress()) != null ? p.getCurrentAddress().trim() : blankToNull(p.getPermanentAddress()))
                            : null;
                    String branchLabel = (p != null && p.getBranch() != null) ? p.getBranch().getLabel() : null;
                    Integer semester = (p != null && p.getSemester() != null) ? p.getSemester() : (a != null ? a.getSemester() : null);
                    long tCount = taskCounts.getOrDefault(student.getId(), 0L);
                    long fCount = feedbackCounts.getOrDefault(student.getId(), 0L);
                    List<StudentInternshipOption> studentInternships = internshipsByStudent.getOrDefault(
                            student.getId(), List.of(new StudentInternshipOption((short) 1, null)));
                    return new IndustryMentorStudentRow(
                            student.getId(), name, uid, email, mobile, address, branchLabel, semester, tCount, fCount,
                            studentInternships
                    );
                })
                .toList();
    }

    private static Map<Long, Long> toCountMap(List<Object[]> rows) {
        if (rows == null || rows.isEmpty()) return Map.of();
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : rows) {
            if (row != null && row.length >= 2 && row[0] instanceof Number id && row[1] instanceof Number cnt) {
                map.put(id.longValue(), cnt.longValue());
            }
        }
        return map;
    }

    @Transactional
    public TaskResponse assignTask(Long studentUserId, CreateTaskRequest req, UserPrincipal principal) {
        requireRole(principal, Role.INDUSTRY_MENTOR);
        IndustryMentorStudentAssignment assignment = requireAssignedToIndustryMentor(principal.id(), studentUserId);
        User mentor = assignment.getIndustryMentor();
        User student = assignment.getStudent();
        String priority = blankToNull(req.priority()) != null ? req.priority().trim().toUpperCase(Locale.ROOT) : "MEDIUM";
        IndustryMentorTask saved = tasks.saveAndFlush(new IndustryMentorTask(
                mentor,
                student,
                student.getAcademicSessionId(),
                req.title().trim(),
                blankToNull(req.description()),
                req.dueDate(),
                priority
        ));
        return toTaskResponse(saved, mentorProfileMap());
    }

    @Transactional
    public TaskResponse editTask(Long taskId, CreateTaskRequest req, UserPrincipal principal) {
        requireRole(principal, Role.INDUSTRY_MENTOR);
        IndustryMentorTask task = tasks.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));
        if (!task.getIndustryMentor().getId().equals(principal.id())) {
            throw new AccessDeniedException("You may only edit tasks you created");
        }
        if ("COMPLETED".equals(task.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Task is already marked as Done and cannot be edited");
        }
        String priority = blankToNull(req.priority()) != null ? req.priority().trim().toUpperCase(Locale.ROOT) : "MEDIUM";
        task.updateDetails(req.title().trim(), blankToNull(req.description()), req.dueDate(), priority);
        return toTaskResponse(tasks.saveAndFlush(task), mentorProfileMap());
    }

    @Transactional
    public TaskResponse updateTaskProgress(Long taskId, UpdateTaskProgressRequest req, UserPrincipal principal) {
        requireRole(principal, Role.INDUSTRY_MENTOR);
        IndustryMentorTask task = tasks.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));
        if (!task.getIndustryMentor().getId().equals(principal.id())) {
            throw new AccessDeniedException("You may only update tasks you created");
        }
        if ("COMPLETED".equals(task.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Task is already marked as Done and cannot be modified further");
        }
        String nextStatus = req.status().trim().toUpperCase(Locale.ROOT);
        String notes = blankToNull(req.progressNotes());
        task.updateProgress(nextStatus, notes);
        IndustryMentorTask saved = tasks.saveAndFlush(task);
        if (!"COMPLETED".equals(nextStatus)) {
            Instant now = Instant.now();
            notifyTaskNotCompleted(saved, "industry-task-not-done:" + saved.getId() + ":" + now.toEpochMilli(),
                    "INDUSTRY_TASK_NOT_COMPLETED", now);
        }
        return toTaskResponse(saved, mentorProfileMap());
    }

    @Scheduled(cron = "0 0 9 * * *", zone = "Asia/Kolkata")
    public void notifyOverdueTasksScheduled() {
        Runnable job = () -> notifyOverdueTasks(LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")));
        if (schedulerLockService != null) {
            schedulerLockService.runWithLock("scheduler:industry-overdue-tasks", job);
        } else {
            job.run();
        }
    }

    @Transactional
    public void notifyOverdueTasks(LocalDate today) {
        List<IndustryMentorTask> overdue = tasks.findAllByStatusNotAndDueDateBefore("COMPLETED", today);
        Instant now = Instant.now();
        for (IndustryMentorTask t : overdue) {
            notifyTaskNotCompleted(t, "industry-task-overdue:" + t.getId() + ":" + t.getDueDate(),
                    "INDUSTRY_TASK_OVERDUE", now);
        }
    }

    private void notifyTaskNotCompleted(IndustryMentorTask task, String eventKey, String type, Instant at) {
        User student = task.getStudent();
        User im = task.getIndustryMentor();
        String imName = imProfiles.findByUserId(im.getId())
                .map(IndustryMentorProfile::getName)
                .filter(n -> n != null && !n.isBlank())
                .orElse(im.getEmail());
        String title = "Industry Mentor task not completed: " + task.getTitle();
        String remarks = task.getProgressNotes() != null ? " Feedback: " + task.getProgressNotes() : "";
        String studentMsg = "Your Industry Mentor (" + imName + ") marked the task \"" + task.getTitle() + "\" as not completed." + remarks;

        if (notifications != null) {
            notifications.create(
                    student.getId(),
                    eventKey,
                    type,
                    title,
                    studentMsg,
                    task.getProgressNotes(),
                    imName,
                    "/student/dashboard",
                    at,
                    student.getAcademicSessionId()
            );
            notifications.notifyCoordinators(
                    student.getId(),
                    eventKey + ":admin",
                    type,
                    title,
                    " has an incomplete Industry Mentor task \"" + task.getTitle() + "\" (by " + imName + ")." + remarks,
                    "/admin/progress",
                    at
            );
        }
        if (mentorNotifications != null) {
            mentorNotifications.workflowSubmitted(
                    student.getId(),
                    eventKey + ":mentor",
                    type,
                    title,
                    "Industry Mentor (" + imName + ") marked task \"" + task.getTitle() + "\" as not completed." + remarks,
                    "/mentor/dashboard",
                    at
            );
        }
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listTasksForIndustryMentor(UserPrincipal principal, Long studentUserId) {
        requireRole(principal, Role.INDUSTRY_MENTOR);
        List<IndustryMentorTask> rows;
        if (studentUserId != null) {
            requireAssignedToIndustryMentor(principal.id(), studentUserId);
            rows = tasks.findAllByIndustryMentorIdAndStudentIdOrderByCreatedAtDesc(principal.id(), studentUserId);
        } else {
            rows = tasks.findAllByIndustryMentorIdOrderByCreatedAtDesc(principal.id());
        }
        Map<Long, IndustryMentorProfile> profiles = mentorProfileMap();
        return rows.stream().map(t -> toTaskResponse(t, profiles)).toList();
    }

    @Transactional
    public FeedbackResponse submitFeedback(Long studentUserId, CreateFeedbackRequest req, UserPrincipal principal) {
        requireRole(principal, Role.INDUSTRY_MENTOR);
        IndustryMentorStudentAssignment assignment = requireAssignedToIndustryMentor(principal.id(), studentUserId);
        User mentor = assignment.getIndustryMentor();
        User student = assignment.getStudent();
        short internNum = req.internshipNumber() != null ? req.internshipNumber() : 1;
        IndustryMentorFeedback saved = feedbackRepo.saveAndFlush(new IndustryMentorFeedback(
                mentor,
                student,
                student.getAcademicSessionId(),
                internNum,
                req.rating(),
                req.feedbackText().trim(),
                blankToNull(req.strengths()),
                blankToNull(req.areasForImprovement())
        ));
        FeedbackResponse response = toFeedbackResponses(List.of(saved), null).get(0);
        Instant now = saved.getCreatedAt() != null ? saved.getCreatedAt() : Instant.now();
        String mentorLabel = response.industryMentorName();
        String studentLabel = response.studentName();
        if (mentorNotifications != null) {
            mentorNotifications.workflowSubmitted(
                    student.getId(),
                    "im-feedback:" + saved.getId(),
                    "INDUSTRY_FEEDBACK_SUBMITTED",
                    "New Industry Mentor feedback",
                    "Industry Mentor " + mentorLabel + " submitted feedback for " + studentLabel
                            + " (Internship " + internNum + ").",
                    "/mentor/feedback",
                    now
            );
        }
        if (notifications != null) {
            notifications.notifyCoordinators(
                    student.getId(),
                    "im-feedback:" + saved.getId(),
                    "INDUSTRY_FEEDBACK_SUBMITTED",
                    "New Industry Mentor feedback",
                    " received feedback from Industry Mentor " + mentorLabel + " (Internship " + internNum + ").",
                    "/admin/feedback",
                    now
            );
        }
        return response;
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponse> listFeedbackForIndustryMentor(UserPrincipal principal, Long studentUserId) {
        requireRole(principal, Role.INDUSTRY_MENTOR);
        List<IndustryMentorFeedback> rows;
        if (studentUserId != null) {
            requireAssignedToIndustryMentor(principal.id(), studentUserId);
            rows = feedbackRepo.findAllByIndustryMentorIdAndStudentIdOrderByCreatedAtDesc(principal.id(), studentUserId);
        } else {
            rows = feedbackRepo.findAllByIndustryMentorIdOrderByCreatedAtDesc(principal.id());
        }
        return toFeedbackResponses(rows, null);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listTasksForStudent(UserPrincipal principal) {
        requireRole(principal, Role.STUDENT);
        Map<Long, IndustryMentorProfile> profiles = mentorProfileMap();
        return tasks.findAllByStudentIdInOrderByCreatedAtDesc(List.of(principal.id())).stream()
                .sorted(Comparator.comparing(IndustryMentorTask::getCreatedAt))
                .map(t -> toTaskResponse(t, profiles))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listTasksForFacultyMentor(UserPrincipal principal, Long studentUserId) {
        requireRole(principal, Role.MENTOR);
        Set<Long> studentIds = facultyAssignedStudentIds(principal.id(), studentUserId);
        if (studentIds.isEmpty()) return List.of();
        Map<Long, IndustryMentorProfile> profiles = mentorProfileMap();
        return tasks.findAllByStudentIdInOrderByCreatedAtDesc(studentIds).stream()
                .map(t -> toTaskResponse(t, profiles))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponse> listFeedbackForFacultyMentor(UserPrincipal principal, Long studentUserId) {
        requireRole(principal, Role.MENTOR);
        Set<Long> studentIds = facultyAssignedStudentIds(principal.id(), studentUserId);
        if (studentIds.isEmpty()) return List.of();
        List<IndustryMentorFeedback> rows = feedbackRepo.findAllByStudentIdInOrderByCreatedAtDesc(studentIds);
        return toFeedbackResponses(rows, principal.id());
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listTasksForAdmin(Long sessionId, Long studentUserId) {
        Long targetSession = sessions != null ? sessions.selectedId(sessionId) : sessionId;
        List<IndustryMentorTask> rows = targetSession != null
                ? tasks.findAllByAcademicSessionIdOrderByCreatedAtDesc(targetSession)
                : tasks.findAllByOrderByCreatedAtDesc();
        Map<Long, IndustryMentorProfile> profiles = mentorProfileMap();
        return rows.stream()
                .filter(t -> studentUserId == null || t.getStudent().getId().equals(studentUserId))
                .map(t -> toTaskResponse(t, profiles))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponse> listFeedbackForAdmin(Long sessionId, Long studentUserId) {
        return listFeedbackForAdmin(sessionId, studentUserId, null);
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponse> listFeedbackForAdmin(Long sessionId, Long studentUserId, Long viewerUserId) {
        return listFeedbackForAdmin(sessionId, studentUserId, viewerUserId, null, null);
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponse> listFeedbackForAdmin(Long sessionId, Long studentUserId, Long viewerUserId, Integer page, Integer size) {
        Long targetSession = sessions != null ? sessions.selectedId(sessionId) : sessionId;
        if (studentUserId != null) {
            List<IndustryMentorFeedback> byStudent = feedbackRepo.findAllByStudentIdInOrderByCreatedAtDesc(List.of(studentUserId))
                    .stream()
                    .filter(f -> targetSession == null || Objects.equals(f.getAcademicSessionId(), targetSession))
                    .toList();
            return toFeedbackResponses(byStudent, viewerUserId);
        }
        if (targetSession != null && page != null && size != null && size > 0) {
            var pageable = org.springframework.data.domain.PageRequest.of(Math.max(page, 0), Math.min(size, 200));
            return toFeedbackResponses(feedbackRepo.findAllByAcademicSessionIdOrderByCreatedAtDesc(targetSession, pageable).getContent(), viewerUserId);
        }
        List<IndustryMentorFeedback> rows = targetSession != null
                ? feedbackRepo.findAllByAcademicSessionIdOrderByCreatedAtDesc(targetSession)
                : feedbackRepo.findAllByOrderByCreatedAtDesc();
        return toFeedbackResponses(rows, viewerUserId);
    }

    public FeedbackResponse acknowledgeFeedback(Long feedbackId, UserPrincipal principal) {
        if (principal == null || !principal.active()
                || (!Role.MENTOR.name().equals(principal.role()) && !Role.ADMIN.name().equals(principal.role()))) {
            throw new AccessDeniedException("Only Faculty Mentors or III Cell Incharge can acknowledge feedback");
        }
        record AckContext(Long industryMentorId, Long academicSessionId, int internshipNumber, String studentName,
                          IndustryMentorFeedbackAcknowledgement existingAck) {}

        AckContext ctx = runInTx(true, () -> {
            IndustryMentorFeedback fb = feedbackRepo.findById(feedbackId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Feedback not found"));
            if (Role.MENTOR.name().equals(principal.role())) {
                Set<Long> assigned = facultyAssignedStudentIds(principal.id(), null);
                if (!assigned.contains(fb.getStudent().getId())) {
                    throw new AccessDeniedException("Student is not assigned to you");
                }
            }
            IndustryMentorFeedbackAcknowledgement existing = acknowledgements != null
                    ? acknowledgements.findByFeedbackIdAndAcknowledgedByUserId(feedbackId, principal.id()).orElse(null)
                    : null;
            return new AckContext(
                    fb.getIndustryMentor().getId(),
                    fb.getAcademicSessionId(),
                    fb.getInternshipNumber(),
                    resolveStudentName(fb.getStudent()),
                    existing
            );
        });

        if (acknowledgements != null) {
            boolean createdNew = false;
            IndustryMentorFeedbackAcknowledgement ack = ctx.existingAck();
            if (ack == null) {
                Instant now = Instant.now();
                try {
                    ack = runInTx(false, () -> acknowledgements.saveAndFlush(
                            new IndustryMentorFeedbackAcknowledgement(feedbackId, principal.id(), now)));
                    createdNew = true;
                } catch (DataIntegrityViolationException concurrentInsert) {
                    ack = runInTx(true, () -> acknowledgements
                            .findByFeedbackIdAndAcknowledgedByUserId(feedbackId, principal.id())
                            .orElseThrow(() -> concurrentInsert));
                }
            }
            if (createdNew && ack != null && notifications != null) {
                String actor = resolveActorLabel(principal);
                notifications.notifyIndustryMentor(
                        ctx.industryMentorId(),
                        ctx.academicSessionId(),
                        "im-feedback-ack:" + feedbackId + ":" + principal.id(),
                        "INDUSTRY_FEEDBACK_ACKNOWLEDGED",
                        "Feedback acknowledged",
                        actor + " acknowledged your feedback for " + ctx.studentName()
                                + " (Internship " + ctx.internshipNumber() + ").",
                        "/industry-mentor/feedback",
                        ack.getAcknowledgedAt()
                );
            }
        }
        return runInTx(true, () -> {
            IndustryMentorFeedback fb = feedbackRepo.findById(feedbackId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Feedback not found"));
            return toFeedbackResponses(List.of(fb), principal.id()).get(0);
        });
    }

    private <T> T runInTx(boolean readOnly, java.util.function.Supplier<T> action) {
        if (transactionManager == null) {
            return action.get();
        }
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setReadOnly(readOnly);
        return tx.execute(status -> action.get());
    }

    @Transactional
    public FeedbackResponse replyToFeedback(Long feedbackId, ReplyFeedbackRequest req, UserPrincipal principal) {
        if (principal == null || !principal.active()
                || (!Role.MENTOR.name().equals(principal.role()) && !Role.ADMIN.name().equals(principal.role()))) {
            throw new AccessDeniedException("Only Faculty Mentors or III Cell Incharge can reply to feedback");
        }
        IndustryMentorFeedback fb = feedbackRepo.findById(feedbackId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Feedback not found"));
        if (Role.MENTOR.name().equals(principal.role())) {
            Set<Long> assigned = facultyAssignedStudentIds(principal.id(), null);
            if (!assigned.contains(fb.getStudent().getId())) {
                throw new AccessDeniedException("Student is not assigned to you");
            }
        }
        if (repliesRepo != null) {
            IndustryMentorFeedbackReply savedReply = repliesRepo.saveAndFlush(new IndustryMentorFeedbackReply(
                    feedbackId,
                    principal.id(),
                    principal.role(),
                    req.replyText().trim(),
                    Instant.now()
            ));
            if (notifications != null) {
                String actor = resolveActorLabel(principal);
                String studentName = resolveStudentName(fb.getStudent());
                notifications.notifyIndustryMentor(
                        fb.getIndustryMentor().getId(),
                        fb.getAcademicSessionId(),
                        "im-feedback-reply:" + savedReply.getId(),
                        "INDUSTRY_FEEDBACK_REPLIED",
                        "New response to your feedback",
                        actor + " replied to your feedback for " + studentName
                                + " (Internship " + fb.getInternshipNumber() + ").",
                        "/industry-mentor/feedback",
                        savedReply.getRepliedAt()
                );
            }
        }
        return toFeedbackResponses(List.of(fb), principal.id()).get(0);
    }

    private String resolveActorLabel(UserPrincipal principal) {
        if (Role.ADMIN.name().equals(principal.role())) {
            return "III Cell Incharge";
        }
        if (facultyProfiles != null) {
            String name = facultyProfiles.findByUserId(principal.id())
                    .map(MentorProfile::getName)
                    .map(IndustryMentorTaskFeedbackService::blankToNull)
                    .orElse(null);
            if (name != null) return "Faculty Mentor " + name;
        }
        return "Faculty Mentor";
    }

    private static String resolveStudentName(User st) {
        StudentProfile sp = st.getStudentProfile();
        StudentAccount sa = st.getStudentAccount();
        if (sp != null && blankToNull(sp.getStudentName()) != null) return sp.getStudentName();
        if (sa != null && blankToNull(sa.getStudentName()) != null) return sa.getStudentName();
        return st.getEmail();
    }

    private IndustryMentorStudentAssignment requireAssignedToIndustryMentor(Long mentorUserId, Long studentUserId) {
        IndustryMentorStudentAssignment assignment = imAssignments.findByStudentIdAndActiveTrue(studentUserId)
                .orElseThrow(() -> new AccessDeniedException("Student is not assigned to you"));
        if (!assignment.getIndustryMentor().getId().equals(mentorUserId)) {
            throw new AccessDeniedException("Student is not assigned to you");
        }
        return assignment;
    }

    private Set<Long> facultyAssignedStudentIds(Long facultyMentorUserId, Long filterStudentUserId) {
        Set<Long> assigned = new LinkedHashSet<>();
        for (MentorStudentAssignment a : facultyAssignments.findAllByMentorIdAndActiveTrueOrderByStudentEmailAsc(facultyMentorUserId)) {
            if (a.getStudent() != null && a.getStudent().isActive()) {
                assigned.add(a.getStudent().getId());
            }
        }
        if (filterStudentUserId != null) {
            if (!assigned.contains(filterStudentUserId)) {
                throw new AccessDeniedException("Student is not assigned to you");
            }
            return Set.of(filterStudentUserId);
        }
        return assigned;
    }

    private Map<Long, IndustryMentorProfile> mentorProfileMap() {
        Map<Long, IndustryMentorProfile> map = new HashMap<>();
        for (IndustryMentorProfile p : imProfiles.findAll()) {
            map.put(p.getUser().getId(), p);
        }
        return map;
    }

    private static TaskResponse toTaskResponse(IndustryMentorTask t, Map<Long, IndustryMentorProfile> profiles) {
        User im = t.getIndustryMentor();
        IndustryMentorProfile imp = profiles.get(im.getId());
        User st = t.getStudent();
        StudentProfile sp = st.getStudentProfile();
        StudentAccount sa = st.getStudentAccount();
        String sName = sp != null && blankToNull(sp.getStudentName()) != null
                ? sp.getStudentName()
                : (sa != null ? sa.getStudentName() : st.getEmail());
        String sUid = sp != null && blankToNull(sp.getUid()) != null ? sp.getUid() : (sa != null ? sa.getUid() : null);
        return new TaskResponse(
                t.getId(),
                im.getId(),
                imp != null && blankToNull(imp.getName()) != null ? imp.getName() : im.getEmail(),
                im.getEmail(),
                imp != null ? imp.getCompanyName() : null,
                st.getId(),
                sName,
                sUid,
                st.getEmail(),
                t.getAcademicSessionId(),
                t.getTitle(),
                t.getDescription(),
                t.getDueDate(),
                t.getPriority(),
                t.getStatus(),
                t.getProgressNotes(),
                t.getCreatedAt(),
                t.getUpdatedAt()
        );
    }

    private List<FeedbackResponse> toFeedbackResponses(List<IndustryMentorFeedback> rows, Long viewerUserId) {
        if (rows.isEmpty()) return List.of();
        Map<Long, IndustryMentorProfile> profiles = mentorProfileMap();
        List<Long> ids = rows.stream().map(IndustryMentorFeedback::getId).toList();

        List<IndustryMentorFeedbackAcknowledgement> allAcks = acknowledgements != null
                ? acknowledgements.findAllByFeedbackIdInOrderByAcknowledgedAtAsc(ids)
                : List.of();
        List<IndustryMentorFeedbackReply> allReplies = repliesRepo != null
                ? repliesRepo.findAllByFeedbackIdInOrderByRepliedAtAsc(ids)
                : List.of();

        Set<Long> participantIds = new HashSet<>();
        allAcks.forEach(a -> participantIds.add(a.getAcknowledgedByUserId()));
        allReplies.forEach(r -> participantIds.add(r.getRepliedByUserId()));

        Map<Long, String> participantNames = new HashMap<>();
        Map<Long, String> participantRoles = new HashMap<>();
        if (!participantIds.isEmpty()) {
            if (facultyProfiles != null) {
                for (MentorProfile mp : facultyProfiles.findAllByUserIdIn(participantIds)) {
                    if (mp.getUser() != null) {
                        participantNames.put(mp.getUser().getId(), mp.getName());
                    }
                }
            }
            if (users != null) {
                for (User u : users.findAllById(participantIds)) {
                    participantRoles.put(u.getId(), u.getRole().name());
                    participantNames.putIfAbsent(u.getId(),
                            u.getRole() == Role.ADMIN ? "III Cell Incharge" : u.getEmail());
                }
            }
        }

        Map<Long, Instant> ackByFeedbackId = new HashMap<>();
        Map<Long, List<FeedbackAcknowledgementItem>> ackListMap = new HashMap<>();
        for (IndustryMentorFeedbackAcknowledgement ack : allAcks) {
            if (viewerUserId != null && viewerUserId.equals(ack.getAcknowledgedByUserId())) {
                ackByFeedbackId.put(ack.getFeedbackId(), ack.getAcknowledgedAt());
            }
            String name = participantNames.getOrDefault(ack.getAcknowledgedByUserId(), "Staff");
            String role = participantRoles.getOrDefault(ack.getAcknowledgedByUserId(), "");
            ackListMap.computeIfAbsent(ack.getFeedbackId(), k -> new ArrayList<>())
                    .add(new FeedbackAcknowledgementItem(
                            ack.getAcknowledgedByUserId(),
                            name,
                            role,
                            ack.getAcknowledgedAt()
                    ));
        }

        Map<String, String> companyByStudentAndInternship = new HashMap<>();
        if (internshipDetails != null) {
            Set<Long> studentIds = new HashSet<>();
            rows.forEach(r -> studentIds.add(r.getStudent().getId()));
            for (InternshipDetails d : internshipDetails.findAllByOnboardingStudentIdIn(studentIds)) {
                if (d.getOnboarding() != null && d.getOnboarding().getStudent() != null
                        && blankToNull(d.getCompanyName()) != null) {
                    String key = d.getOnboarding().getStudent().getId() + ":" + d.getOnboarding().getInternshipNumber();
                    companyByStudentAndInternship.putIfAbsent(key, d.getCompanyName().trim());
                }
            }
        }

        Map<Long, List<FeedbackReplyItem>> replyMap = new HashMap<>();
        for (IndustryMentorFeedbackReply r : allReplies) {
            String label = participantNames.getOrDefault(r.getRepliedByUserId(), r.getRepliedByRole());
            replyMap.computeIfAbsent(r.getFeedbackId(), k -> new ArrayList<>())
                    .add(new FeedbackReplyItem(
                            r.getId(),
                            r.getRepliedByUserId(),
                            label,
                            r.getRepliedByRole(),
                            r.getReplyText(),
                            r.getRepliedAt()
                    ));
        }

        return rows.stream()
                .map(f -> toFeedbackResponse(
                        f,
                        profiles,
                        companyByStudentAndInternship.get(f.getStudent().getId() + ":" + f.getInternshipNumber()),
                        ackByFeedbackId.get(f.getId()),
                        replyMap.getOrDefault(f.getId(), List.of()),
                        ackListMap.getOrDefault(f.getId(), List.of())))
                .toList();
    }

    private static FeedbackResponse toFeedbackResponse(
            IndustryMentorFeedback f,
            Map<Long, IndustryMentorProfile> profiles,
            String studentInternshipCompany,
            Instant acknowledgedAt,
            List<FeedbackReplyItem> replies,
            List<FeedbackAcknowledgementItem> ackItems) {
        User im = f.getIndustryMentor();
        IndustryMentorProfile imp = profiles.get(im.getId());
        User st = f.getStudent();
        StudentProfile sp = st.getStudentProfile();
        StudentAccount sa = st.getStudentAccount();
        String sName = sp != null && blankToNull(sp.getStudentName()) != null
                ? sp.getStudentName()
                : (sa != null ? sa.getStudentName() : st.getEmail());
        String sUid = sp != null && blankToNull(sp.getUid()) != null ? sp.getUid() : (sa != null ? sa.getUid() : null);
        String imCompany = imp != null ? imp.getCompanyName() : null;
        String resolvedCompany = blankToNull(studentInternshipCompany) != null ? studentInternshipCompany : imCompany;
        return new FeedbackResponse(
                f.getId(),
                im.getId(),
                imp != null && blankToNull(imp.getName()) != null ? imp.getName() : im.getEmail(),
                im.getEmail(),
                imCompany,
                st.getId(),
                sName,
                sUid,
                st.getEmail(),
                resolvedCompany,
                f.getAcademicSessionId(),
                f.getInternshipNumber(),
                f.getRating(),
                f.getFeedbackText(),
                f.getStrengths(),
                f.getAreasForImprovement(),
                f.getCreatedAt(),
                acknowledgedAt != null,
                acknowledgedAt,
                replies,
                ackItems
        );
    }

    private static void requireRole(UserPrincipal principal, Role role) {
        if (principal == null || !principal.active() || !role.name().equals(principal.role())) {
            throw new AccessDeniedException("Access denied");
        }
    }

    private static String blankToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
