package edu.institution.ims.googledrive;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.institution.ims.attendance.*;
import edu.institution.ims.auth.LoginRequest;
import edu.institution.ims.internship.*;
import edu.institution.ims.mentor.MentorProfile;
import edu.institution.ims.mentor.MentorProfileRepository;
import edu.institution.ims.mentor.MentorStudentAssignment;
import edu.institution.ims.mentor.MentorStudentAssignmentRepository;
import edu.institution.ims.studentprofile.StudentProfile;
import edu.institution.ims.studentprofile.StudentProfileRepository;
import edu.institution.ims.user.*;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "app.google-drive.client-id=test-client-id",
        "app.google-drive.client-secret=test-client-secret",
        "app.google-drive.redirect-uri=http://localhost:3010/api/v1/admin/google-drive/oauth/callback"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ContextConfiguration(classes = {edu.institution.ims.ImsApplication.class, GoogleDriveIntegrationTest.MockDriveConfig.class})
class GoogleDriveIntegrationTest {

    @TestConfiguration
    static class MockDriveConfig {
        @Bean
        @Primary
        InMemoryGoogleDriveClient mockGoogleDriveClient() {
            return new InMemoryGoogleDriveClient();
        }
    }

    static class InMemoryGoogleDriveClient implements GoogleDriveClient {
        final Map<String, String> folders = new ConcurrentHashMap<>();
        final Map<String, byte[]> files = new ConcurrentHashMap<>();
        final Map<String, String> fileParents = new ConcurrentHashMap<>();
        final Map<String, String> fileNames = new ConcurrentHashMap<>();
        final Map<String, String> fileOwners = new ConcurrentHashMap<>(); // fileId -> token
        final Map<String, DriveStorageQuota> quotasByToken = new ConcurrentHashMap<>();
        final Set<String> fullTokens = ConcurrentHashMap.newKeySet();
        final AtomicInteger seq = new AtomicInteger(1);
        final AtomicBoolean failNextUpload = new AtomicBoolean(false);

        void reset() {
            folders.clear();
            files.clear();
            fileParents.clear();
            fileNames.clear();
            fileOwners.clear();
            quotasByToken.clear();
            fullTokens.clear();
            seq.set(1);
            failNextUpload.set(false);
        }

        @Override
        public OAuthTokens exchangeCode(String code, String redirectUri) {
            String email = code.contains("acct2") ? "drive2@college.edu" : "drive1@college.edu";
            return new OAuthTokens("access-" + code, "refresh-" + code, Instant.now().plusSeconds(3600), email);
        }

        @Override
        public OAuthTokens refreshAccessToken(String refreshToken) {
            String suffix = refreshToken != null && refreshToken.startsWith("refresh-") ? refreshToken.substring(8) : "refreshed";
            return new OAuthTokens("access-" + suffix, refreshToken, Instant.now().plusSeconds(3600), "drive@college.edu");
        }

        @Override
        public DriveFolderInfo verifyFolderAccess(String accessToken, String folderId) {
            if ("bad-folder".equals(folderId)) {
                throw new GoogleDriveException(HttpStatus.BAD_GATEWAY, "DRIVE_ACCESS_DENIED", "Folder not accessible");
            }
            return new DriveFolderInfo(folderId, "Root-" + folderId, true);
        }

        @Override
        public DriveStorageQuota fetchStorageQuota(String accessToken) {
            return quotasByToken.getOrDefault(accessToken,
                    new DriveStorageQuota(100_000_000L, 10_000_000L, 10_000_000L, false));
        }

        @Override
        public String findOrCreateFolder(String accessToken, String parentFolderId, String folderName) {
            String key = parentFolderId + "/" + folderName;
            return folders.computeIfAbsent(key, k -> "drv-fld-" + seq.getAndIncrement());
        }

