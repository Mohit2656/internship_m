package edu.institution.ims.googledrive;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.institution.ims.attendance.*;
import edu.institution.ims.internship.InternshipDetails;
import edu.institution.ims.studentprofile.StudentProfile;
import edu.institution.ims.studentprofile.StudentProfileRepository;
import edu.institution.ims.user.StudentAccount;
import edu.institution.ims.user.StudentAccountRepository;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;

@Service
public class AttendanceDriveArchiveService {
    private static final Logger log = LoggerFactory.getLogger(AttendanceDriveArchiveService.class);
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter FILE_TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").withZone(IST);

    private final AttendanceEvidenceArchiveRepository archives;
    private final AcademicSessionDriveConfigRepository configs;
    private final StudentDriveFolderRepository folders;
    private final StudentProfileRepository profiles;
    private final StudentAccountRepository accounts;
    private final DurableEvidenceFileStore fileStore;
    private final AttendanceImageProcessor imageProcessor;
    private final GoogleDriveClient driveClient;
    private final GoogleDriveConfigService configService;
    private final GoogleDriveProperties props;
    private final ObjectMapper mapper;
    private final ExecutorService executor;
    private final ConcurrentHashMap<String, Object> folderLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Object> archiveLocks = new ConcurrentHashMap<>();

    public AttendanceDriveArchiveService(
            AttendanceEvidenceArchiveRepository archives,
            AcademicSessionDriveConfigRepository configs,
            StudentDriveFolderRepository folders,
            StudentProfileRepository profiles,
            StudentAccountRepository accounts,
            DurableEvidenceFileStore fileStore,
            AttendanceImageProcessor imageProcessor,
            GoogleDriveClient driveClient,
            GoogleDriveConfigService configService,
            GoogleDriveProperties props,
            ObjectMapper mapper) {
        this.archives = archives;
        this.configs = configs;
        this.folders = folders;
        this.profiles = profiles;
        this.accounts = accounts;
        this.fileStore = fileStore;
        this.imageProcessor = imageProcessor;
        this.driveClient = driveClient;
        this.configService = configService;
        this.props = props;
        this.mapper = mapper;
        this.executor = Executors.newFixedThreadPool(Math.max(2, props.getWorkerThreads()));
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdown();
    }

    @Transactional
    public void enqueueCameraSubmission(
            AttendanceRecord record,
            AttendanceEvidence evidence,
            byte[] rawPhotoBytes,
            String submissionMethod,
            EvidenceKind kind) {
        if (record == null || rawPhotoBytes == null || rawPhotoBytes.length == 0) return;
        Long sessionId = record.getStudent().getAcademicSessionId();
        if (sessionId == null) return;

        String uid = resolveUid(record.getStudent().getId());
        int internshipNumber = record.getInternship().getOnboarding().getInternshipNumber();
        String statusLabel = resolveStatusLabel(evidence);

        byte[] processed = imageProcessor.stampAndCompressCameraPhoto(rawPhotoBytes, new AttendanceImageProcessor.StampInfo(
                uid,
                internshipNumber,
                record.getServerSubmittedAt(),
                evidence != null ? evidence.getLatitude() : null,
                evidence != null ? evidence.getLongitude() : null,
                evidence != null ? evidence.getExpectedLatitude() : null,
                evidence != null ? evidence.getExpectedLongitude() : null,
                statusLabel
        ));

        String ext = "jpg";
        String slotSuffix = record.getActiveSlot() != null && record.getActiveSlot() > 1 ? "_slot" + record.getActiveSlot() : "";
        String fileName = FILE_TS_FMT.format(record.getServerSubmittedAt()) + slotSuffix + "." + ext;
        boolean ready = record.getAttendanceResult() == AttendanceResult.PRESENT;

        createAndScheduleArchive(record, evidence, uid, internshipNumber, kind, submissionMethod,
                processed, ext, fileName, "image/jpeg", ready);
    }

