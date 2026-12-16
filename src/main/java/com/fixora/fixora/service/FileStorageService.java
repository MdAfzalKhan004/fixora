package com.fixora.fixora.service;

import com.fixora.fixora.entity.Complaint;
import com.fixora.fixora.entity.ComplaintAttachment;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.AttachmentType;
import com.fixora.fixora.security.CustomUserDetails;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface FileStorageService {

    List<ComplaintAttachment> storeAttachments(
            Complaint complaint,
            User uploader,
            List<MultipartFile> files,
            AttachmentType attachmentType
    );

    StoredFileResource loadAttachmentForAccess(Long attachmentId, CustomUserDetails currentUser);

    record StoredFileResource(Resource resource, String contentType, String originalFilename) {
    }
}
