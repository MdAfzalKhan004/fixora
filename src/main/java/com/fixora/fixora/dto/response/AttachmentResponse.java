package com.fixora.fixora.dto.response;

import com.fixora.fixora.enums.AttachmentType;

import java.time.LocalDateTime;

public record AttachmentResponse(
        Long id,
        String fileName,
        String contentType,
        Long fileSize,
        AttachmentType attachmentType,
        String downloadUrl,
        LocalDateTime createdAt
) {
}
