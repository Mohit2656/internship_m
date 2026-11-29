package edu.institution.ims.studentprofile;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.institution.ims.auth.LoginRequest;
import edu.institution.ims.mentor.*;
import edu.institution.ims.user.*;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.*;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import java.util.*;
import java.time.Instant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test") @ExtendWith(OutputCaptureExtension.class)
class StudentProfileIntegrationTest {
    @Autowired MockMvc mvc; @Autowired ObjectMapper json; @Autowired UserRepository users; @Autowired StudentAccountRepository accounts;
    @Autowired StudentProfileRepository profiles; @Autowired PasswordEncoder encoder;
    @Autowired MentorProfileRepository mentorProfiles; @Autowired MentorStudentAssignmentRepository assignments;
    @Autowired edu.institution.ims.academicsession.AcademicSessionService academicSessions;
    User admin; User studentA; User studentB; Cookie adminCookie; Cookie studentACookie; Cookie studentBCookie;

    @BeforeEach void setUp() throws Exception {
        profiles.deleteAll(); assignments.deleteAll(); mentorProfiles.deleteAll(); accounts.deleteAll(); users.deleteAll();
        admin = users.save(new User("incharge@example.edu", encoder.encode("AdminPassword!23"), Role.ADMIN, true));
        studentA = student("student.a@example.edu", "StudentAPassword!23"); studentB = student("student.b@example.edu", "StudentBPassword!23");
        adminCookie = login(admin.getEmail(), "AdminPassword!23"); studentACookie = login(studentA.getEmail(), "StudentAPassword!23"); studentBCookie = login(studentB.getEmail(), "StudentBPassword!23");
    }