        @Override
        public DriveFileResult uploadFile(String accessToken, String parentFolderId, String fileName, String mimeType, byte[] content) {
            if (fullTokens.contains(accessToken)) {
                throw new GoogleDriveException(HttpStatus.INSUFFICIENT_STORAGE, "DRIVE_QUOTA_EXCEEDED", "Google Drive storage quota exceeded", false);
            }
            if (failNextUpload.compareAndSet(true, false)) {
                throw new GoogleDriveException(HttpStatus.SERVICE_UNAVAILABLE, "DRIVE_TRANSIENT", "Simulated transient 503 from Google Drive", true);
            }
            String fileId = "drv-file-" + seq.getAndIncrement();
            files.put(fileId, content);
            fileParents.put(fileId, parentFolderId);
            fileNames.put(fileId, fileName);
            fileOwners.put(fileId, accessToken);
            return new DriveFileResult(fileId, fileName, content.length);
        }

        @Override
        public byte[] downloadFile(String accessToken, String fileId) {
            String owner = fileOwners.get(fileId);
            if (owner != null && !owner.equals(accessToken)) {
                throw new GoogleDriveException(HttpStatus.FORBIDDEN, "DRIVE_WRONG_ACCOUNT", "File belongs to another Google account");
            }
            byte[] data = files.get(fileId);
            if (data == null) throw new GoogleDriveException(HttpStatus.NOT_FOUND, "DRIVE_NOT_FOUND", "Not found: " + fileId);
            return data;
        }
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;
    @Autowired InMemoryGoogleDriveClient driveClient;
    @Autowired GoogleDriveConfigService configService;
    @Autowired AttendanceDriveArchiveService archiveService;
    @Autowired AcademicSessionDriveConfigRepository driveConfigRepo;
    @Autowired StudentDriveFolderRepository studentFolderRepo;
    @Autowired AttendanceEvidenceArchiveRepository archiveRepo;
    @Autowired UserRepository users;
    @Autowired StudentAccountRepository studentAccounts;
    @Autowired StudentProfileRepository studentProfiles;
    @Autowired MentorProfileRepository mentorProfiles;
    @Autowired MentorStudentAssignmentRepository assignments;
    @Autowired InternshipOnboardingRepository onboardings;
    @Autowired InternshipDetailsRepository internships;
    @Autowired AttendanceRepository attendanceRepo;

    Long session1Id;
    Long session2Id;
    User admin;
    User mentorA;
    User mentorOther;
    User studentS1;
    User studentS2;
    Cookie adminCookie;
    Cookie mentorACookie;
    Cookie mentorOtherCookie;
    Cookie studentCookie;

    @BeforeEach
    void setup() throws Exception {
        driveClient.reset();
        jdbc.execute("SET REFERENTIAL_INTEGRITY FALSE");
        for (String table : List.of(
                "attendance_evidence_archives", "student_drive_folders", "academic_session_drive_configs",
                "attendance_evidence", "attendance_records", "mentor_student_assignments",
                "internship_details", "internship_onboarding", "student_profiles",
                "student_accounts", "mentor_profiles", "users", "academic_session_settings", "academic_sessions"
        )) {
            jdbc.execute("DELETE FROM " + table);
        }
        jdbc.execute("SET REFERENTIAL_INTEGRITY TRUE");

        session1Id = insertSession("2026-2027", LocalDate.of(2026, 7, 1), LocalDate.of(2027, 6, 30), true);
        session2Id = insertSession("2027-2028", LocalDate.of(2027, 7, 1), LocalDate.of(2028, 6, 30), false);

        admin = createUser("admin.drive@college.edu", "AdminPass!123", Role.ADMIN);
        mentorA = createMentor("mentor.a@college.edu", "MentorPass!123", "Dr. A", "MTR001");
        mentorOther = createMentor("mentor.other@college.edu", "MentorPass!123", "Dr. Other", "MTR002");
        studentS1 = createStudent("stu.s1@college.edu", "StudentPass!123", "Student One", "23BCS1001", session1Id);
        studentS2 = createStudent("stu.s2@college.edu", "StudentPass!123", "Student Two", "24BCS2001", session2Id);

        adminCookie = login("admin.drive@college.edu", "AdminPass!123");
        mentorACookie = login("mentor.a@college.edu", "MentorPass!123");
        mentorOtherCookie = login("mentor.other@college.edu", "MentorPass!123");
        studentCookie = login("stu.s1@college.edu", "StudentPass!123");
    }

