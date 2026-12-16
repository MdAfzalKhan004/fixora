package com.fixora.fixora.validation;

import com.fixora.fixora.config.AppProperties;
import com.fixora.fixora.exception.FileStorageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileUploadValidatorTest {

    private FileUploadValidator validator;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getStorage().setMaxFilesPerComplaint(5);
        props.getStorage().setMaxFileSizeBytes(5 * 1024 * 1024);
        validator = new FileUploadValidator(props);
    }

    @Test
    void acceptsValidPngAndJpegMagicBytes() {
        byte[] pngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        MockMultipartFile png = new MockMultipartFile("images", "photo.png", "image/png", pngHeader);

        assertEquals("png", validator.validateSingleFile(png));
        assertDoesNotThrow(() -> validator.validateFiles(List.of(png), 0));
    }

    @Test
    void rejectsPathTraversalAndUnsupportedContent() {
        byte[] pngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile traversal = new MockMultipartFile("images", "../evil.png", "image/png", pngHeader);
        assertThrows(FileStorageException.class, () -> validator.validateSingleFile(traversal));

        MockMultipartFile spoofed = new MockMultipartFile("images", "fake.png", "image/png", "not-an-image".getBytes());
        assertThrows(FileStorageException.class, () -> validator.validateSingleFile(spoofed));

        MockMultipartFile exe = new MockMultipartFile("images", "script.exe", "application/octet-stream", new byte[]{1, 2, 3, 4});
        assertThrows(FileStorageException.class, () -> validator.validateSingleFile(exe));
    }

    @Test
    void rejectsExceedingMaxFilesPerComplaint() {
        byte[] jpgHeader = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        List<MultipartFile> sixFiles = List.of(
                new MockMultipartFile("images", "1.jpg", "image/jpeg", jpgHeader),
                new MockMultipartFile("images", "2.jpg", "image/jpeg", jpgHeader),
                new MockMultipartFile("images", "3.jpg", "image/jpeg", jpgHeader),
                new MockMultipartFile("images", "4.jpg", "image/jpeg", jpgHeader),
                new MockMultipartFile("images", "5.jpg", "image/jpeg", jpgHeader),
                new MockMultipartFile("images", "6.jpg", "image/jpeg", jpgHeader)
        );
        assertThrows(FileStorageException.class, () -> validator.validateFiles(sixFiles, 0));
    }

    @Test
    void rejectsOversizedFile() {
        byte[] oversized = new byte[5 * 1024 * 1024 + 10];
        oversized[0] = (byte) 0xFF;
        oversized[1] = (byte) 0xD8;
        oversized[2] = (byte) 0xFF;
        MockMultipartFile file = new MockMultipartFile("images", "big.jpg", "image/jpeg", oversized);
        assertThrows(FileStorageException.class, () -> validator.validateSingleFile(file));
    }
}
