package com.fixora.fixora.dto.response;

import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PublicIssueDetailResponse(
        Long id,
        String complaintNumber,
        String title,
        String description,
        String categoryName,
        String departmentName,
        ComplaintPriority priority,
        ComplaintStatus status,
        String locationAddress,
        String area,
        String landmark,
        BigDecimal latitude,
        BigDecimal longitude,
        LocalDateTime submittedAt,
        LocalDateTime updatedAt,
        LocalDateTime resolvedAt,
        LocalDateTime closedAt,
        List<AttachmentResponse> attachments,
        List<StatusHistoryResponse> statusHistory
) {
}
