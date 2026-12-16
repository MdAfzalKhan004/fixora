package com.fixora.fixora.dto.response;

import com.fixora.fixora.enums.AiAnalysisSource;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ComplaintDetailResponse(
        Long id,
        String complaintNumber,
        String title,
        String description,
        Long categoryId,
        String categoryName,
        Long departmentId,
        String departmentName,
        Long assignedOfficerId,
        String assignedOfficerName,
        Long citizenId,
        String citizenName,
        String citizenEmail,
        String citizenPhone,
        ComplaintPriority priority,
        ComplaintStatus status,
        String locationAddress,
        String area,
        String landmark,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean isPublic,
        Long aiSuggestedCategoryId,
        String aiSuggestedCategoryName,
        ComplaintPriority aiSuggestedPriority,
        Double aiConfidence,
        String aiExplanation,
        AiAnalysisSource aiAnalysisSource,
        LocalDateTime submittedAt,
        LocalDateTime updatedAt,
        LocalDateTime resolvedAt,
        LocalDateTime closedAt,
        boolean reopenEligible,
        List<AttachmentResponse> attachments,
        List<AssignmentResponse> assignmentHistory,
        List<StatusHistoryResponse> statusHistory,
        FeedbackResponse feedback
) {
}
