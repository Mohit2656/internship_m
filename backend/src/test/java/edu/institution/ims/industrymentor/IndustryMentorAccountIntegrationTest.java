package edu.institution.ims.industrymentor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.institution.ims.auth.LoginRequest;
import edu.institution.ims.mentor.MentorStudentAssignment;
import edu.institution.ims.mentor.MentorStudentAssignmentRepository;
import edu.institution.ims.studentprofile.Branch;
import edu.institution.ims.studentprofile.StudentProfile;
import edu.institution.ims.studentprofile.StudentProfileRepository;
import edu.institution.ims.user.Role;
import edu.institution.ims.user.User;
import edu.institution.ims.user.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IndustryMentorAccountIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository users;
    @Autowired StudentProfileRepository studentProfiles;
    @Autowired MentorStudentAssignmentRepository facultyAssignments;
    @Autowired PasswordEncoder encoder;

    Long session1Id;
    Long session2Id;
    Cookie adminCookie;
    Cookie mentorCookie;
    Cookie studentCookie;

    @BeforeEach
    void setup() throws Exception {
        jdbc.execute("SET REFERENTIAL_INTEGRITY FALSE");
        for (String table : List.of(
                "student_notifications", "mentor_notifications",
                "industry_mentor_direct_messages",
                "industry_mentor_feedback_replies", "industry_mentor_feedback_acknowledgements",
                "industry_mentor_tasks", "industry_mentor_feedback",
                "industry_mentor_student_assignments",
                "industry_mentor_profiles", "mentor_student_assignments", "mentor_profiles",
                "student_profiles", "student_accounts", "users",
                "academic_session_settings", "academic_sessions"
        )) {
            jdbc.execute("DELETE FROM " + table);
        }
        jdbc.execute("SET REFERENTIAL_INTEGRITY TRUE");

        session1Id = insertSession("2026-2027", LocalDate.of(2026, 7, 1), LocalDate.of(2027, 6, 30), true);
        session2Id = insertSession("2027-2028", LocalDate.of(2027, 7, 1), LocalDate.of(2028, 6, 30), false);

        users.saveAndFlush(new User("admin.im@college.edu", encoder.encode("AdminPass!123"), Role.ADMIN, true));
        users.saveAndFlush(new User("faculty.im@college.edu", encoder.encode("MentorPass!123"), Role.MENTOR, true));
        User stu = new User("student.im@college.edu", encoder.encode("StudentPass!123"), Role.STUDENT, true);
        stu.assignAcademicSession(session1Id);
        users.saveAndFlush(stu);

        adminCookie = login("admin.im@college.edu", "AdminPass!123", Role.ADMIN);
        mentorCookie = login("faculty.im@college.edu", "MentorPass!123", Role.MENTOR);
        studentCookie = login("student.im@college.edu", "StudentPass!123", Role.STUDENT);
    }

    @Test
    void createLoginLogoutDashboardAndRbac() throws Exception {
        // Admin creates Industry Mentor with email & password only
        String createdJson = mvc.perform(post("/api/v1/admin/industry-mentor-accounts")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "email", "lead@acme.com",
                                "password", "IndustryPass!123"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("lead@acme.com"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.mustChangePassword").value(false))
                .andExpect(jsonPath("$.academicSessionId").value(session1Id))
                .andReturn().getResponse().getContentAsString();
        Long imUserId = json.readTree(createdJson).get("userId").asLong();

        // Duplicate email rejected
        mvc.perform(post("/api/v1/admin/industry-mentor-accounts")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "email", "lead@acme.com",
                                "password", "AnotherPass!123"
                        ))))
                .andExpect(status().isConflict());

        // Login with wrong role fails
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new LoginRequest("lead@acme.com", "IndustryPass!123", Role.MENTOR))))
                .andExpect(status().isForbidden());

        // Login as INDUSTRY_MENTOR succeeds
        var loginRes = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new LoginRequest("lead@acme.com", "IndustryPass!123", Role.INDUSTRY_MENTOR))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("INDUSTRY_MENTOR"))
                .andExpect(jsonPath("$.roleLabel").value("Industry Mentor"))
                .andExpect(jsonPath("$.mustChangePassword").value(false))
                .andReturn();
        Cookie imCookie = loginRes.getResponse().getCookie("ims_auth");
        assertThat(imCookie).isNotNull();

        // Dashboard accessible to INDUSTRY_MENTOR
        mvc.perform(get("/api/v1/industry-mentor/dashboard").cookie(imCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(imUserId))
                .andExpect(jsonPath("$.email").value("lead@acme.com"));

        // RBAC: INDUSTRY_MENTOR blocked from admin, mentor, student endpoints
        mvc.perform(get("/api/v1/admin/industry-mentor-accounts").cookie(imCookie)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/mentor/attendance/today").cookie(imCookie)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/student/opportunities").cookie(imCookie)).andExpect(status().isForbidden());

        // RBAC: Student & Faculty Mentor blocked from industry-mentor dashboard
        mvc.perform(get("/api/v1/industry-mentor/dashboard").cookie(studentCookie)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/industry-mentor/dashboard").cookie(mentorCookie)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/admin/industry-mentor-accounts")
                        .cookie(studentCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"x@y.com\",\"password\":\"Password!123\"}"))
                .andExpect(status().isForbidden());

        // Logout clears cookie
        var logoutRes = mvc.perform(post("/api/v1/auth/logout").cookie(imCookie))
                .andExpect(status().isNoContent())
                .andReturn();
        Cookie cleared = logoutRes.getResponse().getCookie("ims_auth");
        assertThat(cleared).isNotNull();
        assertThat(cleared.getMaxAge()).isZero();
        mvc.perform(get("/api/v1/industry-mentor/dashboard")).andExpect(status().isUnauthorized());
    }

    @Test
    void passwordResetAndForcedPasswordChangeFlow() throws Exception {
        String createdJson = mvc.perform(post("/api/v1/admin/industry-mentor-accounts")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "email", "reset.im@acme.com",
                                "password", "InitialPass!123",
                                "name", "Alex Rivera",
                                "companyName", "Acme Corp"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long imUserId = json.readTree(createdJson).get("userId").asLong();

        // Admin resets Industry Mentor password
        String resetJson = mvc.perform(post("/api/v1/admin/users/" + imUserId + "/reset-password")
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(true))
                .andReturn().getResponse().getContentAsString();
        String tempPassword = json.readTree(resetJson).get("temporaryPassword").asText();

        // Login with temporary password
        Cookie tempCookie = login("reset.im@acme.com", tempPassword, Role.INDUSTRY_MENTOR);

        // Blocked from dashboard until password is changed
        mvc.perform(get("/api/v1/industry-mentor/dashboard").cookie(tempCookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));

        // Change password
        var changeRes = mvc.perform(post("/api/v1/auth/change-password")
                        .cookie(tempCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "newPassword", "NewStrongPass!456",
                                "confirmPassword", "NewStrongPass!456"
                        ))))
                .andExpect(status().isNoContent())
                .andReturn();
        Cookie freshCookie = changeRes.getResponse().getCookie("ims_auth");

        // Dashboard now succeeds
        mvc.perform(get("/api/v1/industry-mentor/dashboard").cookie(freshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alex Rivera"))
                .andExpect(jsonPath("$.companyName").value("Acme Corp"));
    }

    @Test
    void academicSessionIsolationAndDeactivation() throws Exception {
        // Create Industry Mentor in Session 1 (active)
        String s1Json = mvc.perform(post("/api/v1/admin/industry-mentor-accounts")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"s1.im@corp.com\",\"password\":\"Session1Pass!1\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long s1UserId = json.readTree(s1Json).get("userId").asLong();

        // Switch active session to Session 2 and create Industry Mentor in Session 2
        jdbc.update("UPDATE academic_session_settings SET active_session_id = ? WHERE id = 1", session2Id);
        mvc.perform(post("/api/v1/admin/industry-mentor-accounts")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"s2.im@corp.com\",\"password\":\"Session2Pass!1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.academicSessionId").value(session2Id));

        // Session 1 list returns only s1.im@corp.com
        mvc.perform(get("/api/v1/admin/industry-mentor-accounts")
                        .param("academicSessionId", String.valueOf(session1Id))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("s1.im@corp.com"));

        // Session 2 list returns only s2.im@corp.com
        mvc.perform(get("/api/v1/admin/industry-mentor-accounts")
                        .param("academicSessionId", String.valueOf(session2Id))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("s2.im@corp.com"));

        // Deactivate s1.im@corp.com -> login is blocked and removed from active list
        mvc.perform(delete("/api/v1/admin/industry-mentor-accounts/" + s1UserId)
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new LoginRequest("s1.im@corp.com", "Session1Pass!1", Role.INDUSTRY_MENTOR))))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/admin/industry-mentor-accounts")
                        .param("academicSessionId", String.valueOf(session1Id))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void assignAndRemoveStudentsWithSessionIsolationAndRbac() throws Exception {
        // Create two Industry Mentors in Session 1 and a Student in Session 1 + Session 2
        String im1Json = mvc.perform(post("/api/v1/admin/industry-mentor-accounts")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"im1@acme.com\",\"password\":\"IndustryPass!1\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long im1Id = json.readTree(im1Json).get("userId").asLong();

        String im2Json = mvc.perform(post("/api/v1/admin/industry-mentor-accounts")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"im2@beta.com\",\"password\":\"IndustryPass!2\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long im2Id = json.readTree(im2Json).get("userId").asLong();

        Long s1StudentId = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, "student.im@college.edu");
        User s2Student = new User("student.s2@college.edu", encoder.encode("StudentPass!123"), Role.STUDENT, true);
        s2Student.assignAcademicSession(session2Id);
        s2Student = users.saveAndFlush(s2Student);

        // Workspace shows only Session-1 student as available
        mvc.perform(get("/api/v1/admin/industry-mentors/" + im1Id + "/students")
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(1))
                .andExpect(jsonPath("$.availableStudents.length()").value(1))
                .andExpect(jsonPath("$.availableStudents[0].userId").value(s1StudentId));

        // Assign Session-1 student to IM1
        mvc.perform(post("/api/v1/admin/industry-mentors/" + im1Id + "/students")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("studentUserIds", List.of(s1StudentId)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mentor.assignedStudentCount").value(1))
                .andExpect(jsonPath("$.assignedStudents.length()").value(1))
                .andExpect(jsonPath("$.availableStudents.length()").value(0));

        // Duplicate assignment to IM2 must be rejected with 409 Conflict
        mvc.perform(post("/api/v1/admin/industry-mentors/" + im2Id + "/students")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("studentUserIds", List.of(s1StudentId)))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STUDENT_ALREADY_ASSIGNED"));

        // Assigning Session-2 student to Session-1 IM1 must be rejected with 409 SESSION_MISMATCH
        mvc.perform(post("/api/v1/admin/industry-mentors/" + im1Id + "/students")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("studentUserIds", List.of(s2Student.getId())))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SESSION_MISMATCH"));

        // IM1 sees assigned student via /api/v1/industry-mentor/students
        Cookie im1Cookie = login("im1@acme.com", "IndustryPass!1", Role.INDUSTRY_MENTOR);
        mvc.perform(get("/api/v1/industry-mentor/students").cookie(im1Cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].userId").value(s1StudentId));

        // Non-ADMIN roles cannot call admin assignment endpoints
        mvc.perform(get("/api/v1/admin/industry-mentors/" + im1Id + "/students").cookie(im1Cookie))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/industry-mentors/" + im1Id + "/students").cookie(studentCookie))
                .andExpect(status().isForbidden());

        // Remove assignment from IM1 and reassign to IM2
        mvc.perform(delete("/api/v1/admin/industry-mentors/" + im1Id + "/students/" + s1StudentId)
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mentor.assignedStudentCount").value(0))
                .andExpect(jsonPath("$.assignedStudents.length()").value(0));

        mvc.perform(post("/api/v1/admin/industry-mentors/" + im2Id + "/students")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("studentUserIds", List.of(s1StudentId)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mentor.assignedStudentCount").value(1));
    }

    @Test
    void tasksFeedbackAndCrossDashboardVisibilityWithRbacAndSessionIsolation() throws Exception {
        // Populate student profile with mobile & local address
        User student = users.findById(jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, "student.im@college.edu")).orElseThrow();
        StudentProfile sp = new StudentProfile(student);
        sp.apply("Aarav Sharma", Branch.values()[0], "23BCS1001", "101", "Nagpur Perm", "Nagpur, Maharashtra",
                "aarav.p@gmail.com", "aarav.sharma@svpcet.ac.in", "9876543210",
                "Parent", "9876543211", "9876543212", "O+",
                null, null, null, null, null, null, "2026-2027", 6);
        studentProfiles.saveAndFlush(sp);

        User admin = users.findById(jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, "admin.im@college.edu")).orElseThrow();
        User facultyMentor = users.findById(jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, "faculty.im@college.edu")).orElseThrow();
        User otherFaculty = users.saveAndFlush(new User("other.faculty@college.edu", encoder.encode("MentorPass!123"), Role.MENTOR, true));
        Cookie otherFacultyCookie = login("other.faculty@college.edu", "MentorPass!123", Role.MENTOR);
        facultyAssignments.saveAndFlush(new MentorStudentAssignment(facultyMentor, student, admin, Instant.now()));

        // Create two Industry Mentors and assign student to IM1
        String im1Json = mvc.perform(post("/api/v1/admin/industry-mentor-accounts")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"im1.tf@acme.com\",\"password\":\"IndustryPass!1\",\"name\":\"Rohan Mehta\",\"companyName\":\"Acme Tech\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long im1Id = json.readTree(im1Json).get("userId").asLong();

        mvc.perform(post("/api/v1/admin/industry-mentor-accounts")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"im2.tf@beta.com\",\"password\":\"IndustryPass!2\"}"))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/admin/industry-mentors/" + im1Id + "/students")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("studentUserIds", List.of(student.getId())))))
                .andExpect(status().isOk());

        Cookie im1Cookie = login("im1.tf@acme.com", "IndustryPass!1", Role.INDUSTRY_MENTOR);
        Cookie im2Cookie = login("im2.tf@beta.com", "IndustryPass!2", Role.INDUSTRY_MENTOR);

        // IM1 sees student email, mobile number, and local address
        mvc.perform(get("/api/v1/industry-mentor/students").cookie(im1Cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Aarav Sharma"))
                .andExpect(jsonPath("$[0].email").value("aarav.sharma@svpcet.ac.in"))
                .andExpect(jsonPath("$[0].mobileNumber").value("9876543210"))
                .andExpect(jsonPath("$[0].localAddress").value("Nagpur, Maharashtra"));

        // IM1 assigns task
        String taskJson = mvc.perform(post("/api/v1/industry-mentor/students/" + student.getId() + "/tasks")
                        .cookie(im1Cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "title", "Build REST API Endpoints",
                                "description", "Implement CRUD endpoints for inventory",
                                "dueDate", "2026-12-15",
                                "priority", "HIGH"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andReturn().getResponse().getContentAsString();
        Long taskId = json.readTree(taskJson).get("id").asLong();

        // IM1 updates task progress to Not Done (IN_PROGRESS) -> sends notifications to Student, Faculty Mentor, and Admin
        mvc.perform(patch("/api/v1/industry-mentor/tasks/" + taskId)
                        .cookie(im1Cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "status", "IN_PROGRESS",
                                "progressNotes", "50% complete"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.progressNotes").value("50% complete"));

        mvc.perform(get("/api/v1/student/notifications").cookie(studentCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.content[0].type").value("INDUSTRY_TASK_NOT_COMPLETED"));

        mvc.perform(get("/api/v1/mentor/notifications").cookie(mentorCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.content[0].type").value("INDUSTRY_TASK_NOT_COMPLETED"));

        mvc.perform(get("/api/v1/admin/notifications")
                        .param("academicSessionId", String.valueOf(session1Id))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.content[0].type").value("INDUSTRY_TASK_NOT_COMPLETED"));

        // IM1 submits feedback
        String fbJson = mvc.perform(post("/api/v1/industry-mentor/students/" + student.getId() + "/feedback")
                        .cookie(im1Cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "rating", 5,
                                "feedbackText", "Excellent problem-solving and timely delivery.",
                                "strengths", "Clean code",
                                "areasForImprovement", "Unit test coverage"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5))
                .andReturn().getResponse().getContentAsString();
        Long feedbackId = json.readTree(fbJson).get("id").asLong();

        // Unassigned IM2 is blocked from assigning tasks, updating IM1's task, or submitting feedback
        mvc.perform(post("/api/v1/industry-mentor/students/" + student.getId() + "/tasks")
                        .cookie(im2Cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Unauthorized Task\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/v1/industry-mentor/tasks/" + taskId)
                        .cookie(im2Cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/industry-mentor/students/" + student.getId() + "/feedback")
                        .cookie(im2Cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feedbackText\":\"Unauthorized\"}"))
                .andExpect(status().isForbidden());

        // Assigned Faculty Mentor sees both task and feedback
        mvc.perform(get("/api/v1/mentor/industry-updates/tasks").cookie(mentorCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Build REST API Endpoints"))
                .andExpect(jsonPath("$[0].status").value("IN_PROGRESS"));
        mvc.perform(get("/api/v1/mentor/industry-updates/feedback").cookie(mentorCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].rating").value(5));

        // Unassigned Faculty Mentor sees 0 items and gets 403 when querying student directly
        mvc.perform(get("/api/v1/mentor/industry-updates/tasks").cookie(otherFacultyCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/v1/mentor/industry-updates/tasks")
                        .param("studentUserId", String.valueOf(student.getId()))
                        .cookie(otherFacultyCookie))
                .andExpect(status().isForbidden());

        // IIICell Incharge (Admin) sees tasks & feedback in Session 1, and 0 in Session 2
        mvc.perform(get("/api/v1/admin/industry-updates/tasks")
                        .param("academicSessionId", String.valueOf(session1Id))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].industryMentorName").value("Rohan Mehta"));
        mvc.perform(get("/api/v1/admin/industry-updates/feedback")
                        .param("academicSessionId", String.valueOf(session1Id))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/v1/admin/industry-updates/tasks")
                        .param("academicSessionId", String.valueOf(session2Id))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // IM1 can edit task details before it is marked Done; IM2 gets 403
        mvc.perform(put("/api/v1/industry-mentor/tasks/" + taskId)
                        .cookie(im2Cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hijack\",\"priority\":\"LOW\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/v1/industry-mentor/tasks/" + taskId)
                        .cookie(im1Cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Build REST API Endpoints v2\",\"description\":\"Updated desc\",\"dueDate\":\"2026-12-20\",\"priority\":\"MEDIUM\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Build REST API Endpoints v2"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"));

        // Marking task as Done (COMPLETED) locks it from further changes (409 Conflict)
        mvc.perform(patch("/api/v1/industry-mentor/tasks/" + taskId)
                        .cookie(im1Cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\",\"progressNotes\":\"Finalized\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mvc.perform(patch("/api/v1/industry-mentor/tasks/" + taskId)
                        .cookie(im1Cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ASSIGNED\",\"progressNotes\":\"Try reverting\"}"))
                .andExpect(status().isConflict());

        mvc.perform(put("/api/v1/industry-mentor/tasks/" + taskId)
                        .cookie(im1Cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Cannot edit done task\"}"))
                .andExpect(status().isConflict());

        // Student sees their own assigned tasks via /api/v1/student/assigned-tasks; other roles get 403
        mvc.perform(get("/api/v1/student/assigned-tasks").cookie(studentCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Build REST API Endpoints v2"))
                .andExpect(jsonPath("$[0].status").value("COMPLETED"));

        User otherStudent = new User("other.stu@college.edu", encoder.encode("StudentPass!123"), Role.STUDENT, true);
        otherStudent.assignAcademicSession(session1Id);
        users.saveAndFlush(otherStudent);
        Cookie otherStudentCookie = login("other.stu@college.edu", "StudentPass!123", Role.STUDENT);
        mvc.perform(get("/api/v1/student/assigned-tasks").cookie(otherStudentCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mvc.perform(get("/api/v1/student/assigned-tasks").cookie(mentorCookie)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/student/assigned-tasks").cookie(im1Cookie)).andExpect(status().isForbidden());

        // Per-user feedback acknowledgement: Mentor acknowledges -> Admin still Pending until Admin acknowledges
        mvc.perform(get("/api/v1/mentor/industry-updates/feedback").cookie(mentorCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].acknowledged").value(false));
        mvc.perform(post("/api/v1/mentor/industry-updates/feedback/" + feedbackId + "/acknowledge").cookie(mentorCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acknowledged").value(true));
        mvc.perform(post("/api/v1/mentor/industry-updates/feedback/" + feedbackId + "/acknowledge").cookie(otherFacultyCookie))
                .andExpect(status().isForbidden());

        // Admin still sees acknowledged=false until Admin acknowledges, but can see Mentor's acknowledgement
        mvc.perform(get("/api/v1/admin/industry-updates/feedback")
                        .param("academicSessionId", String.valueOf(session1Id))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].acknowledged").value(false))
                .andExpect(jsonPath("$[0].acknowledgements.length()").value(1))
                .andExpect(jsonPath("$[0].acknowledgements[0].acknowledgedByRole").value("MENTOR"))
                .andExpect(jsonPath("$[0].acknowledgements[0].acknowledgedAt").isNotEmpty());
        mvc.perform(post("/api/v1/admin/industry-updates/feedback/" + feedbackId + "/acknowledge").cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acknowledged").value(true))
                .andExpect(jsonPath("$.acknowledgedAt").isNotEmpty())
                .andExpect(jsonPath("$.acknowledgements.length()").value(2));

        // Independent optional Reply from Faculty Mentor and III Cell Incharge; all three dashboards see both acks and replies
        mvc.perform(post("/api/v1/mentor/industry-updates/feedback/" + feedbackId + "/reply")
                        .cookie(mentorCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"replyText\":\"Thanks for the update, we will guide the student.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.replies.length()").value(1));

        mvc.perform(post("/api/v1/mentor/industry-updates/feedback/" + feedbackId + "/reply")
                        .cookie(otherFacultyCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"replyText\":\"Unauthorized\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/admin/industry-updates/feedback/" + feedbackId + "/reply")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"replyText\":\"Noted by III Cell.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.replies.length()").value(2));

        mvc.perform(get("/api/v1/industry-mentor/feedback").cookie(im1Cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].replies.length()").value(2))
                .andExpect(jsonPath("$[0].acknowledgements.length()").value(2))
                .andExpect(jsonPath("$[0].acknowledgements[0].acknowledgedByRole").value("MENTOR"))
                .andExpect(jsonPath("$[0].acknowledgements[1].acknowledgedByRole").value("ADMIN"));

        mvc.perform(get("/api/v1/mentor/industry-updates/feedback").cookie(mentorCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].replies.length()").value(2))
                .andExpect(jsonPath("$[0].acknowledgements.length()").value(2));

        // Dual internship feedback separation: feedback for internshipNumber=2 is independent from internshipNumber=1
        String fb2Json = mvc.perform(post("/api/v1/industry-mentor/students/" + student.getId() + "/feedback")
                        .cookie(im1Cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"internshipNumber\":2,\"rating\":5,\"feedbackText\":\"Internship 2 progress is great.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.internshipNumber").value(2))
                .andExpect(jsonPath("$.acknowledged").value(false))
                .andExpect(jsonPath("$.acknowledgements.length()").value(0))
                .andExpect(jsonPath("$.replies.length()").value(0))
                .andReturn().getResponse().getContentAsString();
        long fb2Id = json.readTree(fb2Json).get("id").asLong();

        // Acknowledging/replying to Internship 1 did not affect Internship 2, and Internship 2 is returned separately
        mvc.perform(get("/api/v1/admin/industry-updates/feedback")
                        .param("academicSessionId", String.valueOf(session1Id))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.id == " + fb2Id + ")].internshipNumber").value(2))
                .andExpect(jsonPath("$[?(@.id == " + fb2Id + ")].acknowledged").value(false))
                .andExpect(jsonPath("$[?(@.id == " + fb2Id + ")].replies.length()").value(0));

        // Notifications: Faculty Mentor & Admin received INDUSTRY_FEEDBACK_SUBMITTED; Industry Mentor received ack & reply notifications
        mvc.perform(get("/api/v1/mentor/notifications").cookie(mentorCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.type == 'INDUSTRY_FEEDBACK_SUBMITTED')]").isNotEmpty());
        mvc.perform(get("/api/v1/admin/notifications")
                        .param("academicSessionId", String.valueOf(session1Id))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.type == 'INDUSTRY_FEEDBACK_SUBMITTED')]").isNotEmpty());
        mvc.perform(get("/api/v1/industry-mentor/notifications").cookie(im1Cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.type == 'INDUSTRY_FEEDBACK_ACKNOWLEDGED')]").isNotEmpty())
                .andExpect(jsonPath("$.content[?(@.type == 'INDUSTRY_FEEDBACK_REPLIED')]").isNotEmpty());

        // Student privacy: Students cannot access any feedback, acknowledgements, replies, or related notifications
        mvc.perform(get("/api/v1/industry-mentor/feedback").cookie(studentCookie)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/mentor/industry-updates/feedback").cookie(studentCookie)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/industry-updates/feedback").cookie(studentCookie)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/mentor/industry-updates/feedback/" + feedbackId + "/acknowledge").cookie(studentCookie))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/admin/industry-updates/feedback/" + feedbackId + "/acknowledge").cookie(studentCookie))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/mentor/industry-updates/feedback/" + feedbackId + "/reply")
                        .cookie(studentCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"replyText\":\"Nope\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/industry-mentor/notifications").cookie(studentCookie)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/student/notifications").cookie(studentCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.type == 'INDUSTRY_FEEDBACK_SUBMITTED')]").isEmpty())
                .andExpect(jsonPath("$.content[?(@.type == 'INDUSTRY_FEEDBACK_ACKNOWLEDGED')]").isEmpty())
                .andExpect(jsonPath("$.content[?(@.type == 'INDUSTRY_FEEDBACK_REPLIED')]").isEmpty());
    }

    @Test
    void directMessagesPersistenceIsolationAndRbac() throws Exception {
        Cookie adminCookie = login("admin.im@college.edu", "AdminPass!123", Role.ADMIN);

        String im1Json = mvc.perform(post("/api/v1/admin/industry-mentor-accounts")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"im1.dm@acme.com\",\"password\":\"MentorPass!123\",\"name\":\"Rohan Mehta\",\"companyName\":\"Acme\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long im1UserId = json.readTree(im1Json).get("userId").asLong();

        String im2Json = mvc.perform(post("/api/v1/admin/industry-mentor-accounts")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"im2.dm@beta.com\",\"password\":\"MentorPass!123\",\"name\":\"Priya Nair\",\"companyName\":\"Beta\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long im2UserId = json.readTree(im2Json).get("userId").asLong();

        User stu = new User("stu.dm@college.edu", encoder.encode("StudentPass!123"), Role.STUDENT, true);
        stu.assignAcademicSession(session1Id);
        users.saveAndFlush(stu);
        User fac = new User("fac.dm@college.edu", encoder.encode("MentorPass!123"), Role.MENTOR, true);
        users.saveAndFlush(fac);

        Cookie im1Cookie = login("im1.dm@acme.com", "MentorPass!123", Role.INDUSTRY_MENTOR);
        Cookie im2Cookie = login("im2.dm@beta.com", "MentorPass!123", Role.INDUSTRY_MENTOR);
        Cookie stuCookie = login("stu.dm@college.edu", "StudentPass!123", Role.STUDENT);
        Cookie facCookie = login("fac.dm@college.edu", "MentorPass!123", Role.MENTOR);

        // Industry Mentor 1 sends a direct message to III Cell Incharge without selecting any student
        String dm1Json = mvc.perform(post("/api/v1/industry-mentor/direct-messages")
                        .cookie(im1Cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"messageText\":\"Need clarification on evaluation schedule.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.senderRole").value("INDUSTRY_MENTOR"))
                .andExpect(jsonPath("$.senderName").value("Rohan Mehta"))
                .andExpect(jsonPath("$.messageText").value("Need clarification on evaluation schedule."))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.acknowledged").value(false))
                .andExpect(jsonPath("$.read").value(false))
                .andReturn().getResponse().getContentAsString();
        long dm1Id = json.readTree(dm1Json).get("id").asLong();

        // Blank message rejected
        mvc.perform(post("/api/v1/industry-mentor/direct-messages")
                        .cookie(im1Cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"messageText\":\"   \"}"))
                .andExpect(status().isBadRequest());

        // Industry Mentor 2 cannot see Industry Mentor 1's conversation
        mvc.perform(get("/api/v1/industry-mentor/direct-messages").cookie(im2Cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // III Cell Incharge views and replies to Industry Mentor 1's conversation
        mvc.perform(get("/api/v1/admin/industry-updates/direct-messages")
                        .param("industryMentorUserId", String.valueOf(im1UserId))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        String dmAdminReplyJson = mvc.perform(post("/api/v1/admin/industry-updates/direct-messages/" + im1UserId)
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"messageText\":\"Evaluations open next Monday.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.senderRole").value("ADMIN"))
                .andExpect(jsonPath("$.senderName").value("III Cell Incharge"))
                .andExpect(jsonPath("$.acknowledged").value(false))
                .andReturn().getResponse().getContentAsString();
        long dmAdminReplyId = json.readTree(dmAdminReplyJson).get("id").asLong();

        // Admin acknowledges im1's message without replying; im1 acknowledges Admin's message without replying
        mvc.perform(post("/api/v1/admin/industry-updates/direct-messages/" + dm1Id + "/acknowledge")
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acknowledged").value(true))
                .andExpect(jsonPath("$.acknowledgedAt").isNotEmpty())
                .andExpect(jsonPath("$.read").value(true));

        mvc.perform(post("/api/v1/industry-mentor/direct-messages/" + dmAdminReplyId + "/acknowledge")
                        .cookie(im1Cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acknowledged").value(true))
                .andExpect(jsonPath("$.acknowledgedAt").isNotEmpty());

        // Cross-mentor & self-acknowledgement restrictions
        mvc.perform(post("/api/v1/industry-mentor/direct-messages/" + dmAdminReplyId + "/acknowledge")
                        .cookie(im2Cookie))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/industry-mentor/direct-messages/" + dm1Id + "/acknowledge")
                        .cookie(im1Cookie))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/admin/industry-updates/direct-messages/" + dmAdminReplyId + "/acknowledge")
                        .cookie(adminCookie))
                .andExpect(status().isBadRequest());

        // Notifications were sent to Admin on im1's message and to im1 on Admin's reply
        mvc.perform(get("/api/v1/admin/notifications").cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.type == 'INDUSTRY_DIRECT_MESSAGE')]").isNotEmpty());
        mvc.perform(get("/api/v1/industry-mentor/notifications").cookie(im1Cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.type == 'INDUSTRY_DIRECT_MESSAGE')]").isNotEmpty())
                .andExpect(jsonPath("$.content[?(@.type == 'INDUSTRY_DIRECT_MESSAGE')].actionUrl")
                        .value(org.hamcrest.Matchers.hasItem("/industry-mentor/direct-messages")));

        // Mark-read works for both roles
        mvc.perform(post("/api/v1/admin/industry-updates/direct-messages/" + im1UserId + "/mark-read")
                        .cookie(adminCookie))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/industry-mentor/direct-messages/mark-read")
                        .cookie(im1Cookie))
                .andExpect(status().isNoContent());

        // Academic session isolation: querying session2 returns 0 direct messages
        mvc.perform(get("/api/v1/admin/industry-updates/direct-messages")
                        .param("academicSessionId", String.valueOf(session2Id))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // III Cell Incharge initiates a separate conversation with Industry Mentor 2; threads stay isolated
        mvc.perform(post("/api/v1/admin/industry-updates/direct-messages/" + im2UserId)
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"messageText\":\"Welcome to Beta cohort!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.industryMentorUserId").value(im2UserId));

        mvc.perform(get("/api/v1/admin/industry-updates/direct-messages")
                        .param("industryMentorUserId", String.valueOf(im1UserId))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/v1/admin/industry-updates/direct-messages")
                        .param("industryMentorUserId", String.valueOf(im2UserId))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].messageText").value("Welcome to Beta cohort!"));
        mvc.perform(get("/api/v1/industry-mentor/direct-messages").cookie(im2Cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].messageText").value("Welcome to Beta cohort!"));

        // Industry Mentor 1 sees full persisted conversation (2 messages)
        mvc.perform(get("/api/v1/industry-mentor/direct-messages").cookie(im1Cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].senderRole").value("INDUSTRY_MENTOR"))
                .andExpect(jsonPath("$[1].senderRole").value("ADMIN"));

        // Student and Faculty Mentor are forbidden from direct messages
        mvc.perform(get("/api/v1/industry-mentor/direct-messages").cookie(stuCookie)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/industry-mentor/direct-messages").cookie(facCookie)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/industry-updates/direct-messages").cookie(stuCookie)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/industry-updates/direct-messages").cookie(facCookie)).andExpect(status().isForbidden());
    }

    private Long insertSession(String name, LocalDate start, LocalDate end, boolean active) {
        jdbc.update("INSERT INTO academic_sessions(name, start_date, end_date, created_at) VALUES (?, ?, ?, ?)",
                name, Date.valueOf(start), Date.valueOf(end), Timestamp.from(Instant.now()));
        Long id = jdbc.queryForObject("SELECT id FROM academic_sessions WHERE name = ?", Long.class, name);
        if (active) {
            jdbc.update("INSERT INTO academic_session_settings(id, active_session_id) VALUES (1, ?)", id);
        }
        return id;
    }

    private Cookie login(String email, String password, Role role) throws Exception {
        String body = json.writeValueAsString(new LoginRequest(email, password, role));
        return mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("ims_auth");
    }
}
