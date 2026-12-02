package edu.institution.ims.googledrive;

import edu.institution.ims.academicsession.AcademicSessionService;
import edu.institution.ims.security.UserPrincipal;
import edu.institution.ims.studentprofile.StudentProfile;
import edu.institution.ims.studentprofile.StudentProfileRepository;
import edu.institution.ims.studentprofile.security.AadhaarEncryptionService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

@Service
public class GoogleDriveConfigService {
    public record DriveAvailableEvent(Long academicSessionId, Long driveConfigId) {}

    public record DriveConfigResponse(
            Long id,
            Long academicSessionId,
            String driveName,
            boolean primary,
            String folderUrl,
            String rootFolderId,
            String rootFolderName,
            String connectedEmail,
            DriveConnectionStatus connectionStatus,
            Long storageLimitBytes,
            Long storageUsedBytes,
            Long storageAvailableBytes,
            Double usagePercent,
            String storageWarningLevel,
            boolean full,
            boolean quotaUnavailable,
            Instant quotaCheckedAt,
            String lastError,
            Instant lastTestedAt,
            boolean oauthConfigured,
            boolean hasHistoricalEvidence
    ) {}

    public record FailedUploadItem(
            Long archiveId,
            String studentName,
            String uid,
            short internshipNumber,
            String attendanceDate,
            String fileName,
            ArchiveUploadStatus uploadStatus,
            int retryCount,
            String failureReason
    ) {}

    public record MonitoringResponse(
            Long academicSessionId,
            DriveConnectionStatus connectionStatus,
            String activeDriveName,
            String activeDriveEmail,
            boolean allDrivesFull,
            long totalEvidenceFiles,
            long uploadedFiles,
            long pendingUploads,
            long failedUploads,
            long tempStorageUsableBytes,
            long tempStorageTotalBytes,
            long tempStagingUsedBytes,
            Instant lastSuccessfulUpload,
            List<FailedUploadItem> failedItems
    ) {}

    private final AcademicSessionDriveConfigRepository configs;
    private final AttendanceEvidenceArchiveRepository archives;
    private final StudentProfileRepository profiles;
    private final AcademicSessionService sessions;
    private final GoogleDriveClient driveClient;
    private final GoogleDriveProperties props;
    private final AadhaarEncryptionService encryption;
    private final DurableEvidenceFileStore fileStore;
    private final ApplicationEventPublisher events;

