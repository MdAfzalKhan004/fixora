package com.fixora.fixora.dto.response;

import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;

import java.time.LocalDateTime;

public record PublicIssueSummaryResponse(
        Long id,
        String complaintNumber,
        String title,
        String descriptionPreview,
        String categoryName,
        String departmentName,
        ComplaintPriority priority,
        ComplaintStatus status,
        String area,
        LocalDateTime submittedAt,
        LocalDateTime resolvedAt
) {
}
