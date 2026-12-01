package edu.institution.ims.internship;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.institution.ims.auth.LoginRequest;
import edu.institution.ims.studentprofile.StudentProfileRepository;
import edu.institution.ims.user.*;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class InternshipDetailsIntegrationTest {
    @Autowired MockMvc mvc; @Autowired ObjectMapper json; @Autowired UserRepository users; @Autowired StudentAccountRepository accounts;
    @Autowired StudentProfileRepository profiles; @Autowired InternshipOnboardingRepository onboardings;
    @Autowired InternshipDocumentRepository documents; @Autowired InternshipDetailsRepository details; @Autowired PasswordEncoder encoder;
    @Autowired edu.institution.ims.attendance.InternshipLocationRepository locations;
    @Autowired edu.institution.ims.professionalprofile.StudentResumeRepository resumes;
    @Autowired edu.institution.ims.professionalprofile.StudentProfessionalProfileRepository professionalProfiles;
    @Autowired edu.institution.ims.mentor.MentorStudentAssignmentRepository assignments;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired java.time.Clock clock;
    User admin; User studentA; User studentB; Cookie adminCookie; Cookie studentACookie; Cookie studentBCookie;

    @AfterEach void cleanupProfessionalProfileFixture() {
        if(studentA!=null) professionalProfiles.findByStudentId(studentA.getId()).ifPresent(professionalProfiles::delete);
        jdbc.update("delete from student_edit_permission_audit"); jdbc.update("delete from student_edit_permissions");
        assignments.deleteAll();
    }

    @BeforeEach void setUp() throws Exception {
        jdbc.update("delete from student_edit_permission_audit"); jdbc.update("delete from student_edit_permissions");
        jdbc.update("delete from attendance_records");
        jdbc.update("delete from second_internship_requests"); locations.deleteAll(); details.deleteAll(); documents.deleteAll(); onboardings.deleteAll(); profiles.deleteAll(); assignments.deleteAll(); accounts.deleteAll(); users.deleteAll();
        admin = users.save(new User("incharge@example.edu", encoder.encode("AdminPassword!23"), Role.ADMIN, true));
        studentA = student("student.a@example.edu", "StudentAPassword!23"); studentB = student("student.b@example.edu", "StudentBPassword!23");
        adminCookie = login(admin.getEmail(), "AdminPassword!23"); studentACookie = login(studentA.getEmail(), "StudentAPassword!23"); studentBCookie = login(studentB.getEmail(), "StudentBPassword!23");
    }

    @Test void studentWithIssuedDiaryCreatesInternshipDetailsAndAdvancesWorkflow() throws Exception {
        ready(studentACookie, "A", "UID-A", "a@college.edu");
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(internship("Acme Systems"))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.companyName").value("Acme Systems"))
                .andExpect(jsonPath("$.internshipModeLabel").value("Hybrid")).andExpect(jsonPath("$.stipendPerMonth").value(15000.00));
        mvc.perform(get("/api/v1/student/internship-onboarding").cookie(studentACookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.workflowStatus").value("INTERNSHIP_DETAILS_COMPLETE"));
    }

    @Test void studentCanSavePartialInternshipDraftAndCompleteLater() throws Exception {
        ready(studentACookie, "A", "UID-A", "a@college.edu");
        Map<String, Object> partialDraft = new LinkedHashMap<>();
        partialDraft.put("companyName", "Draft Corp");
        partialDraft.put("companyType", "IT");
        // Supervisor details, dates, stipend, etc. are omitted
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(partialDraft)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.companyName").value("Draft Corp"))
                .andExpect(jsonPath("$.industrySupervisorName").doesNotExist());

        // Onboarding workflow status remains DIARY_ISSUED for incomplete draft
        mvc.perform(get("/api/v1/student/internship-onboarding").cookie(studentACookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.workflowStatus").value("DIARY_ISSUED"));

        // Now complete the missing details
        Map<String, Object> fullDetails = internship("Draft Corp");
        mvc.perform(put("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(fullDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.industrySupervisorName").value("Industry Supervisor"));

        // Onboarding workflow status advances to INTERNSHIP_DETAILS_COMPLETE
        mvc.perform(get("/api/v1/student/internship-onboarding").cookie(studentACookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.workflowStatus").value("INTERNSHIP_DETAILS_COMPLETE"));
    }

    @Test void iiicApprovalAllowsExactlyOneIsolatedSecondInternship() throws Exception {
        readyAndCreate(studentACookie,"A","UID-A","a@college.edu","Internship One");
        mvc.perform(post("/api/v1/student/internship-onboarding/secure?internshipNumber=2").cookie(studentACookie))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SECOND_INTERNSHIP_NOT_APPROVED"));
        assertThat(onboardings.findByStudentIdAndInternshipNumber(studentA.getId(), (short) 2)).isEmpty();
        mvc.perform(post("/api/v1/student/internship/second").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(internship("Unauthorized")))).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/student/second-internship-requests").cookie(studentACookie)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
        mvc.perform(post("/api/v1/student/internship-onboarding/secure?internshipNumber=2").cookie(studentACookie))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SECOND_INTERNSHIP_NOT_APPROVED"));
        assertThat(onboardings.findByStudentIdAndInternshipNumber(studentA.getId(), (short) 2)).isEmpty();
        Long requestId=jdbc.queryForObject("select id from second_internship_requests where student_user_id=?",Long.class,studentA.getId());
        assertThat(jdbc.queryForObject("select action_url from student_notifications where student_user_id=? and notification_type='SECOND_INTERNSHIP_REQUEST'",String.class,admin.getId()))
                .isEqualTo("/admin/second-internship-requests/"+requestId);
        mvc.perform(post("/api/v1/student/second-internship-requests").cookie(studentACookie)).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/admin/second-internship-requests").cookie(adminCookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].company").value("Internship One"));
        mvc.perform(put("/api/v1/admin/second-internship-requests/{id}",requestId).cookie(studentACookie)
                .contentType(MediaType.APPLICATION_JSON).content("{\"approved\":true}")) .andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/admin/second-internship-requests/{id}",requestId).cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON).content("{\"approved\":true}")) .andExpect(status().isOk());
        mvc.perform(get("/api/v1/admin/second-internship-requests/{id}",requestId).cookie(adminCookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED")).andExpect(jsonPath("$.studentId").value(studentA.getId()));
        assertThat(assignments.findByStudentIdAndActiveTrue(studentA.getId())).isEmpty();
        Long secondOnboardingId = onboardings.findByStudentIdAndInternshipNumber(studentA.getId(), (short) 2).orElseThrow().getId();
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(post("/api/v1/student/internship-onboarding/secure?internshipNumber=2").cookie(studentACookie))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(secondOnboardingId));
        }
        assertThat(onboardings.findAllByStudentIdOrderByInternshipNumber(studentA.getId())).hasSize(2);
        mvc.perform(get("/api/v1/admin/second-internship-requests/999999").cookie(adminCookie)).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/student/internship/second").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(internship("Internship Two")))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DIARY_REQUIRED"));
        mvc.perform(put("/api/v1/student/internship-onboarding/source?internshipNumber=2").cookie(studentACookie)
                .contentType(MediaType.APPLICATION_JSON).content("{\"source\":\"SELF\"}")).andExpect(status().isOk());
        for (DocumentType type : DocumentType.values()) {
            mvc.perform(multipart("/api/v1/student/internship-onboarding/documents/{type}?internshipNumber=2", type)
                    .file(pdf(type.name() + "_2.pdf")).cookie(studentACookie)).andExpect(status().isOk());
        }
        mvc.perform(post("/api/v1/student/internship-onboarding/diary/confirm?internshipNumber=2").cookie(studentACookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.diaryIssued").value(true));
        mvc.perform(post("/api/v1/student/internship/second").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(internship("Internship Two")))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.internshipNumber").value(2));
        mvc.perform(post("/api/v1/student/internship/second").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(internship("Duplicate")))).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/student/internship/all").cookie(studentACookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].companyName").value("Internship One"))
                .andExpect(jsonPath("$[1].companyName").value("Internship Two"));
        assertThat(details.findAllByOnboardingStudentIdOrderByOnboardingInternshipNumber(studentA.getId())).hasSize(2);
        assertThat(details.findByOnboardingStudentId(studentA.getId()).orElseThrow().getCompanyName()).isEqualTo("Internship One");

        readyAndCreate(studentBCookie,"B","UID-B","b@college.edu","Rejected Internship One");
        mvc.perform(post("/api/v1/student/second-internship-requests").cookie(studentBCookie)).andExpect(status().isCreated());
        Long rejectedId=jdbc.queryForObject("select id from second_internship_requests where student_user_id=?",Long.class,studentB.getId());
        mvc.perform(get("/api/v1/admin/second-internship-requests/{id}",rejectedId).cookie(studentBCookie)).andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/admin/second-internship-requests/{id}",rejectedId).cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON).content("{\"approved\":false,\"reason\":\"Dates overlap with the current internship\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));
        mvc.perform(get("/api/v1/student/second-internship-requests").cookie(studentBCookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("REJECTED"))
                .andExpect(jsonPath("$[0].rejectionReason").value("Dates overlap with the current internship"));
        mvc.perform(post("/api/v1/student/internship-onboarding/secure?internshipNumber=2").cookie(studentBCookie))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SECOND_INTERNSHIP_NOT_APPROVED"));
        assertThat(onboardings.findByStudentIdAndInternshipNumber(studentB.getId(), (short) 2)).isEmpty();
    }

    @Test void studentBeforeDiaryIssuedCannotCreateDetails() throws Exception {
        completeProfile(studentACookie, "A", "UID-A", "a@college.edu");
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(internship("Acme Systems"))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ONBOARDING_NOT_STARTED"));
    }

    @Test void totalWeeksIsCalculatedFromDatesAndLegacyClientValueIsOptional() throws Exception {
        ready(studentACookie, "A", "UID-A", "a@college.edu");
        Map<String,Object> data=internship("Calculated Company"); data.put("totalWeeks",9999);
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.totalWeeks").value(26));
        assertThat(details.findByOnboardingStudentId(studentA.getId()).orElseThrow().getTotalWeeks()).isEqualTo(26);
        data.remove("totalWeeks"); data.put("endDate","2027-01-08");
        mvc.perform(put("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalWeeks").value(2));
    }

    @Test void iiicDirectoryUsesSavedResumeInternshipAndWorkplaceTimestamps() throws Exception {
        ready(studentACookie,"A","UID-A","a@college.edu");
        var request=internship("Timestamp Company");
        request.put("workplace",Map.of("placeId","timestamp-place","address","Approved office address","latitude",30.733315,"longitude",76.779419));
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request))).andExpect(status().isCreated());
        var upload=mvc.perform(multipart("/api/v1/student/resume").file(pdf("timeline.pdf")).cookie(studentACookie)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var resumeId=json.readTree(upload).path("resume").path("id").asLong();
        var resumeAt=resumes.findById(resumeId).orElseThrow().getUploadedAt().toString();
        var internshipAt=details.findByOnboardingStudentId(studentA.getId()).orElseThrow().getUpdatedAt();
        var workplaceAt=locations.findAll().get(0).getUpdatedAt();
        mvc.perform(get("/api/v1/admin/students").param("search","UID-A").cookie(adminCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].resumeUploadedAt").value(resumeAt))
                .andExpect(jsonPath("$.content[0].internshipDetailsUpdatedAt").value(internshipAt.toString()))
                .andExpect(jsonPath("$.content[0].workplaceUpdatedAt").value(workplaceAt.toString()));
        mvc.perform(get("/api/v1/admin/students").param("search",studentB.getEmail()).cookie(adminCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].resumeUploadedAt").isEmpty())
                .andExpect(jsonPath("$.content[0].internshipDetailsUpdatedAt").isEmpty())
                .andExpect(jsonPath("$.content[0].workplaceUpdatedAt").isEmpty());
    }

    @Test void studentCanSaveUpdateAndClearPpoPackageOfferAmount() throws Exception {
        ready(studentACookie, "A", "UID-A", "a@college.edu");
        Map<String, Object> invalidZero = internship("PPO Zero Corp");
        invalidZero.put("fullTimeEmploymentOffered", true);
        invalidZero.put("ppoPackage", 0);
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(invalidZero)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PPO_PACKAGE"));

        Map<String, Object> invalidNegative = internship("PPO Neg Corp");
        invalidNegative.put("fullTimeEmploymentOffered", true);
        invalidNegative.put("ppoPackage", -50000);
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(invalidNegative)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.ppoPackage").value("PPO package cannot be negative"));

        Map<String, Object> offered = internship("PPO Offer Corp");
        offered.put("fullTimeEmploymentOffered", true);
        offered.put("ppoPackage", 1450000.00);
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(offered)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullTimeEmploymentOffered").value(true))
                .andExpect(jsonPath("$.ppoPackage").value(1450000.00));

        offered.put("fullTimeEmploymentOffered", false);
        offered.put("ppoPackage", 1450000.00);
        User mentor = users.save(new User("mentor.ppo@example.edu", encoder.encode("MentorPassword!23"), Role.MENTOR, true));
        var assignment = assignments.saveAndFlush(new edu.institution.ims.mentor.MentorStudentAssignment(mentor, studentA, admin, java.time.Instant.now()));
        var now = clock.instant();
        jdbc.update("insert into student_edit_permissions (student_user_id, scope, assignment_id, granted_by, granted_at, expires_at, status) values (?,?,?,?,?,?, 'ACTIVE')",
                studentA.getId(), "INTERNSHIP_DETAILS", assignment.getId(), mentor.getId(),
                java.sql.Timestamp.from(now), java.sql.Timestamp.from(now.plus(java.time.Duration.ofHours(24))));

        mvc.perform(put("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(offered)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullTimeEmploymentOffered").value(false))
                .andExpect(jsonPath("$.ppoPackage").doesNotExist());
    }

    @Test void studentRetrievesTheirInternship() throws Exception {
        readyAndCreate(studentACookie, "A", "UID-A", "a@college.edu", "Acme Systems");
        mvc.perform(get("/api/v1/student/internship").cookie(studentACookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.companyName").value("Acme Systems")).andExpect(jsonPath("$.fullTimeEmploymentOffered").value(true));
    }

    @Test void studentUpdatesTheirInternship() throws Exception {
        readyAndCreate(studentACookie, "A", "UID-A", "a@college.edu", "Acme Systems"); Map<String,Object> update = internship("Acme Systems Updated"); update.put("stipendPerMonth", 0);
        var previous = details.findByOnboardingStudentId(studentA.getId()).orElseThrow().getUpdatedAt();
        mvc.perform(put("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(update)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.companyName").value("Acme Systems Updated")).andExpect(jsonPath("$.stipendPerMonth").value(0));
        var updated = details.findByOnboardingStudentId(studentA.getId()).orElseThrow().getUpdatedAt();
        assertThat(updated).isAfter(previous);
        mvc.perform(get("/api/v1/admin/students/{id}/internship", studentA.getId()).cookie(adminCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.updatedAt").value(updated.toString()));
        assertThat(details.findByOnboardingStudentId(studentA.getId()).orElseThrow().getUpdatedAt()).isEqualTo(updated);
        update.put("endDate", "2020-01-01");
        mvc.perform(put("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(update)))
                .andExpect(status().isBadRequest());
        assertThat(details.findByOnboardingStudentId(studentA.getId()).orElseThrow().getUpdatedAt()).isEqualTo(updated);
    }

    @Test void startedInternshipCanBeEditedWithoutMentorPermission() throws Exception {
        readyAndCreate(studentACookie, "A", "UID-A", "a@college.edu", "Acme Systems");
        jdbc.update("update internship_details set start_date=?,end_date=? where id=?",
                java.time.LocalDate.now().minusDays(2), java.time.LocalDate.now().plusMonths(3),
                details.findByOnboardingStudentId(studentA.getId()).orElseThrow().getId());
        User mentor = users.save(new User("mentor.edit@example.edu", encoder.encode("MentorPassword!23"), Role.MENTOR, true));
        assignments.saveAndFlush(new edu.institution.ims.mentor.MentorStudentAssignment(mentor, studentA, admin, java.time.Instant.now()));

        Map<String,Object> update = internship("Updated Company");
        update.put("startDate", java.time.LocalDate.now().minusDays(2).toString());
        update.put("endDate", java.time.LocalDate.now().plusMonths(3).toString());

        // Student can edit started internship directly without mentor permission
        mvc.perform(put("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(update))).andExpect(status().isOk())
                .andExpect(jsonPath("$.companyName").value("Updated Company"));

        // Validation still applies
        Map<String,Object> invalid = new LinkedHashMap<>(update); invalid.put("endDate", "2020-01-01");
        mvc.perform(put("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(invalid))).andExpect(status().isBadRequest());

        // Student can edit again anytime
        update.put("companyName", "Updated Company Second Time");
        mvc.perform(put("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(update))).andExpect(status().isOk())
                .andExpect(jsonPath("$.companyName").value("Updated Company Second Time"));

        // Student can edit profile anytime
        mvc.perform(put("/api/v1/student/profile").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(profile("A", "UID-A", "a@college.edu"))))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/student/edit-permissions").cookie(studentACookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].editable").value(true));
    }

    @Test void concurrentInternshipUpdatesSucceedWithoutPermissionConflict() throws Exception {
        readyAndCreate(studentACookie, "A", "UID-A", "a@college.edu", "Acme Systems");
        Long internshipId = details.findByOnboardingStudentId(studentA.getId()).orElseThrow().getId();
        jdbc.update("update internship_details set start_date=?,end_date=? where id=?",
                java.time.LocalDate.now().minusDays(2), java.time.LocalDate.now().plusMonths(3), internshipId);
        User mentor = users.save(new User("mentor.concurrent@example.edu", encoder.encode("MentorPassword!23"), Role.MENTOR, true));
        assignments.saveAndFlush(new edu.institution.ims.mentor.MentorStudentAssignment(mentor, studentA, admin, java.time.Instant.now()));

        Map<String,Object> update = internship("Concurrent Company");
        update.put("startDate", java.time.LocalDate.now().minusDays(2).toString());
        update.put("endDate", java.time.LocalDate.now().plusMonths(3).toString());
        String body = json.writeValueAsString(update);
        var executor = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(() -> mvc.perform(put("/api/v1/student/internship").cookie(studentACookie)
                    .contentType(MediaType.APPLICATION_JSON).content(body)).andReturn().getResponse().getStatus());
            var second = executor.submit(() -> mvc.perform(put("/api/v1/student/internship").cookie(studentACookie)
                    .contentType(MediaType.APPLICATION_JSON).content(body)).andReturn().getResponse().getStatus());
            assertThat(List.of(first.get(), second.get())).containsExactly(200, 200);
        } finally { executor.shutdownNow(); }
    }


    @Test void duplicateInternshipDetailsCannotBeCreated() throws Exception {
        readyAndCreate(studentACookie, "A", "UID-A", "a@college.edu", "Acme Systems");
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(internship("Duplicate"))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INTERNSHIP_DETAILS_ALREADY_EXIST"));
        assertThat(details.count()).isEqualTo(1);
    }

    @Test void otherCompanyTypeRequiresDescription() throws Exception {
        ready(studentACookie, "A", "UID-A", "a@college.edu"); Map<String,Object> data = internship("Acme Systems"); data.put("companyType", "OTHER"); data.put("otherCompanyType", "  ");
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("OTHER_COMPANY_TYPE_REQUIRED"));
    }

    @Test void endDateMustBeAfterStartDate() throws Exception {
        ready(studentACookie, "A", "UID-A", "a@college.edu"); Map<String,Object> data = internship("Acme Systems"); data.put("endDate", "2027-01-01");
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_DATE_RANGE"));
    }

    @ParameterizedTest @ValueSource(ints = {0, -1})
    void zeroOrNegativeDurationIsRejected(int duration) throws Exception {
        ready(studentACookie, "A", "UID-A", "a@college.edu"); Map<String,Object> data = internship("Acme Systems"); data.put("durationMonths", duration); data.put("totalWeeks", duration);
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test void negativeStipendIsRejected() throws Exception {
        ready(studentACookie, "A", "UID-A", "a@college.edu"); Map<String,Object> data = internship("Acme Systems"); data.put("stipendPerMonth", -1);
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.stipendPerMonth").value("Stipend cannot be negative"));
    }

    @Test void invalidInternshipModeIsRejected() throws Exception {
        ready(studentACookie, "A", "UID-A", "a@college.edu"); Map<String,Object> data = internship("Acme Systems"); data.put("internshipMode", "FIELD");
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test void suppliedStudentIdCannotChangeSelfScopedInternship() throws Exception {
        readyAndCreate(studentACookie, "A", "UID-A", "a@college.edu", "Student A Company");
        readyAndCreate(studentBCookie, "B", "UID-B", "b@college.edu", "Student B Company");
        mvc.perform(get("/api/v1/student/internship").param("studentId", studentB.getId().toString()).cookie(studentACookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.companyName").value("Student A Company"));
    }

    @Test void adminCanViewStudentInternshipAndStudentCannotUseAdminEndpoint() throws Exception {
        readyAndCreate(studentACookie, "A", "UID-A", "a@college.edu", "Acme Systems");
        mvc.perform(get("/api/v1/admin/students/{id}/internship", studentA.getId()).cookie(adminCookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.companyName").value("Acme Systems"));
        mvc.perform(get("/api/v1/admin/students/{id}/internship", studentA.getId()).cookie(studentACookie)).andExpect(status().isForbidden());
    }

    @Test void adminStudentDetailIncludesFullLifecycle() throws Exception {
        readyAndCreate(studentACookie, "A", "UID-A", "a@college.edu", "Acme Systems");
        mvc.perform(get("/api/v1/admin/students/{id}", studentA.getId()).cookie(adminCookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.uid").value("UID-A")).andExpect(jsonPath("$.internshipOnboarding.diaryIssued").value(true))
                .andExpect(jsonPath("$.internshipOnboarding.workflowStatus").value("INTERNSHIP_DETAILS_COMPLETE"))
                .andExpect(jsonPath("$.internshipDetails.companyName").value("Acme Systems"));
    }

    @Test void laterDiaryConfirmationAndDocumentReplacementDoNotMoveWorkflowBackwards() throws Exception {
        readyAndCreate(studentACookie, "A", "UID-A", "a@college.edu", "Acme Systems");
        mvc.perform(post("/api/v1/student/internship-onboarding/diary/confirm").cookie(studentACookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.workflowStatus").value("INTERNSHIP_DETAILS_COMPLETE"));
        mvc.perform(multipart("/api/v1/student/internship-onboarding/documents/OFFER_LETTER").file(pdf("replacement.pdf")).cookie(studentACookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.workflowStatus").value("INTERNSHIP_DETAILS_COMPLETE"));
    }

    @Test void unauthenticatedUserCannotAccessInternshipData() throws Exception {
        mvc.perform(get("/api/v1/student/internship")).andExpect(status().isUnauthorized());
    }

    @Test void selectedWorkplaceIsPersistedPendingAndReturnedForCorrectStudent() throws Exception {
        ready(studentACookie, "A", "UID-A", "a@college.edu");
        Map<String,Object> data = internship("Acme Systems");
        data.put("studentId", studentB.getId());
        data.put("workplace", Map.of("placeId", "ChIJ-test-workplace", "address", "Selected workplace address", "latitude", 30.733315, "longitude", 76.779419));
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.workplace.latitude").value(30.733315))
            .andExpect(jsonPath("$.companyAddress").value("Selected workplace address"));
        mvc.perform(get("/api/v1/student/internship").cookie(studentACookie)).andExpect(status().isOk())
            .andExpect(jsonPath("$.workplace.longitude").value(76.779419));
        mvc.perform(get("/api/v1/student/internship/location").cookie(studentACookie)).andExpect(status().isOk())
            .andExpect(jsonPath("$.latitude").value(30.733315)).andExpect(jsonPath("$.longitude").value(76.779419));
        var location = locations.findAll().get(0);
        assertThat(location.getStatus()).isEqualTo(edu.institution.ims.attendance.InternshipLocationStatus.PENDING_MENTOR_APPROVAL);
        assertThat(location.getGeofenceRadiusMeters()).isEqualByComparingTo("200");
        assertThat(location.getInternship().getId()).isEqualTo(details.findByOnboardingStudentId(studentA.getId()).orElseThrow().getId());
        assertThat(details.findByOnboardingStudentId(studentB.getId())).isEmpty();
    }

    @ParameterizedTest @ValueSource(strings = {"OFFICE_REPORTING", "HYBRID"})
    void internshipCanBeRegisteredWithoutWorkplaceSelection(String mode) throws Exception {
        ready(studentACookie, "A", "UID-A", "a@college.edu");
        Map<String,Object> data = internship("Company without map registration");
        data.put("internshipMode", mode);
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(data)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.companyAddress").value(data.get("companyAddress")))
            .andExpect(jsonPath("$.workplace").doesNotExist());
        assertThat(locations.count()).isZero();
        assertThat(onboardings.findByStudentId(studentA.getId()).orElseThrow().getWorkflowStatus())
            .isEqualTo(WorkflowStatus.INTERNSHIP_DETAILS_COMPLETE);
    }

    @Test void companyAddressChangeRequiresFreshMapSelectionAndApproval() throws Exception {
        readyAndCreate(studentACookie, "A", "UID-A", "a@college.edu", "Original Company");
        var internship = details.findByOnboardingStudentId(studentA.getId()).orElseThrow();
        var location = new edu.institution.ims.attendance.InternshipLocation(internship,
                new java.math.BigDecimal("30.733315"), new java.math.BigDecimal("76.779419"),
                new java.math.BigDecimal("200"), java.time.Instant.now());
        location.selectedPlace("retained-place", "Retained historical office");
        location.confirm(admin, java.time.Instant.now()); locations.saveAndFlush(location);
        Map<String,Object> data = internship("Updated Company");
        data.put("companyAddress", "Updated company address");
        mvc.perform(put("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(data)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.companyName").value("Updated Company"))
            .andExpect(jsonPath("$.companyAddress").value("Updated company address"))
            .andExpect(jsonPath("$.workplace").doesNotExist());
        var retained = locations.findById(location.getId()).orElseThrow();
        assertThat(retained.getPlaceId()).isNull();
        assertThat(retained.getWorkplaceAddress()).isNull();
        assertThat(retained.getLatitude()).isEqualByComparingTo("30.733315");
        assertThat(retained.getLongitude()).isEqualByComparingTo("76.779419");
        assertThat(retained.getStatus()).isEqualTo(edu.institution.ims.attendance.InternshipLocationStatus.PENDING_MENTOR_APPROVAL);
        assertThat(retained.getConfirmedBy()).isNull();
    }

    @Test void invalidSelectedWorkplaceCannotBePersisted() throws Exception {
        ready(studentACookie, "A", "UID-A", "a@college.edu");
        Map<String,Object> data = internship("Acme Systems");
        data.put("workplace", Map.of("placeId", "place", "address", "Selected workplace", "latitude", 91, "longitude", 76));
        mvc.perform(post("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
            .andExpect(status().isBadRequest());
        assertThat(locations.count()).isZero(); assertThat(details.count()).isZero();
    }

    @Test void studentCannotReplaceApprovedCoordinatesButCanEditOtherDetailsAndResubmitSamePin() throws Exception {
        readyAndCreate(studentACookie, "A", "UID-A", "a@college.edu", "Original Company");
        var internship = details.findByOnboardingStudentId(studentA.getId()).orElseThrow();
        var mentor = users.save(new User("coordinate.mentor@example.edu", encoder.encode("MentorPassword!23"), Role.MENTOR, true));
        assignments.saveAndFlush(new edu.institution.ims.mentor.MentorStudentAssignment(mentor, studentA, admin, java.time.Instant.now()));
        var workplace = new edu.institution.ims.attendance.InternshipLocation(internship, new java.math.BigDecimal("30.733315"), new java.math.BigDecimal("76.779419"), new java.math.BigDecimal("200"), java.time.Instant.now());
        workplace.selectedPlace("original-place", "Original office"); workplace.review(mentor, "APPROVE", null, java.time.Instant.now()); locations.saveAndFlush(workplace);
        assertThat(locations.findByInternshipId(internship.getId()).orElseThrow().currentMentorApprovalRecorded()).isTrue();
        Map<String,Object> data = internship("Changed Company");
        data.put("workplace", Map.of("placeId", "different-place", "address", "Different workplace", "latitude", 30.9, "longitude", 76.9));
        mvc.perform(put("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("WORKPLACE_COORDINATES_LOCKED"));
        var retained = locations.findAll().get(0);
        assertThat(retained.getPlaceId()).isEqualTo("original-place");
        assertThat(retained.getLatitude()).isEqualByComparingTo("30.733315");
        assertThat(retained.getLongitude()).isEqualByComparingTo("76.779419");
        assertThat(retained.getStatus()).isEqualTo(edu.institution.ims.attendance.InternshipLocationStatus.APPROVED);
        assertThat(retained.getMentorReviewedAt()).isNotNull();
        assertThat(details.findByOnboardingStudentId(studentA.getId()).orElseThrow().getCompanyName()).isEqualTo("Original Company");

        data = internship("Changed Company");
        data.put("workplace", Map.of("placeId", "original-place", "address", "Original office", "latitude", 30.733315, "longitude", 76.779419));
        mvc.perform(put("/api/v1/student/internship").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.companyName").value("Changed Company"));
        retained = locations.findAll().get(0);
        assertThat(retained.getLatitude()).isEqualByComparingTo("30.733315");
        assertThat(retained.getLongitude()).isEqualByComparingTo("76.779419");
        assertThat(retained.getStatus()).isEqualTo(edu.institution.ims.attendance.InternshipLocationStatus.APPROVED);
        assertThat(retained.getMentorReviewedAt()).isNotNull();
    }

    @Test void submittingOrUpdatingInternshipWithPastStartDateImmediatelyBackfillsAndReconcilesAbsences() throws Exception {
        ready(studentACookie, "A", "UID-A", "a@college.edu");
        java.time.LocalDate today = InternshipLifecycle.today(clock);
        try {
            Map<String, Object> data = internship("Backfill Systems");
            data.put("startDate", today.minusDays(4).toString());
            data.put("endDate", today.plusDays(60).toString());
            data.put("workingDaysPerWeek", 7);
            data.put("workingDays", List.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"));
            mvc.perform(post("/api/v1/student/internship").cookie(studentACookie)
                            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
                    .andExpect(status().isCreated());

            String todayBody = mvc.perform(get("/api/v1/student/attendance/today").cookie(studentACookie))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            var todayJson = json.readTree(todayBody);
            today = java.time.LocalDate.parse(todayJson.path("attendanceDate").asText());
            java.time.LocalDate cutoff = todayJson.path("submissionOpen").asBoolean() ? today.minusDays(1) : today;

            long expectedSevenDayAbsent = today.minusDays(4).datesUntil(today).count() * 2;
            mvc.perform(get("/api/v1/student/attendance/summary").cookie(studentACookie))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totals.absentDays").value(expectedSevenDayAbsent));

            Map<String, Object> updated = internship("Backfill Systems");
            updated.put("startDate", today.minusDays(2).toString());
            updated.put("endDate", today.plusDays(60).toString());
            updated.put("workingDaysPerWeek", 3);
            updated.put("workingDays", List.of("MONDAY", "WEDNESDAY", "FRIDAY"));
            mvc.perform(put("/api/v1/student/internship").cookie(studentACookie)
                            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(updated)))
                    .andExpect(status().isOk());

            Set<java.time.DayOfWeek> threeDays = Set.of(java.time.DayOfWeek.MONDAY, java.time.DayOfWeek.WEDNESDAY, java.time.DayOfWeek.FRIDAY);
            long expectedThreeDayAbsent = today.minusDays(2).datesUntil(today)
                    .filter(d -> threeDays.contains(d.getDayOfWeek()))
                    .count() * 2;
            mvc.perform(get("/api/v1/student/attendance/summary").cookie(studentACookie))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totals.absentDays").value(expectedThreeDayAbsent));
        } finally {
            jdbc.update("delete from attendance_records");
        }
    }

    private User student(String email, String password) { User user = users.save(new User(email, encoder.encode(password), Role.STUDENT, true)); accounts.save(new StudentAccount(user)); return user; }
    private Cookie login(String email, String password) throws Exception { return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(new LoginRequest(email, password)))).andReturn().getResponse().getCookie("ims_auth"); }
    private void readyAndCreate(Cookie cookie, String suffix, String uid, String email, String company) throws Exception { ready(cookie, suffix, uid, email); mvc.perform(post("/api/v1/student/internship").cookie(cookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(internship(company)))).andExpect(status().isCreated()); }
    private void ready(Cookie cookie, String suffix, String uid, String email) throws Exception {
        completeProfile(cookie, suffix, uid, email); mvc.perform(post("/api/v1/student/internship-onboarding/secure").cookie(cookie)).andExpect(status().isCreated());
        mvc.perform(put("/api/v1/student/internship-onboarding/source").cookie(cookie).contentType(MediaType.APPLICATION_JSON).content("{\"source\":\"SELF\"}")).andExpect(status().isOk());
        for (DocumentType type : DocumentType.values()) mvc.perform(multipart("/api/v1/student/internship-onboarding/documents/{type}", type).file(pdf(type.name() + ".pdf")).cookie(cookie)).andExpect(status().isOk());
        mvc.perform(post("/api/v1/student/internship-onboarding/diary/confirm").cookie(cookie)).andExpect(status().isOk());
    }
    private MockMultipartFile pdf(String name) { return new MockMultipartFile("file", name, "application/pdf", "%PDF-1.4\n%%EOF".getBytes()); }
    private void completeProfile(Cookie cookie, String suffix, String uid, String instituteEmail) throws Exception { mvc.perform(post("/api/v1/student/profile").cookie(cookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(profile(suffix, uid, instituteEmail)))).andExpect(status().isCreated()); }
    private Map<String,Object> internship(String company) { Map<String,Object> data = new LinkedHashMap<>(); data.put("companyName", company); data.put("companyType", "IT"); data.put("otherCompanyType", "ignored"); data.put("companyAddress", "100 Industry Road, Chandigarh"); data.put("companyPhone", "+91 172 555 0100"); data.put("industrySupervisorName", "Industry Supervisor"); data.put("industrySupervisorDesignation", "Engineering Manager"); data.put("industrySupervisorContact", "+91 98765 40100"); data.put("durationMonths", 6); data.put("startDate", "2027-01-01"); data.put("endDate", "2027-06-30"); data.put("totalWeeks", 26); data.put("internshipMode", "HYBRID"); data.put("stipendPerMonth", 15000.00); data.put("fullTimeEmploymentOffered", true); return data; }
    private Map<String,Object> profile(String suffix, String uid, String instituteEmail) {
        Map<String,Object> p = new LinkedHashMap<>(); p.put("studentName", "Student " + suffix); p.put("branch", "COMPUTER_ENGINEERING_A"); p.put("uid", uid); p.put("rollNumber", "ROLL-" + suffix); p.put("permanentAddress", "Permanent address " + suffix); p.put("currentAddress", ""); p.put("personalEmail", "personal" + suffix.toLowerCase() + "@example.com"); p.put("instituteEmail", instituteEmail); p.put("phoneNumber", "+91 98765 43210"); p.put("guardianName", "Guardian " + suffix); p.put("guardianContact", "+91 98765 43211"); p.put("emergencyContact", "+91 98765 43212"); p.put("bloodGroup", "O+"); p.put("aadhaarNumber", "123456789012"); p.put("facultyMentorName", "Faculty Mentor"); p.put("facultyMentorContact", "+91 98765 43213"); p.put("internshipCoordinatorName", "Internship Coordinator"); p.put("internshipCoordinatorContact", "+91 98765 43214"); p.put("cdcCoordinatorName", "CDC Coordinator"); p.put("cdcCoordinatorContact", "+91 98765 43215"); p.put("academicYear", "2026-2027"); p.put("semester", 7); return p;
    }
}