    public GoogleDriveConfigService(
            AcademicSessionDriveConfigRepository configs,
            AttendanceEvidenceArchiveRepository archives,
            StudentProfileRepository profiles,
            AcademicSessionService sessions,
            GoogleDriveClient driveClient,
            GoogleDriveProperties props,
            AadhaarEncryptionService encryption,
            DurableEvidenceFileStore fileStore,
            ApplicationEventPublisher events) {
        this.configs = configs;
        this.archives = archives;
        this.profiles = profiles;
        this.sessions = sessions;
        this.driveClient = driveClient;
        this.props = props;
        this.encryption = encryption;
        this.fileStore = fileStore;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<DriveConfigResponse> listConfigs(Long sessionId) {
        sessions.selectedId(sessionId);
        return configs.findAllByAcademicSessionIdOrderByPrimaryDescIdAsc(sessionId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /** Legacy single-drive getter returning primary (or first) Drive for backward compatibility. */
    @Transactional(readOnly = true)
    public DriveConfigResponse getConfig(Long sessionId) {
        sessions.selectedId(sessionId);
        return configs.findFirstByAcademicSessionIdOrderByPrimaryDescIdAsc(sessionId)
                .map(this::toResponse)
                .orElseGet(() -> new DriveConfigResponse(
                        null, sessionId, null, false, null, null, null, null,
                        DriveConnectionStatus.NOT_CONNECTED, null, null, null, null, "NONE",
                        false, false, null, null, null, isOAuthConfigured(), false
                ));
    }

    /** Legacy single-drive save/update: updates primary/first Drive or creates one if none exist. */
    @Transactional
    public DriveConfigResponse saveFolderConfig(Long sessionId, String folderUrl, UserPrincipal actor) {
        sessions.selectedId(sessionId);
        Optional<AcademicSessionDriveConfig> existing = configs.findFirstByAcademicSessionIdOrderByPrimaryDescIdAsc(sessionId);
        if (existing.isPresent()) {
            return updateDriveConfig(sessionId, existing.get().getId(), existing.get().getDriveName(), folderUrl, actor);
        }
        return addDriveConfig(sessionId, null, folderUrl, actor);
    }

    @Transactional
    public DriveConfigResponse addDriveConfig(Long sessionId, String driveName, String folderUrl, UserPrincipal actor) {
        sessions.selectedId(sessionId);
        String folderId = GoogleDriveLinkParser.extractFolderId(folderUrl);
        if (configs.existsByRootFolderId(folderId)) {
            throw new GoogleDriveException(HttpStatus.CONFLICT, "DUPLICATE_FOLDER_ASSIGNMENT",
                    "This Google Drive folder is already assigned to an existing Drive configuration");
        }
        Instant now = Instant.now();
        List<AcademicSessionDriveConfig> existing = configs.findAllByAcademicSessionIdOrderByPrimaryDescIdAsc(sessionId);
        boolean shouldBePrimary = existing.isEmpty() || existing.stream().noneMatch(AcademicSessionDriveConfig::isPrimary);

        AcademicSessionDriveConfig cfg = new AcademicSessionDriveConfig();
        cfg.setAcademicSessionId(sessionId);
        String cleanName = (driveName != null && !driveName.isBlank())
                ? driveName.trim()
                : "Google Drive " + (existing.size() + 1);
        cfg.setDriveName(cleanName);
        cfg.setPrimary(shouldBePrimary);
        cfg.setFolderUrl(folderUrl.trim());
        cfg.setRootFolderId(folderId);
        cfg.setConnectionStatus(DriveConnectionStatus.NOT_CONNECTED);
        cfg.setCreatedBy(actor != null ? actor.id() : null);
        cfg.setUpdatedBy(actor != null ? actor.id() : null);
        cfg.setCreatedAt(now);
        cfg.setUpdatedAt(now);
        return toResponse(configs.save(cfg));
    }

    @Transactional
    public DriveConfigResponse updateDriveConfig(Long sessionId, Long driveId, String driveName, String folderUrl, UserPrincipal actor) {
        sessions.selectedId(sessionId);
        AcademicSessionDriveConfig cfg = requireDriveForSession(sessionId, driveId);
        String folderId = GoogleDriveLinkParser.extractFolderId(folderUrl);
        if (configs.existsByRootFolderIdAndIdNot(folderId, cfg.getId())) {
            throw new GoogleDriveException(HttpStatus.CONFLICT, "DUPLICATE_FOLDER_ASSIGNMENT",
                    "This Google Drive folder is already assigned to another Drive configuration");
        }
        Instant now = Instant.now();
        boolean folderChanged = cfg.getRootFolderId() != null && !cfg.getRootFolderId().equals(folderId);
        if (driveName != null && !driveName.isBlank()) {
            cfg.setDriveName(driveName.trim());
        }
        cfg.setFolderUrl(folderUrl.trim());
        cfg.setRootFolderId(folderId);
        if (folderChanged) {
            cfg.setRootFolderName(null);
            cfg.setLastTestedAt(null);
        }
        cfg.setUpdatedBy(actor != null ? actor.id() : null);
        cfg.setUpdatedAt(now);

        if (cfg.getEncryptedRefreshToken() != null && !cfg.getEncryptedRefreshToken().isBlank()) {
            verifyAndRefreshQuota(cfg, now);
        }
        AcademicSessionDriveConfig saved = configs.save(cfg);
        if (saved.getConnectionStatus() == DriveConnectionStatus.CONNECTED && !saved.isFull()) {
            events.publishEvent(new DriveAvailableEvent(sessionId, saved.getId()));
        }
        return toResponse(saved);
    }

    @Transactional
    public List<DriveConfigResponse> setPrimaryDrive(Long sessionId, Long driveId, UserPrincipal actor) {
        sessions.selectedId(sessionId);
        AcademicSessionDriveConfig target = requireDriveForSession(sessionId, driveId);
        Instant now = Instant.now();
        List<AcademicSessionDriveConfig> all = configs.findAllByAcademicSessionIdOrderByPrimaryDescIdAsc(sessionId);
        for (AcademicSessionDriveConfig cfg : all) {
            boolean makePrimary = cfg.getId().equals(target.getId());
            if (cfg.isPrimary() != makePrimary) {
                cfg.setPrimary(makePrimary);
                cfg.setUpdatedBy(actor != null ? actor.id() : null);
                cfg.setUpdatedAt(now);
            }
        }
        configs.saveAll(all);
        if (target.getConnectionStatus() == DriveConnectionStatus.CONNECTED && !target.isFull()) {
            events.publishEvent(new DriveAvailableEvent(sessionId, target.getId()));
        }
        return all.stream().map(this::toResponse).toList();
    }

    @Transactional
    public void deleteDriveConfig(Long sessionId, Long driveId) {
        sessions.selectedId(sessionId);
        AcademicSessionDriveConfig target = requireDriveForSession(sessionId, driveId);
        if (archives.existsByDriveConfigId(target.getId())) {
            throw new GoogleDriveException(HttpStatus.CONFLICT, "DRIVE_HAS_HISTORICAL_EVIDENCE",
                    "Cannot remove a Google Drive connection that holds historical attendance evidence");
        }
        boolean wasPrimary = target.isPrimary();
        configs.delete(target);
        if (wasPrimary) {
            configs.findFirstByAcademicSessionIdOrderByPrimaryDescIdAsc(sessionId).ifPresent(next -> {
                next.setPrimary(true);
                next.setUpdatedAt(Instant.now());
                configs.save(next);
            });
        }
    }

    @Transactional(readOnly = true)
    public String buildOAuthUrl(Long sessionId, UserPrincipal actor) {
        AcademicSessionDriveConfig cfg = configs.findFirstByAcademicSessionIdOrderByPrimaryDescIdAsc(sessionId)
                .orElseThrow(() -> new GoogleDriveException(HttpStatus.BAD_REQUEST, "DRIVE_FOLDER_REQUIRED",
                        "Save a Google Drive folder link before connecting Google Drive"));
        return buildOAuthUrl(sessionId, cfg.getId(), actor);
    }

    @Transactional(readOnly = true)
    public String buildOAuthUrl(Long sessionId, Long driveId, UserPrincipal actor) {
        sessions.selectedId(sessionId);
        if (!isOAuthConfigured()) {
            throw new GoogleDriveException(HttpStatus.CONFLICT, "DRIVE_OAUTH_NOT_CONFIGURED",
                    "Google Drive OAuth credentials are not configured on the server");
        }
        AcademicSessionDriveConfig cfg = requireDriveForSession(sessionId, driveId);
        if (cfg.getRootFolderId() == null || cfg.getRootFolderId().isBlank()) {
            throw new GoogleDriveException(HttpStatus.BAD_REQUEST, "DRIVE_FOLDER_REQUIRED",
                    "Save a Google Drive folder link before connecting Google Drive");
        }
        String state = signState(sessionId, cfg.getId(), actor != null ? actor.id() : 0L);
        return "https://accounts.google.com/o/oauth2/v2/auth"
                + "?client_id=" + enc(props.getClientId())
                + "&redirect_uri=" + enc(props.getRedirectUri())
                + "&response_type=code"
                + "&scope=" + enc(props.getScope())
                + "&access_type=offline"
                + "&prompt=consent"
                + "&state=" + enc(state);
    }

    @Transactional
    public Long handleOAuthCallback(String code, String state, String error) {
        ParsedState parsed = verifyState(state);
        AcademicSessionDriveConfig cfg = parsed.driveId() > 0
                ? configs.findById(parsed.driveId()).orElseThrow(() -> new GoogleDriveException(HttpStatus.NOT_FOUND, "DRIVE_CONFIG_NOT_FOUND",
                        "Google Drive configuration was not found"))
                : configs.findFirstByAcademicSessionIdOrderByPrimaryDescIdAsc(parsed.sessionId())
                        .orElseThrow(() -> new GoogleDriveException(HttpStatus.NOT_FOUND, "DRIVE_CONFIG_NOT_FOUND",
                                "Google Drive configuration for this session was not found"));
        Instant now = Instant.now();
        if (error != null && !error.isBlank()) {
            cfg.setConnectionStatus(DriveConnectionStatus.CONNECTION_FAILED);
            cfg.setLastError("Google OAuth denied: " + error);
            cfg.setLastTestedAt(now);
            cfg.setUpdatedAt(now);
            configs.save(cfg);
            return cfg.getAcademicSessionId();
        }
        try {
            GoogleDriveClient.OAuthTokens tokens = driveClient.exchangeCode(code, props.getRedirectUri());
            if (tokens.refreshToken() != null && !tokens.refreshToken().isBlank()) {
                cfg.setEncryptedRefreshToken(encryption.encrypt(tokens.refreshToken()));
            }
            cfg.setEncryptedAccessToken(encryption.encrypt(tokens.accessToken()));
            cfg.setAccessTokenExpiresAt(tokens.expiresAt());
            if (tokens.email() != null && !tokens.email().isBlank()) {
                cfg.setConnectedEmail(tokens.email());
            }
            verifyFolderAndQuotaWithToken(cfg, tokens.accessToken(), now);
            configs.save(cfg);
            if (cfg.getConnectionStatus() == DriveConnectionStatus.CONNECTED && !cfg.isFull()) {
                events.publishEvent(new DriveAvailableEvent(cfg.getAcademicSessionId(), cfg.getId()));
            }
        } catch (GoogleDriveException ex) {
            cfg.setConnectionStatus(DriveConnectionStatus.CONNECTION_FAILED);
            cfg.setLastError(ex.getMessage());
            cfg.setLastTestedAt(now);
            cfg.setUpdatedAt(now);
            configs.save(cfg);
        }
        return cfg.getAcademicSessionId();
    }

    @Transactional
    public DriveConfigResponse testConnection(Long sessionId) {
        AcademicSessionDriveConfig cfg = configs.findFirstByAcademicSessionIdOrderByPrimaryDescIdAsc(sessionId)
                .orElseThrow(() -> new GoogleDriveException(HttpStatus.BAD_REQUEST, "DRIVE_NOT_CONFIGURED",
                        "Configure a Google Drive folder link first"));
        return testConnection(sessionId, cfg.getId());
    }

    @Transactional
    public DriveConfigResponse testConnection(Long sessionId, Long driveId) {
        sessions.selectedId(sessionId);
        AcademicSessionDriveConfig cfg = requireDriveForSession(sessionId, driveId);
        Instant now = Instant.now();
        if (cfg.getEncryptedRefreshToken() == null || cfg.getEncryptedRefreshToken().isBlank()) {
            cfg.setConnectionStatus(DriveConnectionStatus.NOT_CONNECTED);
            cfg.setLastError("Google Drive OAuth is not connected yet");
            cfg.setLastTestedAt(now);
            cfg.setUpdatedAt(now);
            return toResponse(configs.save(cfg));
        }
        verifyAndRefreshQuota(cfg, now);
        AcademicSessionDriveConfig saved = configs.save(cfg);
        if (saved.getConnectionStatus() == DriveConnectionStatus.CONNECTED && !saved.isFull()) {
            events.publishEvent(new DriveAvailableEvent(sessionId, saved.getId()));
        }
        return toResponse(saved);
    }

    private void verifyAndRefreshQuota(AcademicSessionDriveConfig cfg, Instant now) {
        try {
            String token = validAccessToken(cfg);
            verifyFolderAndQuotaWithToken(cfg, token, now);
        } catch (GoogleDriveException ex) {
            cfg.setConnectionStatus(DriveConnectionStatus.CONNECTION_FAILED);
            cfg.setLastError(ex.getMessage());
            cfg.setLastTestedAt(now);
            cfg.setUpdatedAt(now);
        }
    }

    private void verifyFolderAndQuotaWithToken(AcademicSessionDriveConfig cfg, String accessToken, Instant now) {
        var info = driveClient.verifyFolderAccess(accessToken, cfg.getRootFolderId());
        cfg.setRootFolderName(info.name());
        if (cfg.getDriveName() == null || cfg.getDriveName().isBlank()) {
            cfg.setDriveName(info.name());
        }
        applyQuota(cfg, driveClient.fetchStorageQuota(accessToken), now);
        cfg.setLastTestedAt(now);
        cfg.setUpdatedAt(now);
    }

    @Transactional
    public void applyQuota(AcademicSessionDriveConfig cfg, GoogleDriveClient.DriveStorageQuota quota, Instant now) {
        if (quota == null || quota.quotaUnavailable() || quota.limitBytes() == null || quota.limitBytes() <= 0L) {
            cfg.setQuotaUnavailable(true);
            cfg.setStorageLimitBytes(null);
            cfg.setStorageUsedBytes(quota != null ? quota.usageBytes() : null);
            cfg.setStorageAvailableBytes(null);
            cfg.setFull(false);
            cfg.setConnectionStatus(DriveConnectionStatus.CONNECTED);
            cfg.setLastError(null);
            cfg.setQuotaCheckedAt(now);
            return;
        }
        long limit = quota.limitBytes();
        long used = Math.max(0L, quota.usageBytes() != null ? quota.usageBytes() : 0L);
        long available = Math.max(0L, limit - used);
        boolean exhausted = available <= 0L;

        cfg.setQuotaUnavailable(false);
        cfg.setStorageLimitBytes(limit);
        cfg.setStorageUsedBytes(used);
        cfg.setStorageAvailableBytes(available);
        cfg.setQuotaCheckedAt(now);
        cfg.setFull(exhausted);
        cfg.setConnectionStatus(exhausted ? DriveConnectionStatus.FULL : DriveConnectionStatus.CONNECTED);
        cfg.setLastError(exhausted ? "Google Drive storage quota is exhausted" : null);
    }

    @Transactional
    public void markDriveFullAndFailoverIfAvailable(AcademicSessionDriveConfig fullDrive, long requiredBytes) {
        Instant now = Instant.now();
        fullDrive.setFull(true);
        fullDrive.setConnectionStatus(DriveConnectionStatus.FULL);
        fullDrive.setStorageAvailableBytes(0L);
        if (fullDrive.getStorageLimitBytes() != null) {
            fullDrive.setStorageUsedBytes(fullDrive.getStorageLimitBytes());
        }
        fullDrive.setLastError("Google Drive storage quota is full");
        fullDrive.setPrimary(false);
        fullDrive.setUpdatedAt(now);
        configs.save(fullDrive);

        // Promote another connected, non-full Drive in the same session if one has space
        findAvailableFallbackDrive(fullDrive.getAcademicSessionId(), fullDrive.getId(), requiredBytes)
                .ifPresent(next -> {
                    next.setPrimary(true);
                    next.setUpdatedAt(now);
                    configs.save(next);
                });
    }

    @Transactional(readOnly = true)
    public Optional<AcademicSessionDriveConfig> findActiveUploadDrive(Long sessionId, long requiredBytes) {
        List<AcademicSessionDriveConfig> all = configs.findAllByAcademicSessionIdOrderByPrimaryDescIdAsc(sessionId);
        for (AcademicSessionDriveConfig cfg : all) {
            if (isUsableForUpload(cfg, requiredBytes)) {
                return Optional.of(cfg);
            }
        }
        return Optional.empty();
    }

    private Optional<AcademicSessionDriveConfig> findAvailableFallbackDrive(Long sessionId, Long excludeId, long requiredBytes) {
        return configs.findAllByAcademicSessionIdOrderByPrimaryDescIdAsc(sessionId).stream()
                .filter(c -> !c.getId().equals(excludeId))
                .filter(c -> isUsableForUpload(c, requiredBytes))
                .findFirst();
    }

    public boolean isUsableForUpload(AcademicSessionDriveConfig cfg, long requiredBytes) {
        if (cfg == null || cfg.getRootFolderId() == null || cfg.getEncryptedRefreshToken() == null) return false;
        if (cfg.isFull() || cfg.getConnectionStatus() == DriveConnectionStatus.FULL
                || cfg.getConnectionStatus() == DriveConnectionStatus.NOT_CONNECTED) {
            return false;
        }
        if (!cfg.isQuotaUnavailable() && cfg.getStorageAvailableBytes() != null && cfg.getStorageAvailableBytes() < requiredBytes) {
            return false;
        }
        return true;
    }

    @Transactional
    public String validAccessToken(AcademicSessionDriveConfig cfg) {
        Instant now = Instant.now();
        if (cfg.getEncryptedAccessToken() != null && cfg.getAccessTokenExpiresAt() != null
                && cfg.getAccessTokenExpiresAt().isAfter(now.plusSeconds(60))) {
            return encryption.decrypt(cfg.getEncryptedAccessToken());
        }
        String refresh = cfg.getEncryptedRefreshToken() != null ? encryption.decrypt(cfg.getEncryptedRefreshToken()) : null;
        GoogleDriveClient.OAuthTokens refreshed = driveClient.refreshAccessToken(refresh);
        cfg.setEncryptedAccessToken(encryption.encrypt(refreshed.accessToken()));
        cfg.setAccessTokenExpiresAt(refreshed.expiresAt());
        cfg.setUpdatedAt(now);
        configs.save(cfg);
        return refreshed.accessToken();
    }

    @Transactional(readOnly = true)
    public MonitoringResponse monitoring(Long sessionId) {
        Long target = sessions.selectedId(sessionId);
        List<AcademicSessionDriveConfig> sessionDrives = configs.findAllByAcademicSessionIdOrderByPrimaryDescIdAsc(target);
        AcademicSessionDriveConfig activeDrive = sessionDrives.stream()
                .filter(AcademicSessionDriveConfig::isPrimary)
                .findFirst()
                .orElse(sessionDrives.isEmpty() ? null : sessionDrives.get(0));

        boolean anyConnectedNotFull = sessionDrives.stream().anyMatch(c -> isUsableForUpload(c, 1L));
        boolean allDrivesFull = !sessionDrives.isEmpty() && !anyConnectedNotFull
                && sessionDrives.stream().anyMatch(c -> c.isFull() || c.getConnectionStatus() == DriveConnectionStatus.FULL);

        DriveConnectionStatus connStatus = activeDrive != null
                ? activeDrive.getConnectionStatus()
                : DriveConnectionStatus.NOT_CONNECTED;

        long total = archives.countByAcademicSessionId(target);
        long uploaded = archives.countByAcademicSessionIdAndUploadStatus(target, ArchiveUploadStatus.UPLOADED);
        long pending = archives.countByAcademicSessionIdAndUploadStatus(target, ArchiveUploadStatus.PENDING)
                + archives.countByAcademicSessionIdAndUploadStatus(target, ArchiveUploadStatus.UPLOADING);
        long failed = archives.countByAcademicSessionIdAndUploadStatus(target, ArchiveUploadStatus.FAILED);
        Instant lastUploaded = archives.findLastUploadedAt(target);

        List<AttendanceEvidenceArchive> failedRows = archives
                .findTop50ByAcademicSessionIdAndUploadStatusOrderByUpdatedAtDesc(target, ArchiveUploadStatus.FAILED);
        Set<Long> studentIds = new HashSet<>();
        failedRows.forEach(r -> studentIds.add(r.getStudentUserId()));
        Map<Long, String> names = new HashMap<>();
        if (!studentIds.isEmpty()) {
            for (StudentProfile p : profiles.findAllByUserIdIn(studentIds)) {
                names.put(p.getUser().getId(), p.getStudentName());
            }
        }
        List<FailedUploadItem> items = failedRows.stream()
                .map(r -> new FailedUploadItem(
                        r.getId(),
                        names.getOrDefault(r.getStudentUserId(), "Student #" + r.getStudentUserId()),
                        r.getStudentUid(),
                        r.getInternshipNumber(),
                        r.getAttendanceDate().toString(),
                        r.getFileName(),
                        r.getUploadStatus(),
                        r.getRetryCount(),
                        r.getLastError()
                ))
                .toList();
        return new MonitoringResponse(
                target,
                connStatus,
                activeDrive != null ? activeDrive.getDriveName() : null,
                activeDrive != null ? activeDrive.getConnectedEmail() : null,
                allDrivesFull,
                total,
                uploaded,
                pending,
                failed,
                fileStore.getUsableSpaceBytes(),
                fileStore.getTotalSpaceBytes(),
                fileStore.getStagingUsedBytes(),
                lastUploaded,
                items
        );
    }

    private AcademicSessionDriveConfig requireDriveForSession(Long sessionId, Long driveId) {
        AcademicSessionDriveConfig cfg = configs.findById(driveId)
                .orElseThrow(() -> new GoogleDriveException(HttpStatus.NOT_FOUND, "DRIVE_CONFIG_NOT_FOUND",
                        "Google Drive configuration not found"));
        if (!cfg.getAcademicSessionId().equals(sessionId)) {
            throw new GoogleDriveException(HttpStatus.FORBIDDEN, "DRIVE_SESSION_MISMATCH",
                    "Google Drive configuration does not belong to the selected academic session");
        }
        return cfg;
    }

    private DriveConfigResponse toResponse(AcademicSessionDriveConfig cfg) {
        Double pct = null;
        String warning = "NONE";
        if (cfg.isQuotaUnavailable()) {
            warning = "UNAVAILABLE";
        } else if (cfg.isFull() || cfg.getConnectionStatus() == DriveConnectionStatus.FULL) {
            pct = 100.0;
            warning = "FULL";
        } else if (cfg.getStorageLimitBytes() != null && cfg.getStorageLimitBytes() > 0 && cfg.getStorageUsedBytes() != null) {
            pct = Math.min(100.0, Math.round((cfg.getStorageUsedBytes() * 1000.0) / cfg.getStorageLimitBytes()) / 10.0);
            if (pct >= 100.0 || (cfg.getStorageAvailableBytes() != null && cfg.getStorageAvailableBytes() <= 0)) {
                warning = "FULL";
            } else if (pct >= 90.0) {
                warning = "URGENT_90";
            } else if (pct >= 80.0) {
                warning = "WARNING_80";
            }
        }
        boolean hasHistory = cfg.getId() != null && archives.existsByDriveConfigId(cfg.getId());
        return new DriveConfigResponse(
                cfg.getId(),
                cfg.getAcademicSessionId(),
                cfg.getDriveName(),
                cfg.isPrimary(),
                cfg.getFolderUrl(),
                cfg.getRootFolderId(),
                cfg.getRootFolderName(),
                cfg.getConnectedEmail(),
                cfg.getConnectionStatus(),
                cfg.getStorageLimitBytes(),
                cfg.getStorageUsedBytes(),
                cfg.getStorageAvailableBytes(),
                pct,
                warning,
                cfg.isFull(),
                cfg.isQuotaUnavailable(),
                cfg.getQuotaCheckedAt(),
                cfg.getLastError(),
                cfg.getLastTestedAt(),
                isOAuthConfigured(),
                hasHistory
        );
    }

    private boolean isOAuthConfigured() {
        return props.getClientId() != null && !props.getClientId().isBlank()
                && props.getClientSecret() != null && !props.getClientSecret().isBlank();
    }

    private record ParsedState(long sessionId, long driveId, long actorId) {}

    private String signState(long sessionId, long driveId, long actorId) {
        long exp = Instant.now().plusSeconds(600).getEpochSecond();
        String payload = sessionId + ":" + driveId + ":" + actorId + ":" + exp + ":" + UUID.randomUUID();
        String sig = hmac(payload);
        return Base64.getUrlEncoder().withoutPadding().encodeToString((payload + "." + sig).getBytes(StandardCharsets.UTF_8));
    }

    private ParsedState verifyState(String state) {
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(state), StandardCharsets.UTF_8);
            int dot = decoded.lastIndexOf('.');
            if (dot <= 0) throw new IllegalArgumentException("Malformed state");
            String payload = decoded.substring(0, dot);
            String sig = decoded.substring(dot + 1);
            if (!MessageDigest.isEqual(hmac(payload).getBytes(StandardCharsets.UTF_8), sig.getBytes(StandardCharsets.UTF_8))) {
                throw new IllegalArgumentException("Invalid state signature");
            }
            String[] parts = payload.split(":");
            long sessionId = Long.parseLong(parts[0]);
            long driveId = parts.length >= 5 ? Long.parseLong(parts[1]) : 0L;
            long actorId = parts.length >= 5 ? Long.parseLong(parts[2]) : Long.parseLong(parts[1]);
            long exp = parts.length >= 5 ? Long.parseLong(parts[3]) : Long.parseLong(parts[2]);
            if (Instant.now().getEpochSecond() > exp) {
                throw new IllegalArgumentException("OAuth state expired");
            }
            return new ParsedState(sessionId, driveId, actorId);
        } catch (Exception e) {
            throw new GoogleDriveException(HttpStatus.BAD_REQUEST, "INVALID_OAUTH_STATE", "Invalid or expired Google Drive OAuth state");
        }
    }

    private String hmac(String data) {
        try {
            String secret = props.getOauthStateSecret();
            if (secret == null || secret.isBlank()) secret = "ims-drive-state-fallback";
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("HMAC signing failed", e);
        }
    }

    private static String enc(String v) {
        return URLEncoder.encode(v == null ? "" : v, StandardCharsets.UTF_8);
    }
}
