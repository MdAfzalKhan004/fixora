package com.fixora.fixora.service.impl;

import com.fixora.fixora.config.AppProperties;
import com.fixora.fixora.entity.Complaint;
import com.fixora.fixora.entity.ComplaintAttachment;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.AttachmentType;
import com.fixora.fixora.enums.UserRole;
import com.fixora.fixora.exception.FileStorageException;
import com.fixora.fixora.exception.ForbiddenOperationException;
import com.fixora.fixora.exception.ResourceNotFoundException;
import com.fixora.fixora.repository.ComplaintAttachmentRepository;
import com.fixora.fixora.security.CustomUserDetails;
import com.fixora.fixora.service.FileStorageService;
import com.fixora.fixora.validation.FileUploadValidator;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class FileStorageServiceImpl implements FileStorageService {

    private final AppProperties appProperties;
    private final FileUploadValidator fileUploadValidator;
    private final ComplaintAttachmentRepository attachmentRepository;
    private Path rootStorageLocation;

    public FileStorageServiceImpl(
            AppProperties appProperties,
            FileUploadValidator fileUploadValidator,
            ComplaintAttachmentRepository attachmentRepository
    ) {
        this.appProperties = appProperties;
        this.fileUploadValidator = fileUploadValidator;
        this.attachmentRepository = attachmentRepository;
    }

    @PostConstruct
    public void init() {
        this.rootStorageLocation = Paths.get(appProperties.getStorage().getUploadDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootStorageLocation);
        } catch (IOException ex) {
            throw new FileStorageException("Could not initialize upload storage directory.", ex);
        }
    }

    @Override
    @Transactional
    public List<ComplaintAttachment> storeAttachments(
            Complaint complaint,
            User uploader,
            List<MultipartFile> files,
            AttachmentType attachmentType
    ) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }
        List<MultipartFile> nonEmpty = files.stream().filter(f -> f != null && !f.isEmpty()).toList();
        if (nonEmpty.isEmpty()) {
            return List.of();
        }

        long existingCount = attachmentRepository.countByComplaintId(complaint.getId());
        fileUploadValidator.validateFiles(nonEmpty, existingCount);

        Path complaintDir = rootStorageLocation.resolve(String.valueOf(complaint.getId())).normalize();
        if (!complaintDir.startsWith(rootStorageLocation)) {
            throw new FileStorageException("Invalid storage path resolution.");
        }
        try {
            Files.createDirectories(complaintDir);
        } catch (IOException ex) {
            throw new FileStorageException("Could not prepare complaint storage folder.", ex);
        }

        List<ComplaintAttachment> savedAttachments = new ArrayList<>();
        for (MultipartFile file : nonEmpty) {
            String ext = fileUploadValidator.validateSingleFile(file);
            String storedFileName = UUID.randomUUID() + "." + ext;
            Path targetPath = complaintDir.resolve(storedFileName).normalize();
            if (!targetPath.startsWith(complaintDir)) {
                throw new FileStorageException("Unsafe target path detected.");
            }

            try (InputStream is = file.getInputStream()) {
                Files.copy(is, targetPath, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ex) {
                throw new FileStorageException("Failed to store uploaded image.", ex);
            }

            ComplaintAttachment attachment = new ComplaintAttachment();
            attachment.setComplaint(complaint);
            attachment.setFileName(fileUploadValidator.sanitizeDisplayName(file.getOriginalFilename()));
            attachment.setStoredFileName(storedFileName);
            attachment.setFilePath(rootStorageLocation.relativize(targetPath).toString().replace("\\", "/"));
            attachment.setContentType(normalizeContentType(ext));
            attachment.setFileSize(file.getSize());
            attachment.setAttachmentType(attachmentType);
            attachment.setUploadedBy(uploader);
            savedAttachments.add(attachmentRepository.save(attachment));
        }

        return savedAttachments;
    }

    @Override
    @Transactional(readOnly = true)
    public StoredFileResource loadAttachmentForAccess(Long attachmentId, CustomUserDetails currentUser) {
        ComplaintAttachment attachment = attachmentRepository.findDetailedById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found with id: " + attachmentId));

        Complaint complaint = attachment.getComplaint();
        enforceAttachmentAccess(complaint, currentUser);

        Path resolvedPath = rootStorageLocation.resolve(attachment.getFilePath()).normalize();
        if (!resolvedPath.startsWith(rootStorageLocation)) {
            throw new FileStorageException("Invalid attachment path.");
        }

        try {
            Resource resource = new UrlResource(resolvedPath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Attachment file could not be read from storage.");
            }
            return new StoredFileResource(resource, attachment.getContentType(), attachment.getFileName());
        } catch (MalformedURLException ex) {
            throw new FileStorageException("Failed to resolve attachment URL.", ex);
        }
    }

    private void enforceAttachmentAccess(Complaint complaint, CustomUserDetails currentUser) {
        if (complaint.isPublic()) {
            return;
        }
        if (currentUser == null) {
            throw new InsufficientAuthenticationException("Authentication required to view this attachment.");
        }
        UserRole role = currentUser.getRole();
        if (role == UserRole.ADMIN) {
            return;
        }
        if (role == UserRole.CITIZEN && complaint.getCitizen().getId().equals(currentUser.getId())) {
            return;
        }
        if (role == UserRole.OFFICER
                && complaint.getAssignedOfficer() != null
                && complaint.getAssignedOfficer().getId().equals(currentUser.getId())) {
            return;
        }
        throw new ForbiddenOperationException("You do not have permission to access this complaint attachment.");
    }

    private String normalizeContentType(String ext) {
        return switch (ext) {
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> "image/jpeg";
        };
    }
}