    @Transactional
    public void enqueueGeotaggedSubmission(
            AttendanceRecord record,
            AttendanceEvidence evidence,
            byte[] originalBytes,
            String originalFilename,
            String contentType) {
        if (record == null || originalBytes == null || originalBytes.length == 0) return;
        Long sessionId = record.getStudent().getAcademicSessionId();
        if (sessionId == null) return;

        String uid = resolveUid(record.getStudent().getId());
        int internshipNumber = record.getInternship().getOnboarding().getInternshipNumber();
        String ext = extractExtension(originalFilename, contentType, "jpg");
        String mime = (contentType != null && !contentType.isBlank()) ? contentType : ("png".equals(ext) ? "image/png" : "image/jpeg");
        String slotSuffix = record.getActiveSlot() != null && record.getActiveSlot() > 1 ? "_slot" + record.getActiveSlot() : "";
        String fileName = FILE_TS_FMT.format(record.getServerSubmittedAt()) + slotSuffix + "_geotag." + ext;
        boolean ready = record.getAttendanceResult() == AttendanceResult.PRESENT;

        createAndScheduleArchive(record, evidence, uid, internshipNumber, EvidenceKind.GEOTAGGED_PHOTO,
                "UPLOADED_GEOTAG", originalBytes, ext, fileName, mime, ready);
    }

    @Transactional
    public void enqueueOnlineWorkSummaryAndAttachment(
            AttendanceRecord record,
            AttendanceEvidence evidence,
            String workSummary,
            byte[] attachmentBytes,
            String attachmentFilename,
            String attachmentContentType) {
        if (record == null) return;
        Long sessionId = record.getStudent().getAcademicSessionId();
        if (sessionId == null) return;

        String uid = resolveUid(record.getStudent().getId());
        int internshipNumber = record.getInternship().getOnboarding().getInternshipNumber();
        boolean ready = record.getAttendanceResult() == AttendanceResult.PRESENT;
        String slotSuffix = record.getActiveSlot() != null && record.getActiveSlot() > 1 ? "_slot" + record.getActiveSlot() : "";

        if (workSummary != null && !workSummary.isBlank()) {
            try {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("attendanceId", record.getId());
                payload.put("studentUid", uid);
                payload.put("internshipId", record.getInternship().getId());
                payload.put("internshipNumber", internshipNumber);
                payload.put("attendanceDate", record.getAttendanceDate().toString());
                payload.put("submittedAtIst", FILE_TS_FMT.format(record.getServerSubmittedAt()));
                payload.put("dailyWorkSummary", workSummary);
                byte[] jsonBytes = mapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(payload);
                String jsonName = FILE_TS_FMT.format(record.getServerSubmittedAt()) + slotSuffix + "_work.json";
                createAndScheduleArchive(record, evidence, uid, internshipNumber, EvidenceKind.ONLINE_WORK_JSON,
                        "REMOTE_CAPTURE", jsonBytes, "json", jsonName, "application/json", ready);
            } catch (Exception e) {
                log.warn("Failed to serialize online work JSON for attendanceId={}: {}", record.getId(), e.getMessage());
            }
        }

        if (attachmentBytes != null && attachmentBytes.length > 0) {
            String ext = extractExtension(attachmentFilename, attachmentContentType, "bin");
            String mime = (attachmentContentType != null && !attachmentContentType.isBlank()) ? attachmentContentType : "application/octet-stream";
            byte[] storedBytes = attachmentBytes;
            if (mime.startsWith("image/") && !mime.contains("heic") && !mime.contains("heif")) {
                storedBytes = imageProcessor.compressScreenshotOrPhoto(attachmentBytes);
                ext = "jpg";
                mime = "image/jpeg";
            }
            String attName = FILE_TS_FMT.format(record.getServerSubmittedAt()) + slotSuffix + "_evidence." + ext;
            createAndScheduleArchive(record, evidence, uid, internshipNumber, EvidenceKind.ONLINE_WORK_ATTACHMENT,
                    "REMOTE_CAPTURE", storedBytes, ext, attName, mime, ready);
        }
    }

