package edu.institution.ims.googledrive;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
public class HttpGoogleDriveClient implements GoogleDriveClient {
    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";
    private static final String USERINFO_URL = "https://www.googleapis.com/oauth2/v2/userinfo";
    private static final String DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files";
    private static final String DRIVE_ABOUT_URL = "https://www.googleapis.com/drive/v3/about?fields=storageQuota";
    private static final String DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,size";

    private final GoogleDriveProperties props;
    private final ObjectMapper mapper;
    private final HttpClient http;

    public HttpGoogleDriveClient(GoogleDriveProperties props, ObjectMapper mapper) {
        this.props = props;
        this.mapper = mapper;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public OAuthTokens exchangeCode(String code, String redirectUri) {
        ensureConfigured();
        String form = "code=" + enc(code)
                + "&client_id=" + enc(props.getClientId())
                + "&client_secret=" + enc(props.getClientSecret())
                + "&redirect_uri=" + enc(redirectUri)
                + "&grant_type=authorization_code";
        JsonNode json = postForm(TOKEN_URL, form);
        String accessToken = json.path("access_token").asText("");
        String refreshToken = json.path("refresh_token").asText(null);
        long expiresIn = json.path("expires_in").asLong(3600);
        if (accessToken.isBlank()) {
            throw new GoogleDriveException(HttpStatus.BAD_GATEWAY, "DRIVE_OAUTH_FAILED", "Google OAuth did not return an access token", true);
        }
        String email = fetchEmail(accessToken);
        return new OAuthTokens(accessToken, refreshToken, Instant.now().plusSeconds(Math.max(60, expiresIn - 60)), email);
    }

    @Override
    public OAuthTokens refreshAccessToken(String refreshToken) {
        ensureConfigured();
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new GoogleDriveException(HttpStatus.UNAUTHORIZED, "DRIVE_AUTH_EXPIRED", "Google Drive refresh token is missing; reconnect Google Drive", false);
        }
        String form = "refresh_token=" + enc(refreshToken)
                + "&client_id=" + enc(props.getClientId())
                + "&client_secret=" + enc(props.getClientSecret())
                + "&grant_type=refresh_token";
        JsonNode json = postForm(TOKEN_URL, form);
        String accessToken = json.path("access_token").asText("");
        long expiresIn = json.path("expires_in").asLong(3600);
        if (accessToken.isBlank()) {
            throw new GoogleDriveException(HttpStatus.UNAUTHORIZED, "DRIVE_AUTH_EXPIRED", "Failed to refresh Google Drive access token", false);
        }
        return new OAuthTokens(accessToken, refreshToken, Instant.now().plusSeconds(Math.max(60, expiresIn - 60)), null);
    }

    @Override
    public DriveFolderInfo verifyFolderAccess(String accessToken, String folderId) {
        String url = DRIVE_FILES_URL + "/" + enc(folderId) + "?fields=id,name,mimeType,capabilities(canAddChildren),trashed&supportsAllDrives=true";
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .header("Authorization", "Bearer " + accessToken)
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        JsonNode json = sendJson(req);
        String mime = json.path("mimeType").asText("");
        boolean trashed = json.path("trashed").asBoolean(false);
        if (!"application/vnd.google-apps.folder".equals(mime) || trashed) {
            throw new GoogleDriveException(HttpStatus.BAD_REQUEST, "INVALID_FOLDER", "Target Google Drive ID is not an active folder");
        }
        boolean canAdd = json.path("capabilities").path("canAddChildren").asBoolean(false);
        if (!canAdd) {
            throw new GoogleDriveException(HttpStatus.FORBIDDEN, "DRIVE_PERMISSION_DENIED", "Authenticated Google account does not have permission to create folders or upload files in this folder");
        }
        return new DriveFolderInfo(json.path("id").asText(), json.path("name").asText("Google Drive Folder"), true);
    }

