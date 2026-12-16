package com.fixora.fixora.validation;

import com.fixora.fixora.config.AppProperties;
import com.fixora.fixora.exception.FileStorageException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class FileUploadValidator {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Map<String, String> EXTENSION_TO_MIME = Map.of(
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "png", "image/png",
            "webp", "image/webp"
    );

    private final AppProperties appProperties;

    public FileUploadValidator(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public void validateFiles(List<MultipartFile> files, long existingCount) {
        if (files == null || files.isEmpty()) {
            return;
        }
        List<MultipartFile> nonEmpty = files.stream().filter(f -> f != null && !f.isEmpty()).toList();
        int maxFiles = appProperties.getStorage().getMaxFilesPerComplaint();
        if (existingCount + nonEmpty.size() > maxFiles) {
            throw new FileStorageException("A maximum of " + maxFiles + " images are allowed per complaint.");
        }
        for (MultipartFile file : nonEmpty) {
            validateSingleFile(file);
        }
    }

    public String validateSingleFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new FileStorageException("Empty files cannot be uploaded.");
        }
        long maxSize = appProperties.getStorage().getMaxFileSizeBytes();
        if (file.getSize() > maxSize) {
            throw new FileStorageException("File '" + sanitizeDisplayName(file.getOriginalFilename()) + "' exceeds maximum allowed size of " + (maxSize / (1024 * 1024)) + " MB.");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) {
            throw new FileStorageException("Uploaded file must have a valid filename.");
        }
        if (originalName.contains("..") || originalName.contains("/") || originalName.contains("\\")) {
            throw new FileStorageException("Unsafe filename detected.");
        }

        String ext = extractExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new FileStorageException("Unsupported file extension. Allowed types: JPG, JPEG, PNG, WEBP.");
        }

        String contentType = file.getContentType();
        String expectedMime = EXTENSION_TO_MIME.get(ext);
        if (contentType == null || !isCompatibleMime(contentType.toLowerCase(Locale.ROOT), expectedMime)) {
            throw new FileStorageException("Invalid content type for image file '" + sanitizeDisplayName(originalName) + "'.");
        }

        if (!matchesMagicBytes(file, ext)) {
            throw new FileStorageException("File content does not match a valid JPG, PNG, or WEBP image.");
        }

        return ext;
    }

    public String sanitizeDisplayName(String filename) {
        if (filename == null || filename.isBlank()) {
            return "image";
        }
        String base = filename.replace("\\", "/");
        int lastSlash = base.lastIndexOf('/');
        if (lastSlash >= 0) {
            base = base.substring(lastSlash + 1);
        }
        return base.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private boolean isCompatibleMime(String actual, String expected) {
        if (actual.equals(expected)) {
            return true;
        }
        return expected.equals("image/jpeg") && actual.equals("image/jpg");
    }

    private boolean matchesMagicBytes(MultipartFile file, String ext) {
        byte[] header = new byte[12];
        try (InputStream is = file.getInputStream()) {
            int read = is.read(header);
            if (read < 4) {
                return false;
            }
            return switch (ext) {
                case "jpg", "jpeg" -> (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
                case "png" -> read >= 8
                        && (header[0] & 0xFF) == 0x89 && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47
                        && header[4] == 0x0D && header[5] == 0x0A && header[6] == 0x1A && header[7] == 0x0A;
                case "webp" -> read >= 12
                        && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                        && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
                default -> false;
            };
        } catch (IOException ex) {
            throw new FileStorageException("Unable to inspect uploaded file content.", ex);
        }
    }
}
