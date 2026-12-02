package edu.institution.ims.googledrive;

import edu.institution.ims.mentor.MentorStudentAssignmentRepository;
import edu.institution.ims.security.UserPrincipal;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping({"/api/v1/admin/attendance", "/api/v1/mentor/attendance"})
@PreAuthorize("hasAnyRole('ADMIN','MENTOR')")
public class AttendanceEvidenceController {
    public record ArchiveSummaryResponse(
            Long id,
            Long attendanceId,
            EvidenceKind evidenceKind,
            String submissionMethod,
            String fileName,
            String mimeType,
            long fileSizeBytes,
            ArchiveUploadStatus uploadStatus,
            boolean readyForUpload,
            String lastError,
            Instant uploadedAt
    ) {}

    private final AttendanceEvidenceArchiveRepository archives;
    private final AcademicSessionDriveConfigRepository configs;
    private final MentorStudentAssignmentRepository assignments;
    private final DurableEvidenceFileStore fileStore;
    private final GoogleDriveClient driveClient;
    private final GoogleDriveConfigService configService;

    public AttendanceEvidenceController(
            AttendanceEvidenceArchiveRepository archives,
            AcademicSessionDriveConfigRepository configs,
            MentorStudentAssignmentRepository assignments,
            DurableEvidenceFileStore fileStore,
            GoogleDriveClient driveClient,
            GoogleDriveConfigService configService) {
        this.archives = archives;
        this.configs = configs;
        this.assignments = assignments;
        this.fileStore = fileStore;
        this.driveClient = driveClient;
        this.configService = configService;
    }

    @GetMapping("/{attendanceId}/evidence/archives")
    public List<ArchiveSummaryResponse> listForAttendance(
            @PathVariable Long attendanceId,
            @AuthenticationPrincipal UserPrincipal principal) {
        List<AttendanceEvidenceArchive> list = archives.findAllByAttendanceIdOrderByIdAsc(attendanceId);
        if (!list.isEmpty()) {
            authorizeAccess(principal, list.get(0).getStudentUserId());
        }
        return list.stream()
                .map(a -> new ArchiveSummaryResponse(
                        a.getId(), a.getAttendanceId(), a.getEvidenceKind(), a.getSubmissionMethod(),
                        a.getFileName(), a.getMimeType(), a.getFileSizeBytes(), a.getUploadStatus(),
                        a.isReadyForUpload(), a.getLastError(), a.getUploadedAt()))
                .toList();
    }

    @GetMapping("/evidence/{archiveId}/content")
    public ResponseEntity<byte[]> downloadContent(
            @PathVariable Long archiveId,
            @AuthenticationPrincipal UserPrincipal principal) {
        AttendanceEvidenceArchive a = archives.findById(archiveId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evidence archive not found"));
        authorizeAccess(principal, a.getStudentUserId());

        byte[] content;
        if (a.getLocalStorageKey() != null && fileStore.exists(a.getLocalStorageKey())) {
            content = fileStore.read(a.getLocalStorageKey());
        } else if (a.getDriveFileId() != null && !a.getDriveFileId().isBlank()) {
            AcademicSessionDriveConfig cfg = resolveDriveConfigForArchive(a);
            String token = configService.validAccessToken(cfg);
            content = driveClient.downloadFile(token, a.getDriveFileId());
        } else {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Evidence content is currently unavailable");
        }

        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(a.getMimeType());
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + a.getFileName().replace("\"", "") + "\"")
                .body(content);
    }

    private void authorizeAccess(UserPrincipal principal, Long studentUserId) {
        if (principal == null || !principal.active()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        if ("ADMIN".equals(principal.role())) return;
        if ("MENTOR".equals(principal.role())) {
            boolean assigned = assignments.findByStudentIdAndActiveTrue(studentUserId)
                    .filter(m -> m.getMentor().getId().equals(principal.id()))
                    .isPresent();
            if (!assigned) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Student is not assigned to you");
            }
            return;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
    }

    private AcademicSessionDriveConfig resolveDriveConfigForArchive(AttendanceEvidenceArchive a) {
        if (a.getDriveConfigId() != null) {
            Optional<AcademicSessionDriveConfig> byId = configs.findById(a.getDriveConfigId());
            if (byId.isPresent()) return byId.get();
        }
        if (a.getRootFolderId() != null && !a.getRootFolderId().isBlank()) {
            Optional<AcademicSessionDriveConfig> byFolder = configs.findByAcademicSessionIdAndRootFolderId(
                    a.getAcademicSessionId(), a.getRootFolderId());
            if (byFolder.isPresent()) return byFolder.get();
        }
        return configs.findFirstByAcademicSessionIdOrderByPrimaryDescIdAsc(a.getAcademicSessionId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Google Drive is not configured for this session"));
    }
}
