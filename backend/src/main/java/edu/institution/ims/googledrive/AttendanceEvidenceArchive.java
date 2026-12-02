package edu.institution.ims.googledrive;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "attendance_evidence_archives")
public class AttendanceEvidenceArchive {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "academic_session_id", nullable = false)
    private Long academicSessionId;

    @Column(name = "student_user_id", nullable = false)
    private Long studentUserId;

    @Column(name = "student_uid", nullable = false, length = 50)
    private String studentUid;

    @Column(name = "internship_id", nullable = false)
    private Long internshipId;

    @Column(name = "internship_number", nullable = false)
    private short internshipNumber;

    @Column(name = "attendance_id", nullable = false)
    private Long attendanceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "evidence_kind", nullable = false, length = 30)
    private EvidenceKind evidenceKind;

    @Column(name = "submission_method", nullable = false, length = 30)
    private String submissionMethod;

    @Column(name = "local_storage_key", length = 255)
    private String localStorageKey;

    @Column(name = "drive_config_id")
    private Long driveConfigId;

    @Column(name = "root_folder_id", length = 128)
    private String rootFolderId;

    @Column(name = "student_folder_id", length = 128)
    private String studentFolderId;

    @Column(name = "internship_folder_id", length = 128)
    private String internshipFolderId;

    @Column(name = "drive_file_id", length = 128)
    private String driveFileId;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "mime_type", nullable = false, length = 100)
    private String mimeType;

    @Column(name = "file_size_bytes", nullable = false)
    private long fileSizeBytes;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Column(name = "attendance_timestamp", nullable = false)
    private Instant attendanceTimestamp;

    @Column(name = "captured_latitude", precision = 9, scale = 6)
    private BigDecimal capturedLatitude;

    @Column(name = "captured_longitude", precision = 10, scale = 6)
    private BigDecimal capturedLongitude;

    @Column(name = "workplace_latitude", precision = 9, scale = 6)
    private BigDecimal workplaceLatitude;

    @Column(name = "workplace_longitude", precision = 10, scale = 6)
    private BigDecimal workplaceLongitude;

    @Column(name = "location_verification_status", length = 40)
    private String locationVerificationStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "upload_status", nullable = false, length = 20)
    private ArchiveUploadStatus uploadStatus = ArchiveUploadStatus.PENDING;

    @Column(name = "ready_for_upload", nullable = false)
    private boolean readyForUpload = true;

    @Column(name = "retry_count", nullable = false)
    private int retryCount = 0;

    @Column(name = "next_retry_at")
    private Instant nextRetryAt;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @Column(name = "uploaded_at")
    private Instant uploadedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public AttendanceEvidenceArchive() {}

    public Long getId() { return id; }
    public Long getAcademicSessionId() { return academicSessionId; }
    public void setAcademicSessionId(Long academicSessionId) { this.academicSessionId = academicSessionId; }
    public Long getStudentUserId() { return studentUserId; }
    public void setStudentUserId(Long studentUserId) { this.studentUserId = studentUserId; }
    public String getStudentUid() { return studentUid; }
    public void setStudentUid(String studentUid) { this.studentUid = studentUid; }
    public Long getInternshipId() { return internshipId; }
    public void setInternshipId(Long internshipId) { this.internshipId = internshipId; }
    public short getInternshipNumber() { return internshipNumber; }
    public void setInternshipNumber(short internshipNumber) { this.internshipNumber = internshipNumber; }
    public Long getAttendanceId() { return attendanceId; }
    public void setAttendanceId(Long attendanceId) { this.attendanceId = attendanceId; }
    public EvidenceKind getEvidenceKind() { return evidenceKind; }
    public void setEvidenceKind(EvidenceKind evidenceKind) { this.evidenceKind = evidenceKind; }
    public String getSubmissionMethod() { return submissionMethod; }
    public void setSubmissionMethod(String submissionMethod) { this.submissionMethod = submissionMethod; }
    public String getLocalStorageKey() { return localStorageKey; }
    public void setLocalStorageKey(String localStorageKey) { this.localStorageKey = localStorageKey; }
    public Long getDriveConfigId() { return driveConfigId; }
    public void setDriveConfigId(Long driveConfigId) { this.driveConfigId = driveConfigId; }
    public String getRootFolderId() { return rootFolderId; }
    public void setRootFolderId(String rootFolderId) { this.rootFolderId = rootFolderId; }
    public String getStudentFolderId() { return studentFolderId; }
    public void setStudentFolderId(String studentFolderId) { this.studentFolderId = studentFolderId; }
    public String getInternshipFolderId() { return internshipFolderId; }
    public void setInternshipFolderId(String internshipFolderId) { this.internshipFolderId = internshipFolderId; }
    public String getDriveFileId() { return driveFileId; }
    public void setDriveFileId(String driveFileId) { this.driveFileId = driveFileId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
    public long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }
    public LocalDate getAttendanceDate() { return attendanceDate; }
    public void setAttendanceDate(LocalDate attendanceDate) { this.attendanceDate = attendanceDate; }
    public Instant getAttendanceTimestamp() { return attendanceTimestamp; }
    public void setAttendanceTimestamp(Instant attendanceTimestamp) { this.attendanceTimestamp = attendanceTimestamp; }
    public BigDecimal getCapturedLatitude() { return capturedLatitude; }
    public void setCapturedLatitude(BigDecimal capturedLatitude) { this.capturedLatitude = capturedLatitude; }
    public BigDecimal getCapturedLongitude() { return capturedLongitude; }
    public void setCapturedLongitude(BigDecimal capturedLongitude) { this.capturedLongitude = capturedLongitude; }
    public BigDecimal getWorkplaceLatitude() { return workplaceLatitude; }
    public void setWorkplaceLatitude(BigDecimal workplaceLatitude) { this.workplaceLatitude = workplaceLatitude; }
    public BigDecimal getWorkplaceLongitude() { return workplaceLongitude; }
    public void setWorkplaceLongitude(BigDecimal workplaceLongitude) { this.workplaceLongitude = workplaceLongitude; }
    public String getLocationVerificationStatus() { return locationVerificationStatus; }
    public void setLocationVerificationStatus(String locationVerificationStatus) { this.locationVerificationStatus = locationVerificationStatus; }
    public ArchiveUploadStatus getUploadStatus() { return uploadStatus; }
    public void setUploadStatus(ArchiveUploadStatus uploadStatus) { this.uploadStatus = uploadStatus; }
    public boolean isReadyForUpload() { return readyForUpload; }
    public void setReadyForUpload(boolean readyForUpload) { this.readyForUpload = readyForUpload; }
    public int getRetryCount() { return retryCount; }
    public void setRetryCount(int retryCount) { this.retryCount = retryCount; }
    public Instant getNextRetryAt() { return nextRetryAt; }
    public void setNextRetryAt(Instant nextRetryAt) { this.nextRetryAt = nextRetryAt; }
    public String getLastError() { return lastError; }
    public void setLastError(String lastError) { this.lastError = lastError; }
    public Instant getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(Instant uploadedAt) { this.uploadedAt = uploadedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
