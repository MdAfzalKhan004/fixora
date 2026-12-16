package com.fixora.fixora.dto.response;

import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;

import java.time.LocalDateTime;

public record ComplaintSummaryResponse(
        Long id,
        String complaintNumber,
        String title,
        Long categoryId,
        String categoryName,
        Long departmentId,
        String departmentName,
        Long assignedOfficerId,
        String assignedOfficerName,
        String citizenName,
        ComplaintPriority priority,
        ComplaintStatus status,
        String area,
        boolean isPublic,
        LocalDateTime submittedAt,
        LocalDateTime updatedAt,
        LocalDateTime resolvedAt
) {
}
