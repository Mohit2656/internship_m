package edu.institution.ims.googledrive;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "academic_session_drive_configs")
public class AcademicSessionDriveConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "academic_session_id", nullable = false)
    private Long academicSessionId;

    @Column(name = "drive_name", length = 255)
    private String driveName;

    @Column(name = "is_primary", nullable = false)
    private boolean primary;

    @Column(name = "folder_url", length = 1000)
    private String folderUrl;

    @Column(name = "root_folder_id", nullable = false, unique = true, length = 128)
    private String rootFolderId;

    @Column(name = "root_folder_name", length = 255)
    private String rootFolderName;

    @Column(name = "encrypted_refresh_token", columnDefinition = "TEXT")
    private String encryptedRefreshToken;

    @Column(name = "encrypted_access_token", columnDefinition = "TEXT")
    private String encryptedAccessToken;

    @Column(name = "access_token_expires_at")
    private Instant accessTokenExpiresAt;

    @Column(name = "connected_email", length = 254)
    private String connectedEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "connection_status", nullable = false, length = 30)
    private DriveConnectionStatus connectionStatus = DriveConnectionStatus.NOT_CONNECTED;

    @Column(name = "storage_limit_bytes")
    private Long storageLimitBytes;

    @Column(name = "storage_used_bytes")
    private Long storageUsedBytes;

    @Column(name = "storage_available_bytes")
    private Long storageAvailableBytes;

    @Column(name = "quota_checked_at")
    private Instant quotaCheckedAt;

    @Column(name = "is_full", nullable = false)
    private boolean full;

    @Column(name = "quota_unavailable", nullable = false)
    private boolean quotaUnavailable;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @Column(name = "last_tested_at")
    private Instant lastTestedAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public AcademicSessionDriveConfig() {}

    public Long getId() { return id; }
    public Long getAcademicSessionId() { return academicSessionId; }
    public void setAcademicSessionId(Long academicSessionId) { this.academicSessionId = academicSessionId; }
    public String getDriveName() { return driveName; }
    public void setDriveName(String driveName) { this.driveName = driveName; }
    public boolean isPrimary() { return primary; }
    public void setPrimary(boolean primary) { this.primary = primary; }
    public String getFolderUrl() { return folderUrl; }
    public void setFolderUrl(String folderUrl) { this.folderUrl = folderUrl; }
    public String getRootFolderId() { return rootFolderId; }
    public void setRootFolderId(String rootFolderId) { this.rootFolderId = rootFolderId; }
    public String getRootFolderName() { return rootFolderName; }
    public void setRootFolderName(String rootFolderName) { this.rootFolderName = rootFolderName; }
    public String getEncryptedRefreshToken() { return encryptedRefreshToken; }
    public void setEncryptedRefreshToken(String encryptedRefreshToken) { this.encryptedRefreshToken = encryptedRefreshToken; }
    public String getEncryptedAccessToken() { return encryptedAccessToken; }
    public void setEncryptedAccessToken(String encryptedAccessToken) { this.encryptedAccessToken = encryptedAccessToken; }
    public Instant getAccessTokenExpiresAt() { return accessTokenExpiresAt; }
    public void setAccessTokenExpiresAt(Instant accessTokenExpiresAt) { this.accessTokenExpiresAt = accessTokenExpiresAt; }
    public String getConnectedEmail() { return connectedEmail; }
    public void setConnectedEmail(String connectedEmail) { this.connectedEmail = connectedEmail; }
    public DriveConnectionStatus getConnectionStatus() { return connectionStatus; }
    public void setConnectionStatus(DriveConnectionStatus connectionStatus) { this.connectionStatus = connectionStatus; }
    public Long getStorageLimitBytes() { return storageLimitBytes; }
    public void setStorageLimitBytes(Long storageLimitBytes) { this.storageLimitBytes = storageLimitBytes; }
    public Long getStorageUsedBytes() { return storageUsedBytes; }
    public void setStorageUsedBytes(Long storageUsedBytes) { this.storageUsedBytes = storageUsedBytes; }
    public Long getStorageAvailableBytes() { return storageAvailableBytes; }
    public void setStorageAvailableBytes(Long storageAvailableBytes) { this.storageAvailableBytes = storageAvailableBytes; }
    public Instant getQuotaCheckedAt() { return quotaCheckedAt; }
    public void setQuotaCheckedAt(Instant quotaCheckedAt) { this.quotaCheckedAt = quotaCheckedAt; }
    public boolean isFull() { return full; }
    public void setFull(boolean full) { this.full = full; }
    public boolean isQuotaUnavailable() { return quotaUnavailable; }
    public void setQuotaUnavailable(boolean quotaUnavailable) { this.quotaUnavailable = quotaUnavailable; }
    public String getLastError() { return lastError; }
    public void setLastError(String lastError) { this.lastError = lastError; }
    public Instant getLastTestedAt() { return lastTestedAt; }
    public void setLastTestedAt(Instant lastTestedAt) { this.lastTestedAt = lastTestedAt; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
