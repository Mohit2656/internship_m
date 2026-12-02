package edu.institution.ims.googledrive;

import java.time.Instant;

public interface GoogleDriveClient {
    record OAuthTokens(String accessToken, String refreshToken, Instant expiresAt, String email) {}
    record DriveFolderInfo(String id, String name, boolean canAddChildren) {}
    record DriveFileResult(String fileId, String name, long sizeBytes) {}
    record DriveStorageQuota(Long limitBytes, Long usageBytes, Long usageInDriveBytes, boolean quotaUnavailable) {}

    OAuthTokens exchangeCode(String code, String redirectUri);
    OAuthTokens refreshAccessToken(String refreshToken);
    DriveFolderInfo verifyFolderAccess(String accessToken, String folderId);
    default DriveStorageQuota fetchStorageQuota(String accessToken) {
        return new DriveStorageQuota(null, null, null, true);
    }
    String findOrCreateFolder(String accessToken, String parentFolderId, String folderName);
    DriveFileResult uploadFile(String accessToken, String parentFolderId, String fileName, String mimeType, byte[] content);
    byte[] downloadFile(String accessToken, String fileId);
}