    @Transactional
    public void onAttendanceApproved(Long attendanceId) {
        List<AttendanceEvidenceArchive> list = archives.findAllByAttendanceIdOrderByIdAsc(attendanceId);
        Instant now = Instant.now();
        for (AttendanceEvidenceArchive a : list) {
            if (!a.isReadyForUpload() && a.getUploadStatus() != ArchiveUploadStatus.UPLOADED) {
                a.setReadyForUpload(true);
                a.setUploadStatus(ArchiveUploadStatus.PENDING);
                a.setNextRetryAt(now);
                a.setUpdatedAt(now);
                archives.save(a);
                scheduleAfterCommit(a.getId());
            }
        }
    }

    @Transactional
    public void onAttendanceRejected(Long attendanceId) {
        List<AttendanceEvidenceArchive> list = archives.findAllByAttendanceIdOrderByIdAsc(attendanceId);
        Instant now = Instant.now();
        for (AttendanceEvidenceArchive a : list) {
            if (a.getUploadStatus() != ArchiveUploadStatus.UPLOADED) {
                a.setReadyForUpload(false);
                a.setUpdatedAt(now);
                if (a.getLocalStorageKey() != null) {
                    fileStore.deleteQuietly(a.getLocalStorageKey());
                    a.setLocalStorageKey(null);
                }
                archives.save(a);
            }
        }
    }

    @Transactional
    public void retryManual(Long archiveId) {
        AttendanceEvidenceArchive a = archives.findById(archiveId)
                .orElseThrow(() -> new GoogleDriveException(HttpStatus.NOT_FOUND, "ARCHIVE_NOT_FOUND", "Evidence archive record not found"));
        if (a.getUploadStatus() == ArchiveUploadStatus.UPLOADED) return;
        a.setReadyForUpload(true);
        a.setUploadStatus(ArchiveUploadStatus.PENDING);
        a.setNextRetryAt(Instant.now());
        a.setUpdatedAt(Instant.now());
        archives.save(a);
        scheduleAfterCommit(a.getId());
    }

