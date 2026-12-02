package edu.institution.ims.googledrive;

import edu.institution.ims.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminGoogleDriveController {
    public record SaveDriveFolderRequest(
            String driveName,
            @NotBlank(message = "Google Drive folder link is required") String folderUrl) {}

    private final GoogleDriveConfigService configService;
    private final AttendanceDriveArchiveService archiveService;
    private final GoogleDriveProperties props;

    public AdminGoogleDriveController(
            GoogleDriveConfigService configService,
            AttendanceDriveArchiveService archiveService,
            GoogleDriveProperties props) {
        this.configService = configService;
        this.archiveService = archiveService;
        this.props = props;
    }

    // Legacy single-drive endpoints (preserved for backward compatibility)
    @GetMapping("/academic-sessions/{sessionId}/drive")
    public GoogleDriveConfigService.DriveConfigResponse getConfig(@PathVariable Long sessionId) {
        return configService.getConfig(sessionId);
    }

    @PutMapping("/academic-sessions/{sessionId}/drive")
    public GoogleDriveConfigService.DriveConfigResponse saveConfig(
            @PathVariable Long sessionId,
            @Valid @RequestBody SaveDriveFolderRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return configService.saveFolderConfig(sessionId, request.folderUrl(), principal);
    }

    @GetMapping("/academic-sessions/{sessionId}/drive/oauth-url")
    public Map<String, String> oauthUrl(
            @PathVariable Long sessionId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return Map.of("url", configService.buildOAuthUrl(sessionId, principal));
    }

    @PostMapping("/academic-sessions/{sessionId}/drive/test")
    public GoogleDriveConfigService.DriveConfigResponse testConnection(@PathVariable Long sessionId) {
        return configService.testConnection(sessionId);
    }

    // Multi-drive endpoints per academic session
    @GetMapping("/academic-sessions/{sessionId}/drives")
    public List<GoogleDriveConfigService.DriveConfigResponse> listDrives(@PathVariable Long sessionId) {
        return configService.listConfigs(sessionId);
    }

    @PostMapping("/academic-sessions/{sessionId}/drives")
    public GoogleDriveConfigService.DriveConfigResponse addDrive(
            @PathVariable Long sessionId,
            @Valid @RequestBody SaveDriveFolderRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return configService.addDriveConfig(sessionId, request.driveName(), request.folderUrl(), principal);
    }

    @PutMapping("/academic-sessions/{sessionId}/drives/{driveId}")
    public GoogleDriveConfigService.DriveConfigResponse updateDrive(
            @PathVariable Long sessionId,
            @PathVariable Long driveId,
            @Valid @RequestBody SaveDriveFolderRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return configService.updateDriveConfig(sessionId, driveId, request.driveName(), request.folderUrl(), principal);
    }

    @GetMapping("/academic-sessions/{sessionId}/drives/{driveId}/oauth-url")
    public Map<String, String> driveOAuthUrl(
            @PathVariable Long sessionId,
            @PathVariable Long driveId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return Map.of("url", configService.buildOAuthUrl(sessionId, driveId, principal));
    }

    @PostMapping("/academic-sessions/{sessionId}/drives/{driveId}/test")
    public GoogleDriveConfigService.DriveConfigResponse testDriveConnection(
            @PathVariable Long sessionId,
            @PathVariable Long driveId) {
        return configService.testConnection(sessionId, driveId);
    }

    @PostMapping("/academic-sessions/{sessionId}/drives/{driveId}/set-primary")
    public List<GoogleDriveConfigService.DriveConfigResponse> setPrimaryDrive(
            @PathVariable Long sessionId,
            @PathVariable Long driveId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return configService.setPrimaryDrive(sessionId, driveId, principal);
    }

    @DeleteMapping("/academic-sessions/{sessionId}/drives/{driveId}")
    public Map<String, Object> deleteDrive(
            @PathVariable Long sessionId,
            @PathVariable Long driveId) {
        configService.deleteDriveConfig(sessionId, driveId);
        return Map.of("deleted", true, "driveId", driveId);
    }

    @GetMapping("/google-drive/oauth/callback")
    public ResponseEntity<Void> oauthCallback(
            @RequestParam(required = false) String code,
            @RequestParam String state,
            @RequestParam(required = false) String error) {
        Long sessionId = configService.handleOAuthCallback(code, state, error);
        String status = (error != null && !error.isBlank()) ? "failed" : "connected";
        URI redirect = URI.create(props.getFrontendRedirectUrl() + "?drive=" + status + "&sessionId=" + sessionId);
        return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, redirect.toString()).build();
    }

    @GetMapping("/google-drive/monitoring")
    public GoogleDriveConfigService.MonitoringResponse monitoring(
            @RequestParam(required = false) Long sessionId,
            @RequestParam(required = false) Long academicSessionId) {
        Long target = sessionId != null ? sessionId : academicSessionId;
        return configService.monitoring(target);
    }

    @PostMapping("/google-drive/retry/{archiveId}")
    public Map<String, Object> retry(@PathVariable Long archiveId) {
        archiveService.retryManual(archiveId);
        return Map.of("archiveId", archiveId, "status", "RETRY_SCHEDULED");
    }

    @ExceptionHandler(GoogleDriveException.class)
    public ResponseEntity<Map<String, Object>> handleDriveError(GoogleDriveException ex) {
        return ResponseEntity.status(ex.getStatus()).body(Map.of(
                "status", ex.getStatus().value(),
                "code", ex.getCode(),
                "message", ex.getMessage()
        ));
    }
}
