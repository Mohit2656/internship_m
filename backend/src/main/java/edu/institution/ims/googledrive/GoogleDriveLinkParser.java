package edu.institution.ims.googledrive;

import org.springframework.http.HttpStatus;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class GoogleDriveLinkParser {
    private static final Pattern FOLDER_PATH = Pattern.compile("drive\\.google\\.com/(?:drive/(?:u/\\d+/)?folders/|folderview\\?id=|open\\?id=)([a-zA-Z0-9_-]{10,128})");
    private static final Pattern QUERY_ID = Pattern.compile("[?&]id=([a-zA-Z0-9_-]{10,128})");
    private static final Pattern RAW_ID = Pattern.compile("^[a-zA-Z0-9_-]{10,128}$");

    private GoogleDriveLinkParser() {}

    public static String extractFolderId(String input) {
        if (input == null || input.trim().isEmpty()) {
            throw new GoogleDriveException(HttpStatus.BAD_REQUEST, "INVALID_FOLDER_LINK", "Enter a valid Google Drive folder link or folder ID");
        }
        String trimmed = input.trim();
        Matcher m1 = FOLDER_PATH.matcher(trimmed);
        if (m1.find()) return m1.group(1);

        if (trimmed.contains("drive.google.com")) {
            Matcher m2 = QUERY_ID.matcher(trimmed);
            if (m2.find()) return m2.group(1);
            throw new GoogleDriveException(HttpStatus.BAD_REQUEST, "INVALID_FOLDER_LINK", "Could not extract a Google Drive folder ID from the provided link");
        }
        if (RAW_ID.matcher(trimmed).matches()) {
            return trimmed;
        }
        throw new GoogleDriveException(HttpStatus.BAD_REQUEST, "INVALID_FOLDER_LINK", "Invalid Google Drive folder link or folder ID format");
    }
}
