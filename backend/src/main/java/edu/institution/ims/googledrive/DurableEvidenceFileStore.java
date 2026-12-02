package edu.institution.ims.googledrive;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Component
public class DurableEvidenceFileStore {
    private final Path evidenceRoot;

    public DurableEvidenceFileStore(@Value("${app.file-storage.root:./data/internship-documents}") String root) throws IOException {
        this.evidenceRoot = Paths.get(root).toAbsolutePath().normalize().resolve("attendance-evidence");
        Files.createDirectories(this.evidenceRoot);
    }

    public String save(byte[] bytes, String extension) {
        String safeExt = (extension == null || extension.isBlank()) ? "bin" : extension.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();
        String key = UUID.randomUUID() + "." + safeExt;
        Path dest = resolveSafe(key);
        try {
            Files.write(dest, bytes);
            return key;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to persist durable temporary evidence file", e);
        }
    }

    public byte[] read(String key) {
        Path path = resolveSafe(key);
        try {
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new IllegalStateException("Durable temporary evidence file could not be read: " + key, e);
        }
    }

    public boolean exists(String key) {
        if (key == null || key.isBlank()) return false;
        return Files.exists(resolveSafe(key));
    }

    public void deleteQuietly(String key) {
        if (key == null || key.isBlank()) return;
        try {
            Files.deleteIfExists(resolveSafe(key));
        } catch (IOException ignored) {
        }
    }

    public long getUsableSpaceBytes() {
        try {
            return Files.getFileStore(evidenceRoot).getUsableSpace();
        } catch (IOException e) {
            return -1L;
        }
    }

    public long getTotalSpaceBytes() {
        try {
            return Files.getFileStore(evidenceRoot).getTotalSpace();
        } catch (IOException e) {
            return -1L;
        }
    }

    public long getStagingUsedBytes() {
        try (var stream = Files.list(evidenceRoot)) {
            return stream.filter(Files::isRegularFile).mapToLong(p -> {
                try {
                    return Files.size(p);
                } catch (IOException e) {
                    return 0L;
                }
            }).sum();
        } catch (IOException e) {
            return 0L;
        }
    }

    private Path resolveSafe(String key) {
        if (key == null || !key.matches("^[0-9a-fA-F-]{36}\\.[a-z0-9]{1,10}$")) {
            throw new IllegalArgumentException("Invalid evidence storage key");
        }
        Path p = evidenceRoot.resolve(key).normalize();
        if (!p.startsWith(evidenceRoot)) {
            throw new SecurityException("Path traversal blocked");
        }
        return p;
    }
}
