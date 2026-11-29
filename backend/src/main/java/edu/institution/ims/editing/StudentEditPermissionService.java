package edu.institution.ims.editing;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.institution.ims.mentor.MentorStudentAssignment;
import edu.institution.ims.mentor.MentorStudentAssignmentRepository;
import edu.institution.ims.security.UserPrincipal;
import edu.institution.ims.user.Role;
import edu.institution.ims.user.WorkflowUserLocks;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentEditPermissionService {
    public record Authorization(boolean required, Long permissionId, Long studentId, EditPermissionScope scope) {
        static Authorization unrestricted(Long studentId, EditPermissionScope scope) {
            return new Authorization(false, null, studentId, scope);
        }
    }
    private record Row(Long id, Long assignmentId, String status, Instant expiresAt) {}

    private final JdbcTemplate jdbc;
    private final MentorStudentAssignmentRepository assignments;
    private final Clock clock;
    private final ObjectMapper json;

    public StudentEditPermissionService(JdbcTemplate jdbc, MentorStudentAssignmentRepository assignments,
            Clock clock, ObjectMapper json) {
        this.jdbc = jdbc; this.assignments = assignments; this.clock = clock; this.json = json;
    }

    /** Caller holds the workflow student lock for the remainder of its transaction. */
    public Authorization authorizeUpdate(Long studentId, EditPermissionScope scope) {
        if (scope != EditPermissionScope.INTERNSHIP_DETAILS || !isDetailsLocked(studentId)) {
            return Authorization.unrestricted(studentId, scope);
        }
        Row row = locked(studentId, scope);
        Instant now = clock.instant();
        if (row == null || !"ACTIVE".equals(row.status()) || !row.expiresAt().isAfter(now)) {
            throw new EditPermissionException(HttpStatus.FORBIDDEN, "EDIT_PERMISSION_REQUIRED",
                    "Internship details are locked. Permission from your assigned mentor is required to make changes.");
        }
        return new Authorization(true, row.id(), studentId, scope);
    }

    public boolean isDetailsLocked(Long studentId) {
        Integer count = jdbc.queryForObject(
                "select count(*) from internship_details i "
                + "join internship_onboarding o on o.id=i.onboarding_id "
                + "where o.student_user_id=? and i.deleted_at is null and "
                + "(o.workflow_status='INTERNSHIP_DETAILS_COMPLETE' or i.company_name is not null)",
                Integer.class, studentId);
        return count != null && count > 0;
    }

    @Transactional
    public void requestPermission(UserPrincipal principal, EditPermissionScope scope) {
        requireStudent(principal);
        Long studentId = principal.id();
        if (!isDetailsLocked(studentId)) return;
        List<Long> mentorIds = jdbc.queryForList(
                "select distinct mentor_user_id from mentor_student_assignments where student_user_id=? and active=true",
                Long.class, studentId);
        String studentName = jdbc.query(
                "select coalesce(p.student_name, u.email) from users u left join student_profiles p on p.user_id=u.id where u.id=?",
                rs -> rs.next() ? rs.getString(1) : "Student", studentId);
        Instant now = clock.instant();
        for (Long mentorId : mentorIds) {
            jdbc.update("insert into mentor_notifications(mentor_user_id, student_user_id, notification_type, title, message, action_url, created_at, event_key) "
                    + "values (?, ?, 'STUDENT_EDIT_PERMISSION_REQUEST', 'Edit Permission Requested', "
                    + "?, ?, ?, ?) on conflict (mentor_user_id, event_key) do update set created_at=excluded.created_at, read_at=null",
                    mentorId, studentId,
                    studentName + " requested permission to edit internship details.",
                    "/mentor/students/" + studentId,
                    java.sql.Timestamp.from(now),
                    "edit_perm_req_" + studentId + "_" + (now.toEpochMilli() / 3600000));
        }
    }

    public void consume(Authorization authorization, Object before, Object after) {
        if (!authorization.required()) return;
        Instant now = clock.instant();
        int changed = jdbc.update("update student_edit_permissions set status='CONSUMED',consumed_at=? "
                + "where id=? and status='ACTIVE' and expires_at>?", java.sql.Timestamp.from(now), authorization.permissionId(), java.sql.Timestamp.from(now));
        if (changed != 1) throw new EditPermissionException(HttpStatus.CONFLICT, "EDIT_PERMISSION_NO_LONGER_AVAILABLE",
                "Edit access was already used, revoked, or expired. Refresh and ask your mentor for new access.");
        audit(authorization.permissionId(), authorization.studentId(), authorization.scope(), "CONSUMED",
                authorization.studentId(), now, value(before), value(after));
    }

    @Transactional(readOnly = true)
    public List<EditPermissionResponse> forStudent(UserPrincipal principal) {
        requireStudent(principal);
        return responses(principal.id());
    }

    @Transactional(readOnly = true)
    public List<EditPermissionResponse> forMentor(Long studentId, UserPrincipal principal) {
        assigned(studentId, principal, false);
        return responses(studentId);
    }

    @Transactional
    public List<EditPermissionResponse> setForMentor(Long studentId, EditPermissionRequest request,
            UserPrincipal principal) {
        requireMentor(principal);
        if (request.scope() != EditPermissionScope.INTERNSHIP_DETAILS)
            throw new EditPermissionException(HttpStatus.BAD_REQUEST, "INVALID_EDIT_PERMISSION_SCOPE",
                    "Student profiles are always editable by their owner");
        if (!WorkflowUserLocks.student(jdbc, studentId, true)) throw forbidden();
        MentorStudentAssignment assignment = assigned(studentId, principal, true);
        if (!isDetailsLocked(studentId)) throw new EditPermissionException(HttpStatus.CONFLICT,
                "DETAILS_NOT_LOCKED", "Student has not yet completed and saved their internship details");
        Row row = locked(studentId, request.scope());
        Instant now = clock.instant();
        if (request.enabled()) {
            Instant expires = now.plus(Duration.ofHours(24));
            Long permissionId;
            if (row == null) {
                jdbc.update("insert into student_edit_permissions "
                        + "(student_user_id,scope,assignment_id,granted_by,granted_at,expires_at,status) "
                        + "values (?,?,?,?,?,?,'ACTIVE')", studentId,
                        request.scope().name(), assignment.getId(), principal.id(), java.sql.Timestamp.from(now), java.sql.Timestamp.from(expires));
                permissionId = locked(studentId, request.scope()).id();
            } else {
                permissionId = row.id();
                jdbc.update("update student_edit_permissions set assignment_id=?,granted_by=?,granted_at=?,"
                        + "expires_at=?,status='ACTIVE',consumed_at=null,revoked_at=null where id=?",
                        assignment.getId(), principal.id(), java.sql.Timestamp.from(now), java.sql.Timestamp.from(expires), permissionId);
            }
            audit(permissionId, studentId, request.scope(), "GRANTED", principal.id(), now, null, null);
            // Notify student
            jdbc.update("insert into student_notifications(student_user_id, event_key, notification_type, title, message, action_url, created_at) "
                    + "values (?, ?, 'EDIT_PERMISSION_GRANTED', 'Edit Access Granted', "
                    + "'Your faculty mentor granted you one-time access to edit your internship details (valid for 24 hours).', "
                    + "'/student/internship/details', ?) on conflict (student_user_id, event_key) do update set created_at=excluded.created_at, read_at=null",
                    studentId, "edit_perm_granted_" + studentId + "_" + (now.toEpochMilli() / 60000), java.sql.Timestamp.from(now));
        } else if (row != null && "ACTIVE".equals(row.status())) {
            jdbc.update("update student_edit_permissions set status='REVOKED',revoked_at=? where id=?", java.sql.Timestamp.from(now), row.id());
            audit(row.id(), studentId, request.scope(), "REVOKED", principal.id(), now, null, null);
        }
        return responses(studentId);
    }

    private List<EditPermissionResponse> responses(Long studentId) {
        boolean locked = isDetailsLocked(studentId);
        return List.of(response(studentId, EditPermissionScope.INTERNSHIP_DETAILS, locked));
    }

    private EditPermissionResponse response(Long studentId, EditPermissionScope scope, boolean detailsLocked) {
        if (!detailsLocked) {
            return new EditPermissionResponse(scope, false, true, "NOT_REQUIRED", null);
        }
        Row row = find(studentId, scope);
        Instant now = clock.instant();
        if (row != null && "ACTIVE".equals(row.status()) && row.expiresAt().isAfter(now)) {
            return new EditPermissionResponse(scope, true, true, "ACTIVE", row.expiresAt());
        }
        String status = "LOCKED";
        if (row != null) {
            if ("ACTIVE".equals(row.status()) && !row.expiresAt().isAfter(now)) {
                status = "EXPIRED";
            } else {
                status = row.status();
            }
        }
        return new EditPermissionResponse(scope, true, false, status, row == null ? null : row.expiresAt());
    }

    private Row find(Long studentId, EditPermissionScope scope) {
        List<Row> rows = jdbc.query("select id,assignment_id,status,expires_at from student_edit_permissions "
                + "where student_user_id=? and scope=?", (rs, n) -> new Row(rs.getLong(1),
                        rs.getLong(2), rs.getString(3), rs.getObject(4, java.time.OffsetDateTime.class).toInstant()),
                studentId, scope.name());
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Row locked(Long studentId, EditPermissionScope scope) {
        List<Row> rows = jdbc.query("select id,assignment_id,status,expires_at from student_edit_permissions "
                + "where student_user_id=? and scope=? for update", (rs, n) -> new Row(rs.getLong(1),
                        rs.getLong(2), rs.getString(3), rs.getObject(4, java.time.OffsetDateTime.class).toInstant()),
                studentId, scope.name());
        return rows.isEmpty() ? null : rows.get(0);
    }

    private boolean currentAssignment(Long assignmentId, Long studentId) {
        Integer count = jdbc.queryForObject("select count(*) from mentor_student_assignments where id=? "
                + "and student_user_id=? and active=true", Integer.class, assignmentId, studentId);
        return count != null && count == 1;
    }

    private MentorStudentAssignment assigned(Long studentId, UserPrincipal principal, boolean locked) {
        requireMentor(principal);
        return (locked ? assignments.findByStudentIdAndActiveTrueForLateAttendanceUpdate(studentId)
                : assignments.findByStudentIdAndActiveTrue(studentId))
                .filter(a -> a.getMentor().getId().equals(principal.id()) && a.getMentor().isActive())
                .orElseThrow(StudentEditPermissionService::forbidden);
    }

    private void audit(Long permissionId, Long studentId, EditPermissionScope scope, String event,
            Long actor, Instant at, String before, String after) {
        jdbc.update("insert into student_edit_permission_audit(permission_id,student_user_id,scope,event_type,"
                + "actor_user_id,occurred_at,before_value,after_value) values (?,?,?,?,?,?,?,?)",
                permissionId, studentId, scope.name(), event, actor, java.sql.Timestamp.from(at), before, after);
    }

    private String value(Object value) {
        if (value == null) return null;
        try { return json.writeValueAsString(value); }
        catch (Exception e) { return String.valueOf(value); }
    }

    private static void requireStudent(UserPrincipal principal) {
        if (principal == null || !principal.active() || !Role.STUDENT.name().equals(principal.role())) throw forbidden();
    }
    private static void requireMentor(UserPrincipal principal) {
        if (principal == null || !principal.active() || !Role.MENTOR.name().equals(principal.role())) throw forbidden();
    }
    private static EditPermissionException forbidden() {
        return new EditPermissionException(HttpStatus.FORBIDDEN, "STUDENT_NOT_ASSIGNED",
                "This student is not assigned to the authenticated mentor");
    }
}
