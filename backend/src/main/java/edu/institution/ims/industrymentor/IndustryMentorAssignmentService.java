package edu.institution.ims.industrymentor;

import edu.institution.ims.academicsession.AcademicSessionService;
import edu.institution.ims.mentor.AssignStudentsRequest;
import edu.institution.ims.mentor.AssignmentStudentResponse;
import edu.institution.ims.mentor.MentorAssignmentException;
import edu.institution.ims.security.UserPrincipal;
import edu.institution.ims.studentprofile.ProfileStatus;
import edu.institution.ims.studentprofile.StudentProfile;
import edu.institution.ims.studentprofile.StudentProfileService;
import edu.institution.ims.user.Role;
import edu.institution.ims.user.StudentAccount;
import edu.institution.ims.user.User;
import edu.institution.ims.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class IndustryMentorAssignmentService {
    private final UserRepository users;
    private final IndustryMentorProfileRepository mentors;
    private final IndustryMentorStudentAssignmentRepository assignments;
    private final IndustryMentorAccountService mentorAccounts;

    @Autowired(required = false)
    private AcademicSessionService sessions;

    public IndustryMentorAssignmentService(
            UserRepository users,
            IndustryMentorProfileRepository mentors,
            IndustryMentorStudentAssignmentRepository assignments,
            IndustryMentorAccountService mentorAccounts) {
        this.users = users;
        this.mentors = mentors;
        this.assignments = assignments;
        this.mentorAccounts = mentorAccounts;
    }

    @Transactional(readOnly = true)
    public IndustryMentorAssignmentWorkspaceResponse workspace(Long mentorUserId) {
        return workspace(mentorUserId, null);
    }

    @Transactional(readOnly = true)
    public IndustryMentorAssignmentWorkspaceResponse workspace(Long mentorUserId, Long sessionId) {
        IndustryMentorProfile mentor = requireMentor(mentorUserId);
        Long targetSession = sessionId != null
                ? sessionId
                : (mentor.getUser().getAcademicSessionId() != null
                        ? mentor.getUser().getAcademicSessionId()
                        : (sessions != null ? sessions.activeId() : null));

        List<User> students = users.findAllByRoleOrderByEmailAsc(Role.STUDENT).stream()
                .filter(User::isActive)
                .filter(s -> targetSession == null || Objects.equals(s.getAcademicSessionId(), targetSession))
                .toList();

        List<IndustryMentorStudentAssignment> activeAssignments = assignments.findAllByActiveTrue().stream()
                .filter(a -> a.getStudent().isActive())
                .filter(a -> targetSession == null || Objects.equals(a.getStudent().getAcademicSessionId(), targetSession))
                .toList();

        Map<Long, IndustryMentorStudentAssignment> byStudent = activeAssignments.stream()
                .collect(Collectors.toMap(a -> a.getStudent().getId(), Function.identity()));
        Map<Long, String> mentorNames = mentors.findAllByOrderByIdDesc().stream()
                .collect(Collectors.toMap(
                        p -> p.getUser().getId(),
                        p -> p.getName() != null ? p.getName() : p.getUser().getEmail(),
                        (a, b) -> a));

        List<AssignmentStudentResponse> assigned = new ArrayList<>();
        List<AssignmentStudentResponse> available = new ArrayList<>();
        for (User student : students) {
            IndustryMentorStudentAssignment current = byStudent.get(student.getId());
            AssignmentStudentResponse response = studentResponse(student, current, mentorNames);
            if (current != null && current.getIndustryMentor().getId().equals(mentorUserId)) {
                assigned.add(response);
            } else if (current == null) {
                available.add(response);
            }
        }
        long assignedCount = activeAssignments.size();
        return new IndustryMentorAssignmentWorkspaceResponse(
                mentorAccounts.toResponse(mentor),
                assigned,
                available,
                students.size(),
                assignedCount,
                students.size() - assignedCount
        );
    }

    @Transactional
    public IndustryMentorAssignmentWorkspaceResponse assign(
            Long mentorUserId,
            AssignStudentsRequest request,
            UserPrincipal principal) {
        User account = users.findByIdForPasswordUpdate(mentorUserId)
                .filter(user -> user.getRole() == Role.INDUSTRY_MENTOR)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "INDUSTRY_MENTOR_NOT_FOUND", "Industry mentor was not found"));
        if (!account.isActive()) {
            throw error(HttpStatus.CONFLICT, "INDUSTRY_MENTOR_ACCOUNT_INACTIVE",
                    "Students cannot be assigned to a deactivated industry mentor account");
        }
        IndustryMentorProfile mentorProfile = requireMentor(mentorUserId);
        User admin = requireRole(principal.id(), Role.ADMIN, "Assignment owner is not an ADMIN");

        List<Long> requestedIds = request.studentUserIds();
        LinkedHashSet<Long> uniqueIds = new LinkedHashSet<>(requestedIds);
        if (uniqueIds.size() != requestedIds.size()) {
            throw error(HttpStatus.BAD_REQUEST, "DUPLICATE_STUDENT_IDS", "Student IDs must not be repeated");
        }

        List<User> students = users.findAllByIdForAssignmentUpdate(uniqueIds);
        if (students.size() != uniqueIds.size()) {
            throw error(HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND", "One or more students were not found");
        }
        if (students.stream().anyMatch(user -> user.getRole() != Role.STUDENT)) {
            throw error(HttpStatus.BAD_REQUEST, "INVALID_STUDENT_ROLE", "Only STUDENT users may be assigned to an industry mentor");
        }
        if (students.stream().anyMatch(user -> !user.isActive())) {
            throw error(HttpStatus.CONFLICT, "STUDENT_ACCOUNT_INACTIVE",
                    "Deactivated students cannot receive new industry mentor assignments");
        }
        Long mentorSession = account.getAcademicSessionId();
        if (mentorSession != null && students.stream().anyMatch(s -> !Objects.equals(s.getAcademicSessionId(), mentorSession))) {
            throw error(HttpStatus.CONFLICT, "SESSION_MISMATCH",
                    "Students from a different academic session cannot be assigned to this industry mentor");
        }

        List<User> toAssign = new ArrayList<>();
        for (User student : students) {
            IndustryMentorStudentAssignment current = assignments.findByStudentIdAndActiveTrue(student.getId()).orElse(null);
            if (current != null && current.getIndustryMentor().getId().equals(mentorUserId)) continue;
            if (current != null) {
                throw error(HttpStatus.CONFLICT, "STUDENT_ALREADY_ASSIGNED",
                        "One or more students are already assigned to another active industry mentor. Remove that assignment before assigning them here.");
            }
            toAssign.add(student);
        }

        Instant now = Instant.now();
        User mentor = mentorProfile.getUser();
        assignments.saveAll(toAssign.stream()
                .map(student -> new IndustryMentorStudentAssignment(mentor, student, admin, now))
                .toList());
        assignments.flush();
        return workspace(mentorUserId);
    }

    @Transactional
    public IndustryMentorAssignmentWorkspaceResponse remove(
            Long mentorUserId,
            Long studentUserId,
            UserPrincipal principal) {
        requireMentor(mentorUserId);
        requireRole(principal.id(), Role.ADMIN, "Assignment owner is not an ADMIN");
        List<User> locked = users.findAllByIdForAssignmentUpdate(List.of(studentUserId));
        if (locked.isEmpty() || locked.get(0).getRole() != Role.STUDENT) {
            throw error(HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND", "Student was not found");
        }
        IndustryMentorStudentAssignment current = assignments.findByStudentIdAndActiveTrue(studentUserId)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "ACTIVE_ASSIGNMENT_NOT_FOUND",
                        "Student is not assigned to this industry mentor"));
        if (!current.getIndustryMentor().getId().equals(mentorUserId)) {
            throw error(HttpStatus.CONFLICT, "ASSIGNMENT_MENTOR_MISMATCH",
                    "Student is assigned to a different industry mentor");
        }
        current.end(Instant.now());
        assignments.flush();
        return workspace(mentorUserId);
    }

    @Transactional(readOnly = true)
    public List<AssignmentStudentResponse> assignedTo(UserPrincipal principal) {
        requireMentor(principal.id());
        return assignments.findAllByIndustryMentorIdAndActiveTrueOrderByStudentEmailAsc(principal.id()).stream()
                .filter(assignment -> assignment.getStudent().isActive())
                .map(assignment -> studentResponse(assignment.getStudent(), assignment, Map.of()))
                .toList();
    }

    private IndustryMentorProfile requireMentor(Long userId) {
        User user = requireRole(userId, Role.INDUSTRY_MENTOR, "Industry mentor was not found");
        return mentors.findByUserId(user.getId())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "INDUSTRY_MENTOR_NOT_FOUND", "Industry mentor was not found"));
    }

    private User requireRole(Long userId, Role role, String message) {
        return users.findById(userId).filter(user -> user.getRole() == role)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, role.name() + "_NOT_FOUND", message));
    }

    private static AssignmentStudentResponse studentResponse(
            User student,
            IndustryMentorStudentAssignment current,
            Map<Long, String> mentorNames) {
        StudentProfile profile = student.getStudentProfile();
        StudentAccount account = student.getStudentAccount();
        Long mentorId = current == null ? null : current.getIndustryMentor().getId();
        return new AssignmentStudentResponse(
                student.getId(),
                profile == null ? (account == null ? null : account.getStudentName()) : profile.getStudentName(),
                profile == null ? (account == null ? null : account.getUid()) : profile.getUid(),
                profile == null || profile.getBranch() == null ? null : profile.getBranch().name(),
                profile == null || profile.getBranch() == null ? null : profile.getBranch().getLabel(),
                profile != null && profile.getSemester() != null ? profile.getSemester() : (account == null ? null : account.getSemester()),
                StudentProfileService.isComplete(profile) ? ProfileStatus.COMPLETE : ProfileStatus.INCOMPLETE,
                mentorId,
                mentorId == null ? null : mentorNames.get(mentorId)
        );
    }

    private static MentorAssignmentException error(HttpStatus status, String code, String message) {
        return new MentorAssignmentException(status, code, message);
    }
}
