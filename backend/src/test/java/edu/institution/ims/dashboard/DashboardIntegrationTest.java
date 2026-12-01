package edu.institution.ims.dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.institution.ims.auth.LoginRequest;
import edu.institution.ims.internship.*;
import edu.institution.ims.studentprofile.StudentProfileRepository;
import edu.institution.ims.user.*;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import java.util.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class DashboardIntegrationTest {
    @Autowired MockMvc mvc; @Autowired ObjectMapper json; @Autowired UserRepository users; @Autowired StudentAccountRepository accounts;
    @Autowired StudentProfileRepository profiles; @Autowired InternshipOnboardingRepository onboardings; @Autowired InternshipDocumentRepository documents;
    @Autowired InternshipDetailsRepository details; @Autowired PasswordEncoder encoder;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    Long sessionId;
    Cookie adminCookie; Cookie studentCookie;

    @BeforeEach void setUp() throws Exception {
        jdbc.update("delete from attendance_records");
        jdbc.update("delete from second_internship_requests");
        details.deleteAll(); documents.deleteAll(); onboardings.deleteAll(); profiles.deleteAll(); accounts.deleteAll(); users.deleteAll();
        String sessionName="DASHBOARD-"+UUID.randomUUID();
        jdbc.update("insert into academic_sessions(name,start_date,end_date) values(?,DATE '2026-07-01',DATE '2027-06-30')",sessionName);
        sessionId=jdbc.queryForObject("select id from academic_sessions where name=?",Long.class,sessionName);
        jdbc.update("update academic_session_settings set active_session_id=? where id=1",sessionId);
        User admin = users.save(new User("incharge@example.edu", encoder.encode("AdminPassword!23"), Role.ADMIN, true));
        adminCookie = login(admin.getEmail(), "AdminPassword!23");
    }

    @Test void dashboardAggregatesUniqueStudentsDualInternshipsAndOutcomesAccurately() throws Exception {
        // A: no profile row at all
        studentCookie = student("incomplete@example.edu", "Incomplete");
        // B: partial profile row (missing mandatory fields -> counts as Profile Incomplete)
        student("partial@example.edu", "Partial");
        Long partialUserId = jdbc.queryForObject("select id from users where email = 'partial@example.edu'", Long.class);
        jdbc.update("insert into student_profiles(user_id, student_name, created_at, updated_at) values (?, 'Partial Student', now(), now())", partialUserId);

        // C: secured SELF, no diary yet
        Cookie securedOnly = student("pending@example.edu", "Pending"); completeProfile(securedOnly, "C"); secure(securedOnly, "SELF");
        // D: secured DEPARTMENT, documents complete, no diary yet
        Cookie docComplete = student("diary@example.edu", "Diary"); completeProfile(docComplete, "D"); secure(docComplete, "DEPARTMENT"); completeDocuments(docComplete);
        // E: secured CDC, diary issued, no internship details yet
        Cookie detailsPending = student("details-pending@example.edu", "Details Pending"); completeProfile(detailsPending, "E"); secure(detailsPending, "CDC"); completeDocuments(detailsPending); confirmDiary(detailsPending);
        // F: dual internship student! Internship 1 (SELF, IT, HYBRID, 15000, PPO Yes 12L at Acme Systems)
        //    + Internship 2 (SELF, IT, ONLINE, 20000, PPO Yes 20L at Acme Systems -> tests unique student company & PPO count vs dual offer math!)
        Cookie dual = student("dual@example.edu", "Dual");
        completeProfile(dual, "F");
        secure(dual, "SELF"); completeDocuments(dual); confirmDiary(dual);
        createDetails(dual, "  Acme Systems  ", "IT", "HYBRID", 15000, true, 1200000.0);

        Long dualUserId = jdbc.queryForObject("select id from users where email = 'dual@example.edu'", Long.class);
        mvc.perform(post("/api/v1/student/second-internship-requests").cookie(dual)).andExpect(status().isCreated());
        Long secondReqId = jdbc.queryForObject("select id from second_internship_requests where student_user_id = ?", Long.class, dualUserId);
        mvc.perform(put("/api/v1/admin/second-internship-requests/{id}", secondReqId).cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"approved\":true}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/student/internship-onboarding/secure?internshipNumber=2").cookie(dual)).andExpect(status().isCreated());
        mvc.perform(put("/api/v1/student/internship-onboarding/source?internshipNumber=2").cookie(dual).contentType(MediaType.APPLICATION_JSON).content("{\"source\":\"SELF\"}")).andExpect(status().isOk());
        for (DocumentType type : DocumentType.values()) {
            mvc.perform(multipart("/api/v1/student/internship-onboarding/documents/{type}?internshipNumber=2", type).file(pdf(type.name() + ".pdf")).cookie(dual)).andExpect(status().isOk());
        }
        mvc.perform(post("/api/v1/student/internship-onboarding/diary/confirm?internshipNumber=2").cookie(dual)).andExpect(status().isOk());
        createSecondDetails(dual, "acme systems", "IT", "ONLINE", 20000, true, 2000000.0);

        // G: unpaid single internship (SELF, OTHER, ONLINE, 0, PPO No)
        Cookie unpaid = student("unpaid@example.edu", "Unpaid");
        completeProfile(unpaid, "G");
        secure(unpaid, "SELF"); completeDocuments(unpaid); confirmDiary(unpaid);
        createDetails(unpaid, "Beta Lab", "OTHER", "ONLINE", 0, false, null);

        // Verify summary:
        // Students: total=7, complete=5 (C,D,E,F,G), incomplete=2 (A,B)
        // Secured=5 unique students (C,D,E,F,G), Not Secured=2 (A,B), Diary Issued=4 internships (E, F#1, F#2, G)
        // Sources: DEPARTMENT=1 (D), CDC=1 (E), SELF=4 (C, F#1, F#2, G) -> 6 total onboardings
        // Company Types: IT=2 (F#1, F#2), OTHER=1 (G)
        // Modes: HYBRID=1 (F#1), ONLINE=2 (F#2, G)
        // Outcomes: total=6, paid=2 (F#1, F#2), unpaid=1 (G), FTE Yes=2, FTE No=1
        // Companies: Acme Systems = 1 unique student (F has both 1 & 2 there!), Beta Lab = 1 unique student (G)
        mvc.perform(get("/api/v1/admin/dashboard/summary").param("sessionId", String.valueOf(sessionId)).cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.students.total").value(7))
                .andExpect(jsonPath("$.students.profileComplete").value(5))
                .andExpect(jsonPath("$.students.profileIncomplete").value(2))
                .andExpect(jsonPath("$.internshipProgress.secured").value(5))
                .andExpect(jsonPath("$.internshipProgress.notSecured").value(2))
                .andExpect(jsonPath("$.internshipProgress.diaryIssued").value(4))
                .andExpect(jsonPath("$.sources[0].count").value(1))
                .andExpect(jsonPath("$.sources[1].count").value(1))
                .andExpect(jsonPath("$.sources[2].count").value(4))
                .andExpect(jsonPath("$.companyTypes[0].count").value(2))
                .andExpect(jsonPath("$.companyTypes[3].count").value(1))
                .andExpect(jsonPath("$.internshipModes[1].count").value(1))
                .andExpect(jsonPath("$.internshipModes[2].count").value(2))
                .andExpect(jsonPath("$.stipend.total").value(6))
                .andExpect(jsonPath("$.stipend.paid").value(2))
                .andExpect(jsonPath("$.stipend.unpaid").value(1))
                .andExpect(jsonPath("$.fullTimeEmployment.yes").value(2))
                .andExpect(jsonPath("$.fullTimeEmployment.no").value(1))
                .andExpect(jsonPath("$.topCompanies[0].companyName").value("Acme Systems"))
                .andExpect(jsonPath("$.topCompanies[0].students").value(1))
                .andExpect(jsonPath("$.topCompanies[1].companyName").value("Beta Lab"))
                .andExpect(jsonPath("$.topCompanies[1].students").value(1));

        // Verify Compensation & PPO Analytics:
        // Total Stipend = 15000 + 20000 = 35000 (2 paid internships, 1 unique student)
        // Highest Stipend = 20000, Lowest Stipend = 15000 (excludes unpaid 0)
        // PPO: 1 unique student (F), 2 individual PPO offers (12L + 20L = 32L total, avg = 16L across 2 offers!)
        mvc.perform(get("/api/v1/admin/dashboard/compensation-stats").param("sessionId", String.valueOf(sessionId)).cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStipend").value(35000.0))
                .andExpect(jsonPath("$.highestStipend").value(20000.0))
                .andExpect(jsonPath("$.lowestStipend").value(15000.0))
                .andExpect(jsonPath("$.paidInternshipsCount").value(2))
                .andExpect(jsonPath("$.stipendStudentsCount").value(1))
                .andExpect(jsonPath("$.ppoStudentsCount").value(1))
                .andExpect(jsonPath("$.ppoOffersCount").value(2))
                .andExpect(jsonPath("$.totalPpoPackage").value(3200000.0))
                .andExpect(jsonPath("$.highestPpoPackage").value(2000000.0))
                .andExpect(jsonPath("$.lowestPpoPackage").value(1200000.0))
                .andExpect(jsonPath("$.averagePpoPackage").value(1600000.0));

        // Verify Detailed Table counts match Card counts 1:1
        mvc.perform(get("/api/v1/admin/dashboard/overview-records").param("sessionId", String.valueOf(sessionId)).param("category", "SECURED").cookie(adminCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(5));
        mvc.perform(get("/api/v1/admin/dashboard/overview-records").param("sessionId", String.valueOf(sessionId)).param("category", "DIARY_ISSUED").cookie(adminCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4));
        mvc.perform(get("/api/v1/admin/dashboard/overview-records").param("sessionId", String.valueOf(sessionId)).param("category", "PPO_STUDENTS").cookie(adminCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/v1/admin/dashboard/overview-records").param("sessionId", String.valueOf(sessionId)).param("category", "AVERAGE_PPO_PACKAGE").cookie(adminCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/v1/admin/dashboard/overview-records").param("sessionId", String.valueOf(sessionId)).param("category", "COMPANY_Acme Systems").cookie(adminCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/v1/admin/dashboard/overview-records").param("sessionId", String.valueOf(sessionId)).param("category", "IT").cookie(adminCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
    }

    @Test void emptyDashboardUsesSafeZeroValues() throws Exception {
        mvc.perform(get("/api/v1/admin/dashboard/summary").cookie(adminCookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.students.total").value(0)).andExpect(jsonPath("$.internshipProgress.secured").value(0))
                .andExpect(jsonPath("$.internshipProgress.diaryIssued").value(0))
                .andExpect(jsonPath("$.stipend.total").value(0)).andExpect(jsonPath("$.stipend.paid").value(0)).andExpect(jsonPath("$.stipend.unpaid").value(0))
                .andExpect(jsonPath("$.stipend.averagePaidMonthlyStipend").value(org.hamcrest.Matchers.nullValue())).andExpect(jsonPath("$.topCompanies").isEmpty());
    }

    @Test void studentCannotAccessInstitutionDashboard() throws Exception {
        studentCookie = student("student@example.edu", "Student");
        mvc.perform(get("/api/v1/admin/dashboard/summary").cookie(studentCookie)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/dashboard/summary")).andExpect(status().isUnauthorized());
    }

    @Test void dashboardHandlesNullFieldsAndDoesNotClassifyMissingAsUnpaidOrNo() throws Exception {
        Cookie student = student("draft@example.edu", "Draft");
        completeProfile(student, "Draft");
        secure(student, "SELF");
        completeDocuments(student);
        confirmDiary(student);

        Long onboardingId = jdbc.queryForObject("select id from internship_onboarding where student_user_id = (select id from users where email = 'draft@example.edu')", Long.class);
        jdbc.update("insert into internship_details(onboarding_id, company_name, company_type, other_company_type, internship_mode, stipend_per_month, full_time_employment_offered, created_at, updated_at, completion_status, working_days_per_week, working_days) " +
                "values (?, 'Draft Corp', 'OTHER', 'Research Lab', null, null, null, now(), now(), 'IN_PROGRESS', 5, 'MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY')", onboardingId);

        mvc.perform(get("/api/v1/admin/dashboard/summary").param("sessionId", String.valueOf(sessionId)).cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.students.total").value(1))
                .andExpect(jsonPath("$.stipend.total").value(1))
                .andExpect(jsonPath("$.stipend.paid").value(0))
                .andExpect(jsonPath("$.stipend.unpaid").value(0))
                .andExpect(jsonPath("$.fullTimeEmployment.yes").value(0))
                .andExpect(jsonPath("$.fullTimeEmployment.no").value(0))
                .andExpect(jsonPath("$.topCompanies[0].companyName").value("Draft Corp"));
    }

    @Test void compensationStatsAndStudentEndpointsFunctionCorrectly() throws Exception {
        Cookie student1 = student("stipend1@example.edu", "Stipend1");
        completeProfile(student1, "S1");
        secure(student1, "SELF");
        completeDocuments(student1);
        confirmDiary(student1);
        createDetails(student1, "Alpha Tech", "IT", "OFFICE_REPORTING", 25000, true, 1500000.00);

        Cookie student2 = student("stipend2@example.edu", "Stipend2");
        completeProfile(student2, "S2");
        secure(student2, "CDC");
        completeDocuments(student2);
        confirmDiary(student2);
        createDetails(student2, "Beta Corp", "CORE", "HYBRID", 10000, false, null);

        mvc.perform(get("/api/v1/admin/dashboard/compensation-stats").param("sessionId", String.valueOf(sessionId)).cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStipend").value(35000.0))
                .andExpect(jsonPath("$.highestStipend").value(25000.0))
                .andExpect(jsonPath("$.lowestStipend").value(10000.0))
                .andExpect(jsonPath("$.ppoStudentsCount").value(1))
                .andExpect(jsonPath("$.ppoOffersCount").value(1))
                .andExpect(jsonPath("$.totalPpoPackage").value(1500000.0))
                .andExpect(jsonPath("$.highestPpoPackage").value(1500000.0))
                .andExpect(jsonPath("$.lowestPpoPackage").value(1500000.0))
                .andExpect(jsonPath("$.averagePpoPackage").value(1500000.0))
                .andExpect(jsonPath("$.chartDistributions.totalStipend").isArray())
                .andExpect(jsonPath("$.chartDistributions.lowestStipend[0].formattedValue").value(org.hamcrest.Matchers.startsWith("Min")));

        mvc.perform(get("/api/v1/admin/dashboard/compensation-students").param("sessionId", String.valueOf(sessionId)).param("metric", "TOTAL_STIPEND").cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].companyName").value("Alpha Tech"))
                .andExpect(jsonPath("$[0].stipendAmount").value(25000.0))
                .andExpect(jsonPath("$[0].facultyMentor").value("Faculty Mentor"))
                .andExpect(jsonPath("$[1].companyName").value("Beta Corp"))
                .andExpect(jsonPath("$[1].stipendAmount").value(10000.0));
    }

    private Cookie student(String email, String ignored) throws Exception { User user = users.save(new User(email, encoder.encode("StudentPassword!23"), Role.STUDENT, true)); user.assignAcademicSession(sessionId); users.saveAndFlush(user); accounts.save(new StudentAccount(user)); return login(email, "StudentPassword!23"); }
    private Cookie login(String email, String password) throws Exception { return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(new LoginRequest(email, password)))).andReturn().getResponse().getCookie("ims_auth"); }
    private void completeProfile(Cookie cookie, String suffix) throws Exception { mvc.perform(post("/api/v1/student/profile").cookie(cookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(profile(suffix)))).andExpect(status().isCreated()); }
    private void secure(Cookie cookie, String source) throws Exception { mvc.perform(post("/api/v1/student/internship-onboarding/secure").cookie(cookie)).andExpect(status().isCreated()); mvc.perform(put("/api/v1/student/internship-onboarding/source").cookie(cookie).contentType(MediaType.APPLICATION_JSON).content("{\"source\":\"" + source + "\"}")).andExpect(status().isOk()); }
    private void completeDocuments(Cookie cookie) throws Exception { for (DocumentType type : DocumentType.values()) mvc.perform(multipart("/api/v1/student/internship-onboarding/documents/{type}", type).file(pdf(type.name() + ".pdf")).cookie(cookie)).andExpect(status().isOk()); }
    private void confirmDiary(Cookie cookie) throws Exception { mvc.perform(post("/api/v1/student/internship-onboarding/diary/confirm").cookie(cookie)).andExpect(status().isOk()); }
    private void createDetails(Cookie cookie, String company, String companyType, String mode, int stipend, boolean fullTime, Double ppoPackage) throws Exception { Map<String,Object> body = details(company, companyType, mode, stipend, fullTime, ppoPackage); mvc.perform(post("/api/v1/student/internship").cookie(cookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body))).andExpect(status().isCreated()); }
    private void createSecondDetails(Cookie cookie, String company, String companyType, String mode, int stipend, boolean fullTime, Double ppoPackage) throws Exception { Map<String,Object> body = details(company, companyType, mode, stipend, fullTime, ppoPackage); mvc.perform(post("/api/v1/student/internship/second").cookie(cookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body))).andExpect(status().isCreated()); }
    private MockMultipartFile pdf(String name) { return new MockMultipartFile("file", name, "application/pdf", "%PDF-1.4\n%%EOF".getBytes()); }
    private Map<String,Object> details(String company, String companyType, String mode, int stipend, boolean fullTime, Double ppoPackage) { Map<String,Object> body = new LinkedHashMap<>(); body.put("companyName", company); body.put("companyType", companyType); body.put("otherCompanyType", "OTHER".equals(companyType) ? "Research" : null); body.put("companyAddress", "100 Industry Road, Chandigarh"); body.put("companyPhone", "+91 172 555 0100"); body.put("industrySupervisorName", "Industry Supervisor"); body.put("industrySupervisorDesignation", "Engineering Manager"); body.put("industrySupervisorContact", "+91 98765 40100"); body.put("durationMonths", 6); body.put("startDate", "2027-01-01"); body.put("endDate", "2027-06-30"); body.put("totalWeeks", 26); body.put("internshipMode", mode); body.put("stipendPerMonth", stipend); body.put("fullTimeEmploymentOffered", fullTime); if (ppoPackage != null) body.put("ppoPackage", ppoPackage); return body; }
    private Map<String,Object> profile(String suffix) { Map<String,Object> p = new LinkedHashMap<>(); p.put("studentName", "Student " + suffix); p.put("branch", "COMPUTER_ENGINEERING_A"); p.put("uid", "UID-" + suffix); p.put("rollNumber", "ROLL-" + suffix); p.put("permanentAddress", "Permanent address"); p.put("currentAddress", ""); p.put("personalEmail", suffix.toLowerCase() + "@example.com"); p.put("instituteEmail", suffix.toLowerCase() + "@college.edu"); p.put("phoneNumber", "+91 98765 43210"); p.put("guardianName", "Guardian"); p.put("guardianContact", "+91 98765 43211"); p.put("emergencyContact", "+91 98765 43212"); p.put("bloodGroup", "O+"); p.put("aadhaarNumber", "123456789012"); p.put("facultyMentorName", "Faculty Mentor"); p.put("facultyMentorContact", "+91 98765 43213"); p.put("internshipCoordinatorName", "Internship Coordinator"); p.put("internshipCoordinatorContact", "+91 98765 43214"); p.put("cdcCoordinatorName", "CDC Coordinator"); p.put("cdcCoordinatorContact", "+91 98765 43215"); p.put("academicYear", "2026-2027"); p.put("semester", 7); return p; }
}