    @Test void studentCreatesAndReloadsOwnProfile() throws Exception {
        mvc.perform(post("/api/v1/student/profile").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(profile("A", "UID-A", "a@college.edu"))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.studentName").value("Student A")).andExpect(jsonPath("$.maskedAadhaar").value("XXXX XXXX 9012"))
                .andExpect(jsonPath("$.aadhaarNumber").doesNotExist());
        mvc.perform(get("/api/v1/student/profile").cookie(studentACookie)).andExpect(status().isOk()).andExpect(jsonPath("$.uid").value("UID-A"));
        assertThat(profiles.findByUserId(studentA.getId()).orElseThrow().getAadhaarEncrypted()).doesNotContain("123456789012");
    }

    @Test void studentUpdatesOwnProfileWithoutResendingAadhaar() throws Exception {
        create(studentACookie, profile("A", "UID-A", "a@college.edu")); Map<String,Object> update = profile("A", "UID-A", "a@college.edu"); update.put("studentName", "Student A Updated"); update.put("aadhaarNumber", ""); update.put("currentCgpa", 8.75);
        mvc.perform(put("/api/v1/student/profile").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(update)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.studentName").value("Student A Updated")).andExpect(jsonPath("$.currentCgpa").value(8.75)).andExpect(jsonPath("$.maskedAadhaar").value("XXXX XXXX 9012"));
        mvc.perform(get("/api/v1/student/profile").cookie(studentACookie)).andExpect(status().isOk()).andExpect(jsonPath("$.currentCgpa").value(8.75));
    }

    @Test void activeMentorAssignmentIsReadOnlyAndOverridesSubmittedProfileValues() throws Exception {
        User mentor = users.save(new User("assigned.mentor@example.edu", encoder.encode("MentorPassword!23"), Role.MENTOR, true));
        mentorProfiles.save(new MentorProfile(mentor, "Dr. Assigned Mentor", "FAC-ASSIGNED", "Computer Engineering", "Professor", "+91 98765 40000"));
        assignments.save(new MentorStudentAssignment(mentor, studentA, admin, Instant.now()));

        mvc.perform(get("/api/v1/student/profile/prefill").cookie(studentACookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.facultyMentorName").value("Dr. Assigned Mentor"))
                .andExpect(jsonPath("$.facultyMentorContact").value("+91 98765 40000"));
        Map<String,Object> submitted = profile("A", "UID-A", "a@college.edu");
        submitted.put("facultyMentorName", "Spoofed Mentor"); submitted.put("facultyMentorContact", "+91 99999 99999");
        mvc.perform(post("/api/v1/student/profile").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(submitted)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.facultyMentorName").value("Dr. Assigned Mentor"))
                .andExpect(jsonPath("$.facultyMentorContact").value("+91 98765 40000"));
        assertThat(profiles.findByUserId(studentA.getId()).orElseThrow().getFacultyMentorName()).isEqualTo("Dr. Assigned Mentor");
    }

    @Test void currentCgpaIsOptionalAndValidatedToTwoDecimals() throws Exception {
        create(studentACookie, profile("A", "UID-A", "a@college.edu"));
        Map<String,Object> update = profile("A", "UID-A", "a@college.edu"); update.put("aadhaarNumber", ""); update.put("currentCgpa", 10.001);
        mvc.perform(put("/api/v1/student/profile").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(update)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.currentCgpa").exists());
    }

    @Test void repeatedCreateCannotCreateDuplicateProfile() throws Exception {
        create(studentACookie, profile("A", "UID-A", "a@college.edu"));
        mvc.perform(post("/api/v1/student/profile").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(profile("A", "UID-NEW", "new@college.edu"))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PROFILE_ALREADY_EXISTS"));
        assertThat(profiles.count()).isEqualTo(1);
    }

    @Test void studentIdUrlCannotRetrieveAnotherProfile() throws Exception {
        create(studentBCookie, profile("B", "UID-B", "b@college.edu"));
        mvc.perform(get("/api/v1/student/profile/" + studentB.getId()).cookie(studentACookie)).andExpect(status().isNotFound());
    }

    @Test void adminCanViewStudentListAndSearch() throws Exception {
        create(studentACookie, profile("A", "UID-A", "a@college.edu"));
        var saved = profiles.findByUserId(studentA.getId()).orElseThrow().getUpdatedAt();
        mvc.perform(get("/api/v1/admin/students").param("search", "UID-A").cookie(adminCookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].id").value(studentA.getId())).andExpect(jsonPath("$.content[0].profileStatus").value("COMPLETE"))
                .andExpect(jsonPath("$.content[0].profileLastStudentUpdatedAt").value(saved.toString()))
                .andExpect(jsonPath("$.content[0].onboardingLastStudentUpdatedAt").isEmpty());
        mvc.perform(get("/api/v1/admin/students").param("profileStatus", "INCOMPLETE").param("page", "0").param("size", "1").cookie(adminCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].id").value(studentB.getId()))
                .andExpect(jsonPath("$.content[0].profileLastStudentUpdatedAt").isEmpty())
                .andExpect(jsonPath("$.content[0].onboardingLastStudentUpdatedAt").isEmpty());
        assertThat(profiles.findByUserId(studentA.getId()).orElseThrow().getUpdatedAt()).isEqualTo(saved);
    }

    @Test void adminCanViewStudentDetails() throws Exception {
        create(studentACookie, profile("A", "UID-A", "a@college.edu"));
        mvc.perform(get("/api/v1/admin/students/" + studentA.getId()).cookie(adminCookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.uid").value("UID-A")).andExpect(jsonPath("$.profile.maskedAadhaar").value("XXXX XXXX 9012"))
                .andExpect(jsonPath("$.aadhaarNumber").value("123456789012"));
    }

    @Test void importedPersonalDetailsArePrefilledAndStudentEditableWhileAuthenticationStaysProtected() throws Exception {
        User imported = users.save(new User("imported@college.edu", encoder.encode("StudentPassword!23"), Role.STUDENT, true));
        accounts.save(new StudentAccount(imported, "Imported Student", "23001107", 7));
        Cookie importedCookie = login(imported.getEmail(), "StudentPassword!23");
        mvc.perform(get("/api/v1/student/profile/prefill").cookie(importedCookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").value("Imported Student")).andExpect(jsonPath("$.semester").value(7))
                .andExpect(jsonPath("$.uid").value("23001107")).andExpect(jsonPath("$.instituteEmail").value("imported@college.edu"))
                .andExpect(jsonPath("$.branch").value("COMPUTER_ENGINEERING_A"))
                .andExpect(jsonPath("$.readOnlyFields", org.hamcrest.Matchers.containsInAnyOrder("semester", "facultyMentorName", "facultyMentorContact")));

        Map<String,Object> submitted = profile("Imported", "changed-uid", "changed@college.edu"); submitted.put("branch", "COMPUTER_ENGINEERING_B"); submitted.put("semester", 4);
        mvc.perform(post("/api/v1/student/profile").cookie(importedCookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(submitted)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.uid").value("changed-uid")).andExpect(jsonPath("$.rollNumber").value("changed-uid"))
                .andExpect(jsonPath("$.instituteEmail").value("changed@college.edu")).andExpect(jsonPath("$.branch").value("COMPUTER_ENGINEERING_B"))
                .andExpect(jsonPath("$.studentName").value("Student Imported")).andExpect(jsonPath("$.semester").value(7));

        submitted.put("uid", "another-uid"); submitted.put("instituteEmail", "another@college.edu"); submitted.put("branch", "COMPUTER_ENGINEERING_A"); submitted.put("aadhaarNumber", "");
        submitted.put("studentName", "Manipulated Name"); submitted.put("semester", 8); submitted.put("personalEmail", "updated@example.com");
        submitted.put("phoneNumber", "+91 98765 43219"); submitted.put("currentAddress", "Updated internship address");
        mvc.perform(put("/api/v1/student/profile").cookie(importedCookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(submitted)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.uid").value("another-uid")).andExpect(jsonPath("$.rollNumber").value("another-uid"))
                .andExpect(jsonPath("$.instituteEmail").value("another@college.edu")).andExpect(jsonPath("$.branch").value("COMPUTER_ENGINEERING_A"))
                .andExpect(jsonPath("$.studentName").value("Manipulated Name")).andExpect(jsonPath("$.semester").value(7))
                .andExpect(jsonPath("$.personalEmail").value("updated@example.com")).andExpect(jsonPath("$.phoneNumber").value("+91 98765 43219"))
                .andExpect(jsonPath("$.currentAddress").value("Updated internship address"));

        String studentBody = mvc.perform(get("/api/v1/student/profile").cookie(importedCookie)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(studentBody).contains("Manipulated Name").contains("another@college.edu");
        assertThat(users.findById(imported.getId()).orElseThrow().getEmail()).isEqualTo("imported@college.edu");
        login("imported@college.edu", "StudentPassword!23");
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new LoginRequest("another@college.edu", "StudentPassword!23"))))
                .andExpect(status().isUnauthorized());
        assertThat(studentBody).doesNotContain("123456789012");
        assertThat(profiles.findByUserId(imported.getId()).orElseThrow().getAadhaarEncrypted()).doesNotContain("123456789012");
        mvc.perform(get("/api/v1/admin/students/" + imported.getId()).cookie(adminCookie)).andExpect(status().isOk()).andExpect(jsonPath("$.aadhaarNumber").value("123456789012"));
        User mentor = users.save(new User("mentor@example.edu", encoder.encode("MentorPassword!23"), Role.MENTOR, true));
        mvc.perform(get("/api/v1/admin/students/" + imported.getId()).cookie(login(mentor.getEmail(), "MentorPassword!23"))).andExpect(status().isForbidden());
    }

    @Test void bootstrapAccountsKeepPrefilledNameAndEmailEditableAndSaveBranchSection() throws Exception {
        mvc.perform(get("/api/v1/student/profile/prefill").cookie(studentACookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.instituteEmail").value(studentA.getEmail()))
                .andExpect(jsonPath("$.readOnlyFields", org.hamcrest.Matchers.containsInAnyOrder("facultyMentorName", "facultyMentorContact")));
        Map<String,Object> submitted = profile("A", "LEGACY-UID", "manipulated@college.edu"); submitted.put("branch", "COMPUTER_ENGINEERING_B"); submitted.put("semester", 6);
        mvc.perform(post("/api/v1/student/profile").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(submitted)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.uid").value("LEGACY-UID"))
                .andExpect(jsonPath("$.instituteEmail").value("manipulated@college.edu")).andExpect(jsonPath("$.branch").value("COMPUTER_ENGINEERING_B"))
                .andExpect(jsonPath("$.studentName").value("Student A")).andExpect(jsonPath("$.semester").value(6));
        submitted.put("studentName", "Student A Updated"); submitted.put("semester", 8); submitted.put("uid", "CHANGED-UID"); submitted.put("aadhaarNumber", "");
        mvc.perform(put("/api/v1/student/profile").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(submitted)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.studentName").value("Student A Updated")).andExpect(jsonPath("$.semester").value(8))
                .andExpect(jsonPath("$.uid").value("CHANGED-UID")).andExpect(jsonPath("$.rollNumber").value("CHANGED-UID"))
                .andExpect(jsonPath("$.instituteEmail").value("manipulated@college.edu"));
        assertThat(accounts.findByUserId(studentA.getId()).orElseThrow().getUid()).isEqualTo("CHANGED-UID");
    }

    @Test void existingInstitutionalProfileValuesArePreservedWhenAccountPrefillDiffers() throws Exception {
        User imported = users.save(new User("imported@college.edu", encoder.encode("StudentPassword!23"), Role.STUDENT, true));
        accounts.save(new StudentAccount(imported, "Institutional Name", "IMPORTED-UID", 7));
        Cookie cookie = login(imported.getEmail(), "StudentPassword!23"); create(cookie, profile("Imported", "submitted-uid", "submitted@college.edu"));
        StudentProfile saved = profiles.findByUserId(imported.getId()).orElseThrow();
        saved.apply("Existing Name", Branch.COMPUTER_ENGINEERING_B, "EXISTING-UID", saved.getRollNumber(), saved.getPermanentAddress(), saved.getCurrentAddress(),
                saved.getPersonalEmail(), "existing@college.edu", saved.getPhoneNumber(), saved.getGuardianName(), saved.getGuardianContact(), saved.getEmergencyContact(),
                saved.getBloodGroup(), saved.getFacultyMentorName(), saved.getFacultyMentorContact(), saved.getInternshipCoordinatorName(), saved.getInternshipCoordinatorContact(),
                saved.getCdcCoordinatorName(), saved.getCdcCoordinatorContact(), saved.getAcademicYear(), 8);
        profiles.saveAndFlush(saved);
        mvc.perform(get("/api/v1/student/profile/prefill").cookie(cookie)).andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").value("Existing Name")).andExpect(jsonPath("$.uid").value("EXISTING-UID"))
                .andExpect(jsonPath("$.instituteEmail").value("existing@college.edu")).andExpect(jsonPath("$.branch").value("COMPUTER_ENGINEERING_B"))
                .andExpect(jsonPath("$.semester").value(8));
        Map<String,Object> update = profile("Replacement", "replacement-uid", "replacement@college.edu"); update.remove("branch"); update.put("phoneNumber", "+91 98765 43219");
        mvc.perform(put("/api/v1/student/profile").cookie(cookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(update)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.studentName").value("Student Replacement")).andExpect(jsonPath("$.uid").value("replacement-uid"))
                .andExpect(jsonPath("$.rollNumber").value("replacement-uid"))
                .andExpect(jsonPath("$.instituteEmail").value("replacement@college.edu")).andExpect(jsonPath("$.branch").value("COMPUTER_ENGINEERING_B"))
                .andExpect(jsonPath("$.semester").value(8)).andExpect(jsonPath("$.phoneNumber").value("+91 98765 43219"));
        assertThat(users.findById(imported.getId()).orElseThrow().getEmail()).isEqualTo("imported@college.edu");
        assertThat(accounts.findByUserId(imported.getId()).orElseThrow().getUid()).isEqualTo("replacement-uid");
    }

    @Test void studentCannotAccessAdminStudentEndpoint() throws Exception {
        mvc.perform(get("/api/v1/admin/students").cookie(studentACookie)).andExpect(status().isForbidden());
    }

    @Test void duplicateUidIsRejected() throws Exception {
        create(studentACookie, profile("A", "SAME-UID", "a@college.edu"));
        mvc.perform(post("/api/v1/student/profile").cookie(studentBCookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(profile("B", "SAME-UID", "b@college.edu"))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE_UID"));
    }

    @Test void institutionalEmailMustBeUniqueAcrossProfilesAndLoginAccounts() throws Exception {
        create(studentACookie, profile("A", "UID-A", "shared@college.edu"));
        mvc.perform(post("/api/v1/student/profile").cookie(studentBCookie).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(profile("B", "UID-B", "SHARED@college.edu"))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE_INSTITUTE_EMAIL"));

        mvc.perform(post("/api/v1/student/profile").cookie(studentBCookie).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(profile("B", "UID-B", admin.getEmail()))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE_INSTITUTE_EMAIL"));
    }

    @Test void invalidEmailIsRejected() throws Exception {
        Map<String,Object> data = profile("A", "UID-A", "invalid-email");
        mvc.perform(post("/api/v1/student/profile").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.instituteEmail").value("Institute email format is invalid"));
    }

    @Test void invalidPhoneIsRejected() throws Exception {
        Map<String,Object> data = profile("A", "UID-A", "a@college.edu"); data.put("phoneNumber", "123");
        mvc.perform(post("/api/v1/student/profile").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.phoneNumber").value("Phone number format is invalid"));
    }

    @Test void summaryDoesNotExposeSensitiveFields() throws Exception {
        create(studentACookie, profile("A", "UID-A", "a@college.edu"));
        String body = mvc.perform(get("/api/v1/admin/students").cookie(adminCookie)).andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContainIgnoringCase("aadhaar").doesNotContainIgnoringCase("bloodGroup").doesNotContainIgnoringCase("permanentAddress").doesNotContainIgnoringCase("guardian");
    }

    @Test void aadhaarIsNotLogged(CapturedOutput output) throws Exception {
        create(studentACookie, profile("A", "UID-A", "a@college.edu")); assertThat(output.getAll()).doesNotContain("123456789012");
    }

    @Test void studentSavesPartiallyCompletedProfileAndCompletesMissingLater() throws Exception {
        Map<String, Object> partial = new LinkedHashMap<>();
        partial.put("studentName", "Student Partial");
        partial.put("uid", "PARTIAL-UID");
        partial.put("instituteEmail", "partial@college.edu");
        partial.put("personalEmail", "partial.personal@example.com");
        partial.put("phoneNumber", "+91 98765 43210");
        partial.put("bloodGroup", "B+");

        // Saving partially completed profile without requiring every field
        mvc.perform(post("/api/v1/student/profile").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(partial)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentName").value("Student Partial"))
                .andExpect(jsonPath("$.uid").value("PARTIAL-UID"))
                .andExpect(jsonPath("$.instituteEmail").value("partial@college.edu"))
                .andExpect(jsonPath("$.personalEmail").value("partial.personal@example.com"))
                .andExpect(jsonPath("$.phoneNumber").value("+91 98765 43210"))
                .andExpect(jsonPath("$.bloodGroup").value("B+"))
                .andExpect(jsonPath("$.permanentAddress").isEmpty())
                .andExpect(jsonPath("$.profileStatus").value("INCOMPLETE"));

        // Reopening the profile and retrieving saved partial data
        mvc.perform(get("/api/v1/student/profile").cookie(studentACookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").value("Student Partial"))
                .andExpect(jsonPath("$.phoneNumber").value("+91 98765 43210"))
                .andExpect(jsonPath("$.bloodGroup").value("B+"));

        // Editing other fields preserves previously saved values
        Map<String, Object> update = new LinkedHashMap<>();
        update.put("permanentAddress", "123 Campus Road");
        update.put("guardianName", "Guardian Name");
        update.put("guardianContact", "+91 98765 43211");
        update.put("emergencyContact", "+91 98765 43212");

        mvc.perform(put("/api/v1/student/profile").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").value("Student Partial")) // preserved
                .andExpect(jsonPath("$.uid").value("PARTIAL-UID")) // preserved
                .andExpect(jsonPath("$.phoneNumber").value("+91 98765 43210")) // preserved
                .andExpect(jsonPath("$.bloodGroup").value("B+")) // preserved
                .andExpect(jsonPath("$.permanentAddress").value("123 Campus Road")) // updated
                .andExpect(jsonPath("$.guardianName").value("Guardian Name")); // updated
    }

    @Test void studentEditsDisplayedMentorInfoWithoutSilentlyChangingOfficialAssignment() throws Exception {
        User mentor = users.save(new User("official.mentor@example.edu", encoder.encode("MentorPassword!23"), Role.MENTOR, true));
        mentorProfiles.save(new MentorProfile(mentor, "Dr. Official Mentor", "FAC-OFFICIAL", "Computer Engineering", "Professor", "+91 98765 40001"));
        assignments.save(new MentorStudentAssignment(mentor, studentA, admin, Instant.now()));

        create(studentACookie, profile("A", "UID-A", "a@college.edu"));

        Map<String, Object> update = profile("A", "UID-A", "a@college.edu");
        update.put("facultyMentorName", "Student Edited Mentor Name");
        update.put("facultyMentorContact", "+91 91111 22222");

        mvc.perform(put("/api/v1/student/profile").cookie(studentACookie).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.facultyMentorName").value("Dr. Official Mentor"))
                .andExpect(jsonPath("$.facultyMentorContact").value("+91 98765 40001"));

        // Ensure official assignment was not altered
        assertThat(assignments.findByStudentIdAndActiveTrue(studentA.getId()).orElseThrow().getMentor().getId())
                .isEqualTo(mentor.getId());
    }

    private User student(String email, String password) {
        User user = new User(email, encoder.encode(password), Role.STUDENT, true);
        Long activeSession = academicSessions.activeId();
        if (activeSession != null) user.assignAcademicSession(activeSession);
        users.save(user);
        accounts.save(new StudentAccount(user));
        return user;
    }
    private Cookie login(String email, String password) throws Exception { return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(new LoginRequest(email, password)))).andReturn().getResponse().getCookie("ims_auth"); }
    private void create(Cookie cookie, Map<String,Object> data) throws Exception { mvc.perform(post("/api/v1/student/profile").cookie(cookie).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data))).andExpect(status().isCreated()); }
    private Map<String,Object> profile(String suffix, String uid, String instituteEmail) {
        Map<String,Object> p = new LinkedHashMap<>(); p.put("studentName", "Student " + suffix); p.put("branch", "COMPUTER_ENGINEERING_A"); p.put("uid", uid); p.put("rollNumber", "ROLL-" + suffix);
        p.put("permanentAddress", "Permanent address " + suffix); p.put("currentAddress", ""); p.put("personalEmail", "personal" + suffix.toLowerCase() + "@example.com"); p.put("instituteEmail", instituteEmail);
        p.put("phoneNumber", "+91 98765 43210"); p.put("guardianName", "Guardian " + suffix); p.put("guardianContact", "+91 98765 43211"); p.put("emergencyContact", "+91 98765 43212");
        p.put("bloodGroup", "O+"); p.put("aadhaarNumber", "123456789012"); p.put("facultyMentorName", "Faculty Mentor"); p.put("facultyMentorContact", "+91 98765 43213");
        p.put("internshipCoordinatorName", "Internship Coordinator"); p.put("internshipCoordinatorContact", "+91 98765 43214"); p.put("cdcCoordinatorName", "CDC Coordinator"); p.put("cdcCoordinatorContact", "+91 98765 43215");
        p.put("academicYear", "2026-2027"); p.put("semester", 7); return p;
    }
}