    @Scheduled(initialDelay = 15000, fixedDelay = 30000)
    public void retryPendingAndRecoverStale() {
        if (!props.isRetryEnabled()) return;
        Instant now = Instant.now();
        Instant staleBefore = now.minusSeconds(300);
        List<AttendanceEvidenceArchive> due = archives.findDueForUpload(now, staleBefore, props.getMaxRetries());
        for (AttendanceEvidenceArchive a : due) {
            executor.submit(() -> processSingleArchive(a.getId()));
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDriveAvailable(GoogleDriveConfigService.DriveAvailableEvent event) {
        triggerPendingForSession(event.academicSessionId());
    }

    public void triggerPendingForSession(Long sessionId) {
        if (sessionId == null) return;
        List<AttendanceEvidenceArchive> pending = archives
                .findAllByAcademicSessionIdAndReadyForUploadTrueAndUploadStatusIn(
                        sessionId, List.of(ArchiveUploadStatus.PENDING, ArchiveUploadStatus.FAILED));
        for (AttendanceEvidenceArchive a : pending) {
            executor.submit(() -> processSingleArchive(a.getId()));
        }
    }

    public void processSingleArchive(Long archiveId) {
        Object lock = archiveLocks.computeIfAbsent(archiveId, k -> new Object());
        synchronized (lock) {
            try {
                processSingleArchiveInternal(archiveId);
            } finally {
                archiveLocks.remove(archiveId, lock);
            }
        }
    }

    private void processSingleArchiveInternal(Long archiveId) {
        Optional<AttendanceEvidenceArchive> opt = archives.findById(archiveId);
        if (opt.isEmpty()) return;
        AttendanceEvidenceArchive a = opt.get();
        if (!a.isReadyForUpload() || a.getUploadStatus() == ArchiveUploadStatus.UPLOADED) return;
        if (a.getDriveFileId() != null && !a.getDriveFileId().isBlank()) {
            markUploadedAndCleanup(a, a.getDriveFileId());
            return;
        }

        if (a.getLocalStorageKey() == null || !fileStore.exists(a.getLocalStorageKey())) {
            markFailed(a, "Temporary local evidence file is missing", false);
            return;
        }

        byte[] content = fileStore.read(a.getLocalStorageKey());
        List<AcademicSessionDriveConfig> sessionDrives = configs
                .findAllByAcademicSessionIdOrderByPrimaryDescIdAsc(a.getAcademicSessionId());
        if (sessionDrives.isEmpty()) {
            markFailed(a, "Google Drive is not configured for academic session " + a.getAcademicSessionId(), true);
            return;
        }

        Optional<AcademicSessionDriveConfig> targetOpt = configService.findActiveUploadDrive(a.getAcademicSessionId(), content.length);
        if (targetOpt.isEmpty()) {
            boolean anyAuthorized = sessionDrives.stream()
                    .anyMatch(c -> c.getEncryptedRefreshToken() != null && c.getConnectionStatus() != DriveConnectionStatus.NOT_CONNECTED);
            if (anyAuthorized) {
                // All connected drives are full: keep in durable PENDING queue without exhausting retries
                Instant now = Instant.now();
                a.setUploadStatus(ArchiveUploadStatus.PENDING);
                a.setNextRetryAt(now.plusSeconds(60));
                a.setLastError("All configured Google Drives for this session are full. Waiting for a Drive with available storage.");
                a.setUpdatedAt(now);
                archives.save(a);
            } else {
                markFailed(a, "Google Drive is not connected for academic session " + a.getAcademicSessionId(), true);
            }
            return;
        }

        a.setUploadStatus(ArchiveUploadStatus.UPLOADING);
        a.setUpdatedAt(Instant.now());
        archives.save(a);

        Set<Long> attemptedDriveIds = new HashSet<>();
        AcademicSessionDriveConfig cfg = targetOpt.get();
        while (cfg != null && attemptedDriveIds.add(cfg.getId())) {
            try {
                String accessToken = configService.validAccessToken(cfg);
                StudentDriveFolder folder = resolveOrCreateStudentInternshipFolder(
                        accessToken, a.getAcademicSessionId(), cfg,
                        a.getStudentUserId(), a.getStudentUid(), a.getInternshipId(), a.getInternshipNumber());

                GoogleDriveClient.DriveFileResult uploaded = driveClient.uploadFile(
                        accessToken, folder.getInternshipFolderId(), a.getFileName(), a.getMimeType(), content);

                a.setDriveConfigId(cfg.getId());
                a.setRootFolderId(cfg.getRootFolderId());
                a.setStudentFolderId(folder.getStudentFolderId());
                a.setInternshipFolderId(folder.getInternshipFolderId());
                markUploadedAndCleanup(a, uploaded.fileId());
                updateDriveUsageAfterUpload(cfg, content.length);
                return;
            } catch (GoogleDriveException ex) {
                if ("DRIVE_QUOTA_EXCEEDED".equals(ex.getCode())) {
                    configService.markDriveFullAndFailoverIfAvailable(cfg, content.length);
                    cfg = configService.findActiveUploadDrive(a.getAcademicSessionId(), content.length).orElse(null);
                    if (cfg == null) {
                        Instant now = Instant.now();
                        a.setUploadStatus(ArchiveUploadStatus.PENDING);
                        a.setNextRetryAt(now.plusSeconds(60));
                        a.setLastError("All configured Google Drives for this session are full. Waiting for a Drive with available storage.");
                        a.setUpdatedAt(now);
                        archives.save(a);
                        return;
                    }
                    continue;
                }
                boolean retryable = ex.isRetryable() || "DRIVE_AUTH_EXPIRED".equals(ex.getCode());
                markFailed(a, ex.getMessage(), retryable);
                return;
            } catch (Exception ex) {
                markFailed(a, "Unexpected Drive upload error: " + ex.getMessage(), true);
                return;
            }
        }
    }

    private void updateDriveUsageAfterUpload(AcademicSessionDriveConfig cfg, long uploadedBytes) {
        if (cfg.isQuotaUnavailable() || cfg.getStorageLimitBytes() == null) return;
        Instant now = Instant.now();
        long used = (cfg.getStorageUsedBytes() != null ? cfg.getStorageUsedBytes() : 0L) + uploadedBytes;
        long avail = Math.max(0L, cfg.getStorageLimitBytes() - used);
        cfg.setStorageUsedBytes(used);
        cfg.setStorageAvailableBytes(avail);
        cfg.setQuotaCheckedAt(now);
        if (avail <= 0L) {
            cfg.setFull(true);
            cfg.setConnectionStatus(DriveConnectionStatus.FULL);
        }
        cfg.setUpdatedAt(now);
        configs.save(cfg);
    }

    private StudentDriveFolder resolveOrCreateStudentInternshipFolder(
            String accessToken,
            Long sessionId,
            AcademicSessionDriveConfig cfg,
            Long studentUserId,
            String studentUid,
            Long internshipId,
            short internshipNumber) {
        String rootFolderId = cfg.getRootFolderId();
        Optional<StudentDriveFolder> cached = folders.findByAcademicSessionIdAndRootFolderIdAndInternshipId(
                sessionId, rootFolderId, internshipId);
        if (cached.isPresent()) return cached.get();

        Object lock = folderLocks.computeIfAbsent(sessionId + ":" + rootFolderId + ":" + studentUserId, k -> new Object());
        synchronized (lock) {
            Optional<StudentDriveFolder> recheck = folders.findByAcademicSessionIdAndRootFolderIdAndInternshipId(
                    sessionId, rootFolderId, internshipId);
            if (recheck.isPresent()) return recheck.get();

            String studentFolderId = folders
                    .findFirstByAcademicSessionIdAndRootFolderIdAndStudentUserId(sessionId, rootFolderId, studentUserId)
                    .map(StudentDriveFolder::getStudentFolderId)
                    .orElseGet(() -> driveClient.findOrCreateFolder(accessToken, rootFolderId, studentUid));

            String subfolderName = "Internship_" + internshipNumber;
            String internshipFolderId = driveClient.findOrCreateFolder(accessToken, studentFolderId, subfolderName);

            Instant now = Instant.now();
            StudentDriveFolder entity = new StudentDriveFolder();
            entity.setAcademicSessionId(sessionId);
            entity.setRootFolderId(rootFolderId);
            entity.setStudentUserId(studentUserId);
            entity.setStudentUid(studentUid);
            entity.setStudentFolderId(studentFolderId);
            entity.setInternshipId(internshipId);
            entity.setInternshipNumber(internshipNumber);
            entity.setInternshipFolderId(internshipFolderId);
            entity.setCreatedAt(now);
            entity.setUpdatedAt(now);
            try {
                return folders.save(entity);
            } catch (DataIntegrityViolationException race) {
                return folders.findByAcademicSessionIdAndRootFolderIdAndInternshipId(sessionId, rootFolderId, internshipId)
                        .orElseThrow(() -> race);
            }
        }
    }

    private void createAndScheduleArchive(
            AttendanceRecord record,
            AttendanceEvidence evidence,
            String uid,
            int internshipNumber,
            EvidenceKind kind,
            String submissionMethod,
            byte[] bytes,
            String ext,
            String fileName,
            String mimeType,
            boolean ready) {
        if (archives.findByAttendanceIdAndEvidenceKind(record.getId(), kind).isPresent()) {
            return;
        }
        String storageKey = fileStore.save(bytes, ext);
        Instant now = Instant.now();
        AttendanceEvidenceArchive a = new AttendanceEvidenceArchive();
        a.setAcademicSessionId(record.getStudent().getAcademicSessionId());
        a.setStudentUserId(record.getStudent().getId());
        a.setStudentUid(uid);
        a.setInternshipId(record.getInternship().getId());
        a.setInternshipNumber((short) internshipNumber);
        a.setAttendanceId(record.getId());
        a.setEvidenceKind(kind);
        a.setSubmissionMethod(submissionMethod);
        a.setLocalStorageKey(storageKey);
        a.setFileName(fileName);
        a.setMimeType(mimeType);
        a.setFileSizeBytes(bytes.length);
        a.setAttendanceDate(record.getAttendanceDate());
        a.setAttendanceTimestamp(record.getServerSubmittedAt());
        if (evidence != null) {
            a.setCapturedLatitude(evidence.getLatitude() != null ? evidence.getLatitude() : evidence.getExifLatitude());
            a.setCapturedLongitude(evidence.getLongitude() != null ? evidence.getLongitude() : evidence.getExifLongitude());
            a.setWorkplaceLatitude(evidence.getExpectedLatitude());
            a.setWorkplaceLongitude(evidence.getExpectedLongitude());
            a.setLocationVerificationStatus(evidence.getLocationVerificationStatus() != null
                    ? evidence.getLocationVerificationStatus().name() : null);
        }
        a.setUploadStatus(ArchiveUploadStatus.PENDING);
        a.setReadyForUpload(ready);
        a.setRetryCount(0);
        a.setNextRetryAt(now);
        a.setCreatedAt(now);
        a.setUpdatedAt(now);
        AttendanceEvidenceArchive saved = archives.save(a);
        if (ready) {
            scheduleAfterCommit(saved.getId());
        }
    }

    private void scheduleAfterCommit(Long archiveId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    executor.submit(() -> processSingleArchive(archiveId));
                }
            });
        } else {
            executor.submit(() -> processSingleArchive(archiveId));
        }
    }

    private void markUploadedAndCleanup(AttendanceEvidenceArchive a, String driveFileId) {
        Instant now = Instant.now();
        String keyToDelete = a.getLocalStorageKey();
        a.setDriveFileId(driveFileId);
        a.setUploadStatus(ArchiveUploadStatus.UPLOADED);
        a.setLastError(null);
        a.setUploadedAt(now);
        a.setUpdatedAt(now);
        a.setLocalStorageKey(null);
        archives.save(a);
        fileStore.deleteQuietly(keyToDelete);
    }

    private void markFailed(AttendanceEvidenceArchive a, String error, boolean retryable) {
        Instant now = Instant.now();
        int nextRetry = a.getRetryCount() + 1;
        long backoffSec = Math.min(3600L, 30L * (1L << Math.min(7, nextRetry)));
        a.setUploadStatus(ArchiveUploadStatus.FAILED);
        a.setRetryCount(nextRetry);
        a.setNextRetryAt(retryable ? now.plusSeconds(backoffSec) : null);
        a.setLastError(error != null && error.length() > 990 ? error.substring(0, 990) : error);
        a.setUpdatedAt(now);
        archives.save(a);
    }

    private String resolveUid(Long studentUserId) {
        String uid = profiles.findByUserId(studentUserId).map(StudentProfile::getUid).orElse(null);
        if (uid == null || uid.isBlank()) {
            uid = accounts.findByUserId(studentUserId).map(StudentAccount::getUid).orElse(null);
        }
        return (uid == null || uid.isBlank()) ? ("STUDENT_" + studentUserId) : uid.trim().replaceAll("[^a-zA-Z0-9_-]", "_");
    }

    private static String resolveStatusLabel(AttendanceEvidence ev) {
        if (ev == null || ev.getLocationVerificationStatus() == null) return "Not Applicable";
        return switch (ev.getLocationVerificationStatus()) {
            case VERIFIED -> "Verified";
            case OUTSIDE_RADIUS -> "Outside Radius";
            case INSUFFICIENT_ACCURACY -> "Low GPS Accuracy";
            case LOCATION_UNAVAILABLE -> "Location Unavailable";
            case WORKPLACE_NOT_APPROVED -> "Workplace Pending";
            case STALE_LOCATION -> "Stale GPS";
            case NOT_APPLICABLE -> "Online / Not Applicable";
        };
    }

    private static String extractExtension(String filename, String contentType, String fallback) {
        if (filename != null && filename.contains(".")) {
            String ext = filename.substring(filename.lastIndexOf('.') + 1).replaceAll("[^a-zA-Z0-9]", "").toLowerCase();
            if (!ext.isBlank()) return ext;
        }
        if (contentType != null) {
            if (contentType.contains("jpeg") || contentType.contains("jpg")) return "jpg";
            if (contentType.contains("png")) return "png";
            if (contentType.contains("pdf")) return "pdf";
            if (contentType.contains("json")) return "json";
        }
        return fallback;
    }
}
