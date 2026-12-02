package edu.institution.ims.academicsession;

import edu.institution.ims.attendance.AttendanceDailyException;
import edu.institution.ims.attendance.AttendanceDailyExceptionRepository;
import edu.institution.ims.attendance.AttendanceExceptionService;
import edu.institution.ims.attendance.AttendanceExceptionStatus;
import edu.institution.ims.attendance.AttendanceExceptionType;
import edu.institution.ims.internship.*;
import edu.institution.ims.notification.DeadlineNotificationScheduler;
import edu.institution.ims.notification.NotificationProperties;
import edu.institution.ims.notification.NotificationService;
import edu.institution.ims.opportunity.*;
import edu.institution.ims.security.UserPrincipal;
import edu.institution.ims.studentprofile.Branch;
import edu.institution.ims.studentprofile.StudentProfile;
import edu.institution.ims.studentprofile.StudentProfileRepository;
import edu.institution.ims.user.Role;
import edu.institution.ims.user.User;
import edu.institution.ims.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:session_isolation_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "app.attendance.absence.enabled=false",
        "app.notifications.reminders.enabled=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AcademicSessionIsolationIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private UserRepository users;
    @Autowired private StudentProfileRepository profiles;
    @Autowired private OpportunityRepository opportunities;
    @Autowired private OpportunityMatchingService matchingService;
    @Autowired private AttendanceDailyExceptionRepository exceptions;
    @Autowired private AttendanceExceptionService exceptionService;
    @Autowired private InternshipOnboardingRepository onboardings;
    @Autowired private InternshipDetailsRepository detailsRepo;
    @Autowired private NotificationService notificationService;

    @Test
    void enforcesAcademicSessionIsolationAcrossOpportunitiesMatchingNotificationsExceptionsAndDualInternships() throws Exception {
        User admin = users.save(new User("iso_admin@test.local", "$2a$10$hash", Role.ADMIN, true));
        // Create two sessions: Session 1 (ACTIVE) and Session 2 (CLOSED)
        jdbc.update("delete from academic_session_settings");
        jdbc.update("delete from academic_sessions");
        jdbc.update("insert into academic_sessions(id, name, start_date, end_date, created_at) values (101, '2026-2027', date '2026-07-01', date '2027-06-30', current_timestamp)");
        jdbc.update("insert into academic_sessions(id, name, start_date, end_date, created_at, closed_at, closed_by) values (102, '2025-2026', date '2025-07-01', date '2026-06-30', current_timestamp, current_timestamp, ?)", admin.getId());
        jdbc.update("insert into academic_session_settings(id, active_session_id) values (1, 101)");
        User s1 = new User("iso_s1@test.local", "$2a$10$hash", Role.STUDENT, true);
        s1.assignAcademicSession(101L);
        s1 = users.save(s1);

        User s2 = new User("iso_s2@test.local", "$2a$10$hash", Role.STUDENT, true);
        s2.assignAcademicSession(102L);
        s2 = users.save(s2);

        jdbc.update("insert into student_profiles(user_id, student_name, uid, roll_number, branch, academic_year, semester, institute_email, created_at, updated_at) values (?, 'Student One', 'UID101', 'UID101', 'COMPUTER_ENGINEERING_A', '2026-2027', 8, 'iso_s1@test.local', current_timestamp, current_timestamp)", s1.getId());
        jdbc.update("insert into student_profiles(user_id, student_name, uid, roll_number, branch, academic_year, semester, institute_email, created_at, updated_at) values (?, 'Student Two', 'UID102', 'UID102', 'COMPUTER_ENGINEERING_B', '2025-2026', 8, 'iso_s2@test.local', current_timestamp, current_timestamp)", s2.getId());

        // Publish one opportunity in Session 101 and one in Session 102
        jdbc.update("insert into opportunities(id, company_name, title, stipend_amount, currency, application_deadline, status, academic_session_id, created_by, published_at, created_at, updated_at) values (9001, 'Alpha Co', 'Session 101 Role', 20000, 'INR', ?, 'PUBLISHED', 101, ?, current_timestamp, current_timestamp, current_timestamp)",
                java.sql.Date.valueOf(LocalDate.now().plusDays(1)), admin.getId());
        jdbc.update("insert into opportunities(id, company_name, title, stipend_amount, currency, application_deadline, status, academic_session_id, created_by, published_at, created_at, updated_at) values (9002, 'Beta Co', 'Session 102 Role', 20000, 'INR', ?, 'PUBLISHED', 102, ?, current_timestamp, current_timestamp, current_timestamp)",
                java.sql.Date.valueOf(LocalDate.now().plusDays(1)), admin.getId());
        Opportunity opp1 = opportunities.findById(9001L).orElseThrow();
        Opportunity opp2 = opportunities.findById(9002L).orElseThrow();

        // 1. Session 1 student sees only opp1, 404 on opp2
        mvc.perform(get("/api/v1/student/opportunities").with(user(UserPrincipal.from(s1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(opp1.getId()));
        mvc.perform(get("/api/v1/student/opportunities/" + opp2.getId()).with(user(UserPrincipal.from(s1))))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/student/opportunities/" + opp2.getId() + "/interest").with(user(UserPrincipal.from(s1))))
                .andExpect(status().isNotFound());

        // 2. Session 2 student sees only opp2, 404 on opp1
        mvc.perform(get("/api/v1/student/opportunities").with(user(UserPrincipal.from(s2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(opp2.getId()));
        mvc.perform(get("/api/v1/student/opportunities/" + opp1.getId()).with(user(UserPrincipal.from(s2))))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/student/opportunities/" + opp1.getId() + "/match").with(user(UserPrincipal.from(s2))))
                .andExpect(status().isNotFound());

        // 3. Candidate query & cross-session notify guard
        assertThat(profiles.findAllActiveStudentCandidatesBySession(101L))
                .extracting(p -> p.getUser().getId()).containsExactly(s1.getId());
        assertThat(profiles.findAllActiveStudentCandidatesBySession(102L))
                .extracting(p -> p.getUser().getId()).containsExactly(s2.getId());

        Long opp1Id = opp1.getId();
        Long s2Id = s2.getId();
        assertThatThrownBy(() -> matchingService.notifyCandidate(opp1Id, s2Id))
                .isInstanceOf(OpportunityException.class);

        // 4. DeadlineNotificationScheduler respects academic_session_id
        NotificationProperties props = new NotificationProperties();
        new DeadlineNotificationScheduler(jdbc, notificationService, props, Clock.fixed(Instant.now(), ZoneId.of("Asia/Kolkata"))).run();
        Integer s1Opp2Notifs = jdbc.queryForObject(
                "select count(*) from student_notifications where student_user_id=? and action_url like ?",
                Integer.class, s1.getId(), "%/student/opportunities/" + opp2.getId());
        Integer s2Opp1Notifs = jdbc.queryForObject(
                "select count(*) from student_notifications where student_user_id=? and action_url like ?",
                Integer.class, s2.getId(), "%/student/opportunities/" + opp1.getId());
        assertThat(s1Opp2Notifs).isZero();
        assertThat(s2Opp1Notifs).isZero();

        // 5. Attendance exceptions for Admin default to active session (101), while historical session (102) remains accessible
        InternshipOnboarding onb1 = onboardings.save(new InternshipOnboarding(s1, (short) 1));
        InternshipDetails det1 = new InternshipDetails(onb1);
        det1.apply("Alpha Co", CompanyType.IT, null, "Addr", "9999999999", "Sup", "Lead", "9999999998", 6,
                LocalDate.now().minusDays(5), LocalDate.now().plusDays(30), 5, InternshipMode.ONLINE, BigDecimal.ZERO, false, null, 5, "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY");
        det1 = detailsRepo.save(det1);

        // Dual internship slot 2 for s1
        InternshipOnboarding onb1Slot2 = onboardings.save(new InternshipOnboarding(s1, (short) 2));
        InternshipDetails det1Slot2 = new InternshipDetails(onb1Slot2);
        det1Slot2.apply("Gamma Co", CompanyType.IT, null, "Addr", "9999999997", "Sup2", "Lead", "9999999996", 6,
                LocalDate.now().minusDays(2), LocalDate.now().plusDays(30), 5, InternshipMode.ONLINE, BigDecimal.ZERO, false, null, 5, "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY");
        detailsRepo.save(det1Slot2);

        InternshipOnboarding onb2 = onboardings.save(new InternshipOnboarding(s2, (short) 1));
        InternshipDetails det2 = new InternshipDetails(onb2);
        det2.apply("Beta Co", CompanyType.IT, null, "Addr", "9999999995", "Sup", "Lead", "9999999994", 6,
                LocalDate.now().minusDays(5), LocalDate.now().plusDays(30), 5, InternshipMode.ONLINE, BigDecimal.ZERO, false, null, 5, "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY");
        det2 = detailsRepo.save(det2);

        exceptions.save(new AttendanceDailyException(det1, s1, LocalDate.now(), AttendanceExceptionType.COMPANY_HOLIDAY, "Holiday S1", AttendanceExceptionStatus.PENDING));
        exceptions.save(new AttendanceDailyException(det2, s2, LocalDate.now(), AttendanceExceptionType.COMPANY_HOLIDAY, "Holiday S2", AttendanceExceptionStatus.PENDING));

        assertThat(exceptionService.getAllExceptionsForAdmin(null)).hasSize(1)
                .extracting(e -> e.reason()).containsExactly("Holiday S1");
        assertThat(exceptionService.getAllExceptionsForAdmin(102L)).hasSize(1)
                .extracting(e -> e.reason()).containsExactly("Holiday S2");
    }
}