    @Test
    void sessionDriveConfigRejectsDuplicateFolderAndConnectsIndependently() throws Exception {
        mvc.perform(put("/api/v1/admin/academic-sessions/" + session1Id + "/drive")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderUrl\":\"https://drive.google.com/drive/folders/folder-sess-1?usp=sharing\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rootFolderId").value("folder-sess-1"))
                .andExpect(jsonPath("$.connectionStatus").value("NOT_CONNECTED"));

        mvc.perform(put("/api/v1/admin/academic-sessions/" + session2Id + "/drive")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderUrl\":\"https://drive.google.com/drive/folders/folder-sess-1\"}"))
                .andExpect(status().isConflict());

        mvc.perform(put("/api/v1/admin/academic-sessions/" + session2Id + "/drive")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderUrl\":\"https://drive.google.com/drive/folders/folder-sess-2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rootFolderId").value("folder-sess-2"));

        String url1 = mvc.perform(get("/api/v1/admin/academic-sessions/" + session1Id + "/drive/oauth-url")
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String state1 = extractQueryParam(json.readTree(url1).get("url").asText(), "state");
        configService.handleOAuthCallback("code-s1", state1, null);

        mvc.perform(post("/api/v1/admin/academic-sessions/" + session1Id + "/drive/test")
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.connectionStatus").value("CONNECTED"))
                .andExpect(jsonPath("$.connectedEmail").value("drive1@college.edu"));

        mvc.perform(get("/api/v1/admin/academic-sessions/" + session1Id + "/drive")
                        .cookie(studentCookie))
                .andExpect(status().isForbidden());
    }

    @Test
    void multipleDrivesQuotaWarningsFailoverPendingQueueAndHistoricalRetrieval() throws Exception {
        // Add Drive 1 (Primary, 85% used -> WARNING_80) and Drive 2 (Secondary, 92% used -> URGENT_90)
        driveClient.quotasByToken.put("access-d1-acct1",
                new GoogleDriveClient.DriveStorageQuota(1000L, 850L, 850L, false));
        driveClient.quotasByToken.put("access-d2-acct2",
                new GoogleDriveClient.DriveStorageQuota(1000L, 920L, 920L, false));

        var d1 = addAndConnectDrive(session1Id, "Primary Drive 1", "multi-root-folder-1", "d1-acct1");
        var d2 = addAndConnectDrive(session1Id, "Overflow Drive 2", "multi-root-folder-2", "d2-acct2");

        mvc.perform(get("/api/v1/admin/academic-sessions/" + session1Id + "/drives")
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].primary").value(true))
                .andExpect(jsonPath("$[0].storageWarningLevel").value("WARNING_80"))
                .andExpect(jsonPath("$[0].connectedEmail").value("drive1@college.edu"))
                .andExpect(jsonPath("$[1].primary").value(false))
                .andExpect(jsonPath("$[1].storageWarningLevel").value("URGENT_90"))
                .andExpect(jsonPath("$[1].connectedEmail").value("drive2@college.edu"));

        // Institutional unavailable quota handling on session 2
        driveClient.quotasByToken.put("access-d3-acct1",
                new GoogleDriveClient.DriveStorageQuota(null, 5000L, 5000L, true));
        addAndConnectDrive(session2Id, "Institutional Drive", "multi-root-folder-inst", "d3-acct1");
        mvc.perform(get("/api/v1/admin/academic-sessions/" + session2Id + "/drives")
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].quotaUnavailable").value(true))
                .andExpect(jsonPath("$[0].storageWarningLevel").value("UNAVAILABLE"));

        // Upload 1st evidence to Primary Drive 1
        InternshipDetails i1 = createInternship(studentS1, 1, "Acme Corp");
        assignments.saveAndFlush(new MentorStudentAssignment(mentorA, studentS1, admin, Instant.now()));
        AttendanceRecord att1 = createAttendance(studentS1, i1, LocalDate.of(2026, 9, 20),
                AttendanceResult.PRESENT, VerificationStatus.VERIFIED, AttendanceSubmissionType.PHYSICAL_CAPTURE);
        byte[] photo1 = "photo-on-drive-1".getBytes(StandardCharsets.UTF_8);
        archiveService.enqueueGeotaggedSubmission(att1, null, photo1, "p1.jpg", "image/jpeg");
        waitForAllUploaded(1, 5_000);

        AttendanceEvidenceArchive arch1 = archiveRepo.findAllByAttendanceIdOrderByIdAsc(att1.getId()).get(0);
        assertThat(arch1.getDriveConfigId()).isEqualTo(d1.id());

        // Attempting to delete Drive 1 with historical evidence must fail with 409
        mvc.perform(delete("/api/v1/admin/academic-sessions/" + session1Id + "/drives/" + d1.id())
                        .cookie(adminCookie))
                .andExpect(status().isConflict());

        // Simulate Drive 1 becoming full on next upload -> automatic failover to Drive 2
        driveClient.fullTokens.add("access-d1-acct1");
        AttendanceRecord att2 = createAttendance(studentS1, i1, LocalDate.of(2026, 9, 21),
                AttendanceResult.PRESENT, VerificationStatus.VERIFIED, AttendanceSubmissionType.PHYSICAL_CAPTURE);
        byte[] photo2 = "photo-on-drive-2".getBytes(StandardCharsets.UTF_8);
        archiveService.enqueueGeotaggedSubmission(att2, null, photo2, "p2.jpg", "image/jpeg");
        waitForAllUploaded(2, 5_000);

        AttendanceEvidenceArchive arch2 = archiveRepo.findAllByAttendanceIdOrderByIdAsc(att2.getId()).get(0);
        assertThat(arch2.getDriveConfigId()).isEqualTo(d2.id());
        assertThat(driveClient.folders.get("multi-root-folder-2/23BCS1001")).isNotNull();

        // Previous photograph on Drive 1 must STILL be downloadable using Drive 1's own OAuth token!
        mvc.perform(get("/api/v1/mentor/attendance/evidence/" + arch1.getId() + "/content")
                        .cookie(mentorACookie))
                .andExpect(status().isOk())
                .andExpect(content().bytes(photo1));

        // Now mark Drive 2 full as well -> all Drives full -> att3 stays safely PENDING
        driveClient.fullTokens.add("access-d2-acct2");
        AttendanceRecord att3 = createAttendance(studentS1, i1, LocalDate.of(2026, 9, 22),
                AttendanceResult.PRESENT, VerificationStatus.VERIFIED, AttendanceSubmissionType.PHYSICAL_CAPTURE);
        byte[] photo3 = "queued-when-all-full".getBytes(StandardCharsets.UTF_8);
        archiveService.enqueueGeotaggedSubmission(att3, null, photo3, "p3.jpg", "image/jpeg");
        Thread.sleep(350);

        AttendanceEvidenceArchive arch3 = archiveRepo.findAllByAttendanceIdOrderByIdAsc(att3.getId()).get(0);
        assertThat(arch3.getUploadStatus()).isEqualTo(ArchiveUploadStatus.PENDING);
        assertThat(arch3.getLocalStorageKey()).isNotNull();

        mvc.perform(get("/api/v1/admin/google-drive/monitoring")
                        .param("sessionId", String.valueOf(session1Id))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allDrivesFull").value(true))
                .andExpect(jsonPath("$.pendingUploads").value(1));

        // Connect Drive 3 -> pending upload automatically recovers and uploads without student resubmission!
        driveClient.quotasByToken.put("access-d3-new",
                new GoogleDriveClient.DriveStorageQuota(100_000_000L, 0L, 0L, false));
        var d3 = addAndConnectDrive(session1Id, "Drive 3 Fresh", "multi-root-folder-3", "d3-new");
        waitForAllUploaded(3, 8_000);

        arch3 = archiveRepo.findById(arch3.getId()).orElseThrow();
        assertThat(arch3.getUploadStatus()).isEqualTo(ArchiveUploadStatus.UPLOADED);
        assertThat(arch3.getDriveConfigId()).isEqualTo(d3.id());

        // Simulate backend restart with a stale UPLOADING row -> recovery completes it
        AttendanceRecord att4 = createAttendance(studentS1, i1, LocalDate.of(2026, 9, 23),
                AttendanceResult.PRESENT, VerificationStatus.VERIFIED, AttendanceSubmissionType.PHYSICAL_CAPTURE);
        archiveService.enqueueGeotaggedSubmission(att4, null, "restart-bytes".getBytes(StandardCharsets.UTF_8), "p4.jpg", "image/jpeg");
        waitForAllUploaded(4, 5_000);
        AttendanceEvidenceArchive arch4 = archiveRepo.findAllByAttendanceIdOrderByIdAsc(att4.getId()).get(0);
        jdbc.update("UPDATE attendance_evidence_archives SET upload_status = 'UPLOADING', drive_file_id = NULL, local_storage_key = ? WHERE id = ?",
                createTempKey("restart-bytes"), arch4.getId());
        jdbc.update("UPDATE attendance_evidence_archives SET updated_at = ? WHERE id = ?",
                java.sql.Timestamp.from(Instant.now().minusSeconds(600)), arch4.getId());
        archiveService.retryPendingAndRecoverStale();
        waitForAllUploaded(5, 5_000);
    }

    @Test
    void stampsCompressesCameraPhotoCreatesDualInternshipFoldersAndEnforcesRbac() throws Exception {
        addAndConnectDrive(session1Id, "S1 Primary", "root-folder-s1", "s1-acct");
        addAndConnectDrive(session2Id, "S2 Primary", "root-folder-s2", "s2-acct");

        InternshipDetails i1 = createInternship(studentS1, 1, "Acme Corp");
        InternshipDetails i2 = createInternship(studentS1, 2, "Beta Labs");
        InternshipDetails s2Intern = createInternship(studentS2, 1, "Gamma Inc");
        assignments.saveAndFlush(new MentorStudentAssignment(mentorA, studentS1, admin, Instant.now()));

        AttendanceRecord att1 = createAttendance(studentS1, i1, LocalDate.of(2026, 9, 21),
                AttendanceResult.PRESENT, VerificationStatus.VERIFIED, AttendanceSubmissionType.PHYSICAL_CAPTURE);
        AttendanceRecord att2 = createAttendance(studentS1, i2, LocalDate.of(2026, 9, 21),
                AttendanceResult.PRESENT, VerificationStatus.VERIFIED, AttendanceSubmissionType.PHYSICAL_CAPTURE);
        AttendanceRecord attS2 = createAttendance(studentS2, s2Intern, LocalDate.of(2027, 9, 10),
                AttendanceResult.PRESENT, VerificationStatus.VERIFIED, AttendanceSubmissionType.REMOTE_CAPTURE);

        byte[] largeNoisyJpeg = generateNoisyJpeg(1600, 1200);
        archiveService.enqueueCameraSubmission(att1, null, largeNoisyJpeg, "LIVE_CAMERA", EvidenceKind.CAMERA_PHOTO);

        byte[] geotagOriginal = generateNoisyJpeg(800, 600);
        archiveService.enqueueGeotaggedSubmission(att2, null, geotagOriginal, "photo.jpg", "image/jpeg");

        archiveService.enqueueOnlineWorkSummaryAndAttachment(attS2, null,
                "Built the automated Drive archival pipeline and verified retries.",
                "Work log attachment".getBytes(StandardCharsets.UTF_8), "notes.txt", "text/plain");

        waitForAllUploaded(4, 10_000);

        AttendanceEvidenceArchive camArchive = archiveRepo.findAllByAttendanceIdOrderByIdAsc(att1.getId()).get(0);
        assertThat(camArchive.getUploadStatus()).isEqualTo(ArchiveUploadStatus.UPLOADED);
        byte[] uploadedCam = driveClient.files.get(camArchive.getDriveFileId());
        assertThat(uploadedCam.length).isLessThanOrEqualTo(200 * 1024);

        AttendanceEvidenceArchive geoArchive = archiveRepo.findAllByAttendanceIdOrderByIdAsc(att2.getId()).get(0);
        assertThat(driveClient.files.get(geoArchive.getDriveFileId())).isEqualTo(geotagOriginal);

        String uidFolderS1 = driveClient.folders.get("root-folder-s1/23BCS1001");
        assertThat(uidFolderS1).isNotNull();
        assertThat(driveClient.folders.get(uidFolderS1 + "/Internship_1")).isNotNull();
        assertThat(driveClient.folders.get(uidFolderS1 + "/Internship_2")).isNotNull();

        String uidFolderS2 = driveClient.folders.get("root-folder-s2/24BCS2001");
        assertThat(uidFolderS2).isNotNull();
        assertThat(driveClient.folders.get("root-folder-s1/24BCS2001")).isNull();

        mvc.perform(get("/api/v1/mentor/attendance/" + att1.getId() + "/evidence/archives")
                        .cookie(mentorACookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].uploadStatus").value("UPLOADED"));

        mvc.perform(get("/api/v1/mentor/attendance/" + att1.getId() + "/evidence/archives")
                        .cookie(mentorOtherCookie))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/mentor/attendance/evidence/" + camArchive.getId() + "/content")
                        .cookie(mentorACookie))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(uploadedCam));

        mvc.perform(get("/api/v1/admin/google-drive/monitoring")
                        .param("sessionId", String.valueOf(session1Id))
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uploadedFiles").value(2))
                .andExpect(jsonPath("$.failedUploads").value(0));
    }

    @Test
    void lateAttendanceDefersUntilApprovalAndCancelsOnRejectionAndRetriesOnFailure() throws Exception {
        addAndConnectDrive(session1Id, "S1 Primary", "root-folder-s1", "s1-late");
        InternshipDetails i1 = createInternship(studentS1, 1, "Acme Corp");

        AttendanceRecord pendingLate = createAttendance(studentS1, i1, LocalDate.of(2026, 9, 22),
                AttendanceResult.PENDING_MENTOR_REVIEW, VerificationStatus.UNVERIFIED, AttendanceSubmissionType.PHYSICAL_CAPTURE);

        byte[] img = generateNoisyJpeg(640, 480);
        archiveService.enqueueCameraSubmission(pendingLate, null, img, "LIVE_CAMERA", EvidenceKind.CAMERA_PHOTO);

        Thread.sleep(250);
        AttendanceEvidenceArchive arch = archiveRepo.findAllByAttendanceIdOrderByIdAsc(pendingLate.getId()).get(0);
        assertThat(arch.isReadyForUpload()).isFalse();
        assertThat(arch.getUploadStatus()).isEqualTo(ArchiveUploadStatus.PENDING);
        assertThat(driveClient.files).isEmpty();

        driveClient.failNextUpload.set(true);
        jdbc.update("UPDATE attendance_records SET attendance_result = 'PRESENT' WHERE id = ?", pendingLate.getId());
        archiveService.onAttendanceApproved(pendingLate.getId());

        Thread.sleep(300);
        arch = archiveRepo.findById(arch.getId()).orElseThrow();
        assertThat(arch.isReadyForUpload()).isTrue();
        assertThat(arch.getRetryCount()).isGreaterThanOrEqualTo(1);
        assertThat(arch.getUploadStatus()).isEqualTo(ArchiveUploadStatus.FAILED);

        mvc.perform(post("/api/v1/admin/google-drive/retry/" + arch.getId())
                        .cookie(adminCookie))
                .andExpect(status().isOk());

        waitForAllUploaded(1, 5_000);
        arch = archiveRepo.findById(arch.getId()).orElseThrow();
        assertThat(arch.getUploadStatus()).isEqualTo(ArchiveUploadStatus.UPLOADED);

        AttendanceRecord rejectedLate = createAttendance(studentS1, i1, LocalDate.of(2026, 9, 23),
                AttendanceResult.PENDING_MENTOR_REVIEW, VerificationStatus.UNVERIFIED, AttendanceSubmissionType.PHYSICAL_CAPTURE);
        archiveService.enqueueCameraSubmission(rejectedLate, null, img, "LIVE_CAMERA", EvidenceKind.CAMERA_PHOTO);
        assertThat(archiveRepo.findAllByAttendanceIdOrderByIdAsc(rejectedLate.getId())).hasSize(1);
        archiveService.onAttendanceRejected(rejectedLate.getId());
        AttendanceEvidenceArchive rejArch = archiveRepo.findAllByAttendanceIdOrderByIdAsc(rejectedLate.getId()).get(0);
        assertThat(rejArch.isReadyForUpload()).isFalse();
        assertThat(rejArch.getLocalStorageKey()).isNull();
    }

    @Test
    void handles150PlusConcurrentSubmissionsWithoutDuplicateFolders() throws Exception {
        addAndConnectDrive(session1Id, "Load Drive", "root-folder-load", "load-acct");
        int totalStudents = 160;
        List<AttendanceRecord> batch = new ArrayList<>(totalStudents);
        for (int idx = 0; idx < totalStudents; idx++) {
            String uid = String.format("23BCS%04d", 3000 + idx);
            User stu = createStudent("load" + idx + "@college.edu", "Pass!1234", "Load Student " + idx, uid, session1Id);
            InternshipDetails intern = createInternship(stu, 1, "Load Corp");
            batch.add(createAttendance(stu, intern, LocalDate.of(2026, 9, 25),
                    AttendanceResult.PRESENT, VerificationStatus.VERIFIED, AttendanceSubmissionType.PHYSICAL_CAPTURE));
        }

        byte[] sample = "fake-geotag-bytes".getBytes(StandardCharsets.UTF_8);
        ExecutorService pool = Executors.newFixedThreadPool(24);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (AttendanceRecord a : batch) {
            futures.add(pool.submit(() -> {
                start.await();
                archiveService.enqueueGeotaggedSubmission(a, null, sample, "geo.jpg", "image/jpeg");
                return null;
            }));
        }
        start.countDown();
        for (Future<?> f : futures) {
            f.get(20, TimeUnit.SECONDS);
        }
        pool.shutdown();

        waitForAllUploaded(totalStudents, 25_000);
        assertThat(archiveRepo.countByAcademicSessionIdAndUploadStatus(session1Id, ArchiveUploadStatus.UPLOADED))
                .isEqualTo(totalStudents);
        assertThat(studentFolderRepo.count()).isEqualTo(totalStudents);
    }

    @Autowired DurableEvidenceFileStore fileStore;

    private String createTempKey(String content) {
        return fileStore.save(content.getBytes(StandardCharsets.UTF_8), "jpg");
    }

    private GoogleDriveConfigService.DriveConfigResponse addAndConnectDrive(
            Long sessionId, String name, String folderId, String codeSuffix) {
        var added = configService.addDriveConfig(
                sessionId, name, "https://drive.google.com/drive/folders/" + folderId, null);
        String url = configService.buildOAuthUrl(sessionId, added.id(), null);
        String state = extractQueryParam(url, "state");
        configService.handleOAuthCallback(codeSuffix, state, null);
        return configService.testConnection(sessionId, added.id());
    }

    private void waitForAllUploaded(int expectedFiles, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (driveClient.files.size() >= expectedFiles
                    && archiveRepo.findAll().stream().allMatch(a -> a.getUploadStatus() == ArchiveUploadStatus.UPLOADED)) {
                return;
            }
            Thread.sleep(100);
        }
        assertThat(archiveRepo.findAll()).allMatch(a -> a.getUploadStatus() == ArchiveUploadStatus.UPLOADED);
    }

    private byte[] generateNoisyJpeg(int w, int h) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Random rnd = new Random(42);
        Graphics2D g = img.createGraphics();
        for (int y = 0; y < h; y += 8) {
            for (int x = 0; x < w; x += 8) {
                g.setColor(new Color(rnd.nextInt(256), rnd.nextInt(256), rnd.nextInt(256)));
                g.fillRect(x, y, 8, 8);
            }
        }
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", out);
        return out.toByteArray();
    }

    private String extractQueryParam(String url, String key) {
        String query = url.substring(url.indexOf('?') + 1);
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equals(key)) {
                return java.net.URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            }
        }
        throw new IllegalArgumentException("Missing param " + key);
    }

    private Long insertSession(String name, LocalDate start, LocalDate end, boolean active) {
        jdbc.update("INSERT INTO academic_sessions(name, start_date, end_date, created_at) VALUES (?, ?, ?, ?)",
                name, Date.valueOf(start), Date.valueOf(end), java.sql.Timestamp.from(Instant.now()));
        Long id = jdbc.queryForObject("SELECT id FROM academic_sessions WHERE name = ?", Long.class, name);
        if (active) {
            jdbc.update("INSERT INTO academic_session_settings(id, active_session_id) VALUES (1, ?)", id);
        }
        return id;
    }

    private User createUser(String email, String rawPass, Role role) {
        User u = new User(email, encoder.encode(rawPass), role, true);
        return users.saveAndFlush(u);
    }

    private User createMentor(String email, String rawPass, String fullName, String uid) {
        User u = createUser(email, rawPass, Role.MENTOR);
        mentorProfiles.saveAndFlush(new MentorProfile(u, fullName, uid, "Computer Engineering", "Professor", "+91 9876543210"));
        return u;
    }

    private User createStudent(String email, String rawPass, String fullName, String uid, Long sessionId) {
        User u = createUser(email, rawPass, Role.STUDENT);
        u.assignAcademicSession(sessionId);
        u = users.saveAndFlush(u);
        studentAccounts.saveAndFlush(new StudentAccount(u, fullName, uid, 6));
        studentProfiles.saveAndFlush(new StudentProfile(u));
        return u;
    }

    private InternshipDetails createInternship(User student, int slot, String company) {
        InternshipOnboarding ob = new InternshipOnboarding(student, slot);
        ob.markDocumentsComplete();
        ob.confirmDiary();
        ob = onboardings.saveAndFlush(ob);

        InternshipDetails d = new InternshipDetails(ob);
        d.apply(company, CompanyType.IT, null, "Company address", "+91 9876543210", "Supervisor", "Manager",
                "+91 9876543211", 2, LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31),
                8, InternshipMode.OFFICE_REPORTING, BigDecimal.ZERO, false);
        d = internships.saveAndFlush(d);
        ob.markInternshipDetailsComplete();
        onboardings.saveAndFlush(ob);
        return d;
    }

    private AttendanceRecord createAttendance(User student, InternshipDetails internship, LocalDate date,
                                              AttendanceResult result, VerificationStatus verification,
                                              AttendanceSubmissionType type) {
        AttendanceRecord rec = new AttendanceRecord(student, internship, date, result, verification, type, Instant.now());
        return attendanceRepo.saveAndFlush(rec);
    }

    private Cookie login(String email, String password) throws Exception {
        String body = json.writeValueAsString(new LoginRequest(email, password));
        return mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("ims_auth");
    }
}
