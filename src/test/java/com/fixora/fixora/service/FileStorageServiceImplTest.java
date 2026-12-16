package com.fixora.fixora.service;

import com.fixora.fixora.config.AppProperties;
import com.fixora.fixora.entity.Complaint;
import com.fixora.fixora.entity.ComplaintAttachment;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.AttachmentType;
import com.fixora.fixora.enums.UserRole;
import com.fixora.fixora.exception.ForbiddenOperationException;
import com.fixora.fixora.repository.ComplaintAttachmentRepository;
import com.fixora.fixora.security.CustomUserDetails;
import com.fixora.fixora.service.impl.FileStorageServiceImpl;
import com.fixora.fixora.validation.FileUploadValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.InsufficientAuthenticationException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileStorageServiceImplTest {

    @TempDir
    Path tempDir;

    @Mock
    private ComplaintAttachmentRepository attachmentRepository;

    private FileStorageServiceImpl fileStorageService;

    private User citizenOwner;
    private User otherCitizen;
    private User assignedOfficer;
    private User otherOfficer;
    private User admin;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getStorage().setUploadDir(tempDir.toString());
        props.getStorage().setMaxFilesPerComplaint(5);
        props.getStorage().setMaxFileSizeBytes(5 * 1024 * 1024);

        fileStorageService = new FileStorageServiceImpl(props, new FileUploadValidator(props), attachmentRepository);
        fileStorageService.init();

        citizenOwner = user(10L, UserRole.CITIZEN);
        otherCitizen = user(11L, UserRole.CITIZEN);
        assignedOfficer = user(20L, UserRole.OFFICER);
        otherOfficer = user(21L, UserRole.OFFICER);
        admin = user(1L, UserRole.ADMIN);
    }

    @Test
    void storesFileOutsideStaticDirWithUuidNameAndEnforcesPrivateAccess() throws Exception {
        Complaint privateComplaint = new Complaint();
        privateComplaint.setId(77L);
        privateComplaint.setCitizen(citizenOwner);
        privateComplaint.setAssignedOfficer(assignedOfficer);
        privateComplaint.setPublic(false);

        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01};
        MockMultipartFile file = new MockMultipartFile("images", "site-photo.png", "image/png", pngBytes);

        when(attachmentRepository.countByComplaintId(77L)).thenReturn(0L);
        when(attachmentRepository.save(any(ComplaintAttachment.class))).thenAnswer(inv -> {
            ComplaintAttachment a = inv.getArgument(0);
            a.setId(501L);
            return a;
        });

        List<ComplaintAttachment> stored = fileStorageService.storeAttachments(
                privateComplaint, citizenOwner, List.of(file), AttachmentType.CITIZEN_EVIDENCE);

        assertEquals(1, stored.size());
        ComplaintAttachment att = stored.get(0);
        assertNotEquals("site-photo.png", att.getStoredFileName());
        assertTrue(att.getStoredFileName().endsWith(".png"));
        assertTrue(Files.exists(tempDir.resolve(att.getFilePath())));

        when(attachmentRepository.findDetailedById(501L)).thenReturn(Optional.of(att));

        // Anonymous cannot access private complaint attachment
        assertThrows(InsufficientAuthenticationException.class,
                () -> fileStorageService.loadAttachmentForAccess(501L, null));

        // Unrelated citizen and unassigned officer are forbidden
        assertThrows(ForbiddenOperationException.class,
                () -> fileStorageService.loadAttachmentForAccess(501L, new CustomUserDetails(otherCitizen)));
        assertThrows(ForbiddenOperationException.class,
                () -> fileStorageService.loadAttachmentForAccess(501L, new CustomUserDetails(otherOfficer)));

        // Owner, assigned officer, and admin can access
        assertNotNull(fileStorageService.loadAttachmentForAccess(501L, new CustomUserDetails(citizenOwner)));
        assertNotNull(fileStorageService.loadAttachmentForAccess(501L, new CustomUserDetails(assignedOfficer)));
        assertNotNull(fileStorageService.loadAttachmentForAccess(501L, new CustomUserDetails(admin)));
    }

    @Test
    void allowsPublicAttachmentRetrievalWithoutLogin() {
        Complaint publicComplaint = new Complaint();
        publicComplaint.setId(88L);
        publicComplaint.setCitizen(citizenOwner);
        publicComplaint.setPublic(true);

        byte[] jpgBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        MockMultipartFile file = new MockMultipartFile("images", "public.jpg", "image/jpeg", jpgBytes);

        when(attachmentRepository.countByComplaintId(88L)).thenReturn(0L);
        when(attachmentRepository.save(any(ComplaintAttachment.class))).thenAnswer(inv -> {
            ComplaintAttachment a = inv.getArgument(0);
            a.setId(601L);
            return a;
        });

        ComplaintAttachment att = fileStorageService.storeAttachments(
                publicComplaint, citizenOwner, List.of(file), AttachmentType.CITIZEN_EVIDENCE).get(0);
        when(attachmentRepository.findDetailedById(601L)).thenReturn(Optional.of(att));

        FileStorageService.StoredFileResource res = fileStorageService.loadAttachmentForAccess(601L, null);
        assertEquals("image/jpeg", res.contentType());
        assertEquals("public.jpg", res.originalFilename());
    }

    private User user(Long id, UserRole role) {
        User u = new User();
        u.setId(id);
        u.setFullName("User " + id);
        u.setEmail("user" + id + "@example.com");
        u.setPasswordHash("hash");
        u.setRole(role);
        u.setActive(true);
        return u;
    }
}