    @Override
    public DriveStorageQuota fetchStorageQuota(String accessToken) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(DRIVE_ABOUT_URL))
                    .header("Authorization", "Bearer " + accessToken)
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();
            JsonNode json = sendJson(req);
            JsonNode q = json.path("storageQuota");
            if (q.isMissingNode() || q.isNull()) {
                return new DriveStorageQuota(null, null, null, true);
            }
            Long limit = q.hasNonNull("limit") ? q.path("limit").asLong() : null;
            Long usage = q.hasNonNull("usage") ? q.path("usage").asLong() : null;
            Long usageInDrive = q.hasNonNull("usageInDrive") ? q.path("usageInDrive").asLong() : usage;
            boolean unavailable = (limit == null || limit <= 0L);
            return new DriveStorageQuota(limit, usage, usageInDrive, unavailable);
        } catch (GoogleDriveException ex) {
            throw ex;
        } catch (Exception ex) {
            return new DriveStorageQuota(null, null, null, true);
        }
    }

    @Override
    public String findOrCreateFolder(String accessToken, String parentFolderId, String folderName) {
        String safeName = folderName.replace("'", "\\'");
        String q = "name = '" + safeName + "' and '" + parentFolderId + "' in parents and mimeType = 'application/vnd.google-apps.folder' and trashed = false";
        String searchUrl = DRIVE_FILES_URL + "?q=" + enc(q) + "&fields=files(id,name)&pageSize=1&supportsAllDrives=true&includeItemsFromAllDrives=true";
        HttpRequest searchReq = HttpRequest.newBuilder(URI.create(searchUrl))
                .header("Authorization", "Bearer " + accessToken)
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        JsonNode searchRes = sendJson(searchReq);
        JsonNode files = searchRes.path("files");
        if (files.isArray() && !files.isEmpty()) {
            return files.get(0).path("id").asText();
        }
        try {
            String body = mapper.writeValueAsString(Map.of(
                    "name", folderName,
                    "mimeType", "application/vnd.google-apps.folder",
                    "parents", new String[]{parentFolderId}
            ));
            HttpRequest createReq = HttpRequest.newBuilder(URI.create(DRIVE_FILES_URL + "?fields=id&supportsAllDrives=true"))
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(15))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            JsonNode created = sendJson(createReq);
            String id = created.path("id").asText("");
            if (id.isBlank()) {
                throw new GoogleDriveException(HttpStatus.BAD_GATEWAY, "DRIVE_FOLDER_CREATE_FAILED", "Google Drive did not return a folder ID", true);
            }
            return id;
        } catch (IOException e) {
            throw new GoogleDriveException(HttpStatus.INTERNAL_SERVER_ERROR, "DRIVE_SERIALIZE_ERROR", "Failed to serialize folder creation payload", false);
        }
    }

    @Override
    public DriveFileResult uploadFile(String accessToken, String parentFolderId, String fileName, String mimeType, byte[] content) {
        String boundary = "ims_drive_" + UUID.randomUUID().toString().replace("-", "");
        try {
            String metaJson = mapper.writeValueAsString(Map.of(
                    "name", fileName,
                    "parents", new String[]{parentFolderId}
            ));
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.write(("--" + boundary + "\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(metaJson.getBytes(StandardCharsets.UTF_8));
            out.write(("\r\n--" + boundary + "\r\nContent-Type: " + mimeType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(content);
            out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

            HttpRequest req = HttpRequest.newBuilder(URI.create(DRIVE_UPLOAD_URL + "&supportsAllDrives=true"))
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Content-Type", "multipart/related; boundary=" + boundary)
                    .timeout(Duration.ofSeconds(45))
                    .POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray()))
                    .build();
            JsonNode res = sendJson(req);
            String id = res.path("id").asText("");
            if (id.isBlank()) {
                throw new GoogleDriveException(HttpStatus.BAD_GATEWAY, "DRIVE_UPLOAD_FAILED", "Google Drive did not return a file ID", true);
            }
            long size = res.path("size").asLong(content.length);
            return new DriveFileResult(id, res.path("name").asText(fileName), size);
        } catch (IOException e) {
            throw new GoogleDriveException(HttpStatus.INTERNAL_SERVER_ERROR, "DRIVE_UPLOAD_SERIALIZE_ERROR", "Failed to build multipart upload body", false);
        }
    }

    @Override
    public byte[] downloadFile(String accessToken, String fileId) {
        String url = DRIVE_FILES_URL + "/" + enc(fileId) + "?alt=media&supportsAllDrives=true";
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .header("Authorization", "Bearer " + accessToken)
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();
        try {
            HttpResponse<byte[]> resp = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                return resp.body();
            }
            mapHttpFailure(resp.statusCode(), new String(resp.body(), StandardCharsets.UTF_8));
            return new byte[0];
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GoogleDriveException(HttpStatus.BAD_GATEWAY, "DRIVE_NETWORK_ERROR", "Interrupted while downloading from Google Drive", true);
        } catch (IOException e) {
            throw new GoogleDriveException(HttpStatus.BAD_GATEWAY, "DRIVE_NETWORK_ERROR", "Network error downloading from Google Drive: " + e.getMessage(), true);
        }
    }

    private String fetchEmail(String accessToken) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(USERINFO_URL))
                    .header("Authorization", "Bearer " + accessToken)
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();
            JsonNode res = sendJson(req);
            return res.path("email").asText(null);
        } catch (Exception ignored) {
            return null;
        }
    }

    private JsonNode postForm(String url, String form) {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .timeout(Duration.ofSeconds(15))
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        return sendJson(req);
    }

    private JsonNode sendJson(HttpRequest req) {
        try {
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                return mapper.readTree(resp.body());
            }
            mapHttpFailure(resp.statusCode(), resp.body());
            return mapper.createObjectNode();
        } catch (GoogleDriveException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GoogleDriveException(HttpStatus.BAD_GATEWAY, "DRIVE_NETWORK_ERROR", "Interrupted during Google Drive request", true);
        } catch (IOException e) {
            throw new GoogleDriveException(HttpStatus.BAD_GATEWAY, "DRIVE_NETWORK_ERROR", "Google Drive network failure: " + e.getMessage(), true);
        }
    }

    private void mapHttpFailure(int status, String body) {
        String lower = body == null ? "" : body.toLowerCase();
        if (status == 401 || lower.contains("invalid_grant") || lower.contains("invalid_token")) {
            throw new GoogleDriveException(HttpStatus.UNAUTHORIZED, "DRIVE_AUTH_EXPIRED", "Google Drive OAuth token expired or revoked", true);
        }
        if (status == 403 && (lower.contains("storagequotaexceeded") || lower.contains("quota"))) {
            throw new GoogleDriveException(HttpStatus.INSUFFICIENT_STORAGE, "DRIVE_QUOTA_EXCEEDED", "Google Drive storage quota exceeded", false);
        }
        if (status == 403) {
            throw new GoogleDriveException(HttpStatus.FORBIDDEN, "DRIVE_PERMISSION_DENIED", "Google Drive permission denied for target folder", false);
        }
        if (status == 404) {
            throw new GoogleDriveException(HttpStatus.NOT_FOUND, "DRIVE_NOT_FOUND", "Google Drive folder or file not found", false);
        }
        if (status == 429 || status >= 500) {
            throw new GoogleDriveException(HttpStatus.BAD_GATEWAY, "DRIVE_RATE_OR_SERVER_ERROR", "Google Drive temporary error (HTTP " + status + ")", true);
        }
        throw new GoogleDriveException(HttpStatus.BAD_GATEWAY, "DRIVE_API_ERROR", "Google Drive API returned HTTP " + status, false);
    }

    private void ensureConfigured() {
        if (props.getClientId() == null || props.getClientId().isBlank() || props.getClientSecret() == null || props.getClientSecret().isBlank()) {
            throw new GoogleDriveException(HttpStatus.CONFLICT, "DRIVE_OAUTH_NOT_CONFIGURED",
                    "Google Drive OAuth credentials (GOOGLE_DRIVE_CLIENT_ID / GOOGLE_DRIVE_CLIENT_SECRET) are not configured on the server");
        }
    }

    private static String enc(String v) {
        return URLEncoder.encode(v == null ? "" : v, StandardCharsets.UTF_8);
    }
}
