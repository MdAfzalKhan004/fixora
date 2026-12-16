package com.fixora.fixora.util;

import com.fixora.fixora.dto.response.AssignmentResponse;
import com.fixora.fixora.dto.response.AttachmentResponse;
import com.fixora.fixora.dto.response.CategoryResponse;
import com.fixora.fixora.dto.response.ComplaintDetailResponse;
import com.fixora.fixora.dto.response.ComplaintSummaryResponse;
import com.fixora.fixora.dto.response.DepartmentResponse;
import com.fixora.fixora.dto.response.FeedbackResponse;
import com.fixora.fixora.dto.response.NotificationResponse;
import com.fixora.fixora.dto.response.PagedResponse;
import com.fixora.fixora.dto.response.PublicIssueDetailResponse;
import com.fixora.fixora.dto.response.PublicIssueSummaryResponse;
import com.fixora.fixora.dto.response.StatusHistoryResponse;
import com.fixora.fixora.dto.response.UserResponse;
import com.fixora.fixora.entity.Complaint;
import com.fixora.fixora.entity.ComplaintAssignment;
import com.fixora.fixora.entity.ComplaintAttachment;
import com.fixora.fixora.entity.ComplaintStatusHistory;
import com.fixora.fixora.entity.Department;
import com.fixora.fixora.entity.Feedback;
import com.fixora.fixora.entity.IssueCategory;
import com.fixora.fixora.entity.Notification;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.UserRole;
import org.springframework.data.domain.Page;

import java.util.List;

public final class DtoMapper {

    private DtoMapper() {
    }

    public static UserResponse toUserResponse(User user) {
        Department dept = user.getDepartment();
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                dept != null ? dept.getId() : null,
                dept != null ? dept.getDepartmentName() : null,
                user.isActive(),
                user.isMustChangePassword(),
                user.getCreatedAt()
        );
    }

    public static DepartmentResponse toDepartmentResponse(Department dept) {
        return new DepartmentResponse(
                dept.getId(),
                dept.getDepartmentName(),
                dept.getDescription(),
                dept.isActive(),
                dept.getCreatedAt()
        );
    }

    public static CategoryResponse toCategoryResponse(IssueCategory category) {
        Department dept = category.getDefaultDepartment();
        return new CategoryResponse(
                category.getId(),
                category.getCategoryName(),
                category.getDescription(),
                dept != null ? dept.getId() : null,
                dept != null ? dept.getDepartmentName() : null,
                category.isActive(),
                category.getCreatedAt()
        );
    }

    public static AttachmentResponse toAttachmentResponse(ComplaintAttachment attachment) {
        return new AttachmentResponse(
                attachment.getId(),
                attachment.getFileName(),
                attachment.getContentType(),
                attachment.getFileSize(),
                attachment.getAttachmentType(),
                "/api/v1/attachments/" + attachment.getId(),
                attachment.getCreatedAt()
        );
    }

    public static StatusHistoryResponse toStatusHistoryResponse(ComplaintStatusHistory history) {
        User actor = history.getChangedBy();
        return new StatusHistoryResponse(
                history.getId(),
                history.getPreviousStatus(),
                history.getNewStatus(),
                actor != null ? actor.getFullName() : "System",
                actor != null ? actor.getRole() : null,
                history.getRemarks(),
                history.getCreatedAt()
        );
    }

    public static StatusHistoryResponse toPublicStatusHistoryResponse(ComplaintStatusHistory history) {
        User actor = history.getChangedBy();
        UserRole role = actor != null ? actor.getRole() : null;
        String actorLabel = switch (role) {
            case ADMIN -> "Municipal Administrator";
            case OFFICER -> "Department Officer";
            case CITIZEN -> "Citizen Reporter";
            case null -> "System";
        };
        return new StatusHistoryResponse(
                history.getId(),
                history.getPreviousStatus(),
                history.getNewStatus(),
                actorLabel,
                role,
                history.getRemarks(),
                history.getCreatedAt()
        );
    }

    public static AssignmentResponse toAssignmentResponse(ComplaintAssignment assignment) {
        return new AssignmentResponse(
                assignment.getId(),
                assignment.getDepartment().getId(),
                assignment.getDepartment().getDepartmentName(),
                assignment.getOfficer().getId(),
                assignment.getOfficer().getFullName(),
                assignment.getAssignedBy().getFullName(),
                assignment.getAssignedAt(),
                assignment.getAssignmentRemarks(),
                assignment.isCurrent()
        );
    }

    public static FeedbackResponse toFeedbackResponse(Feedback feedback) {
        return new FeedbackResponse(
                feedback.getId(),
                feedback.getRating(),
                feedback.getComments(),
                feedback.getCitizen().getFullName(),
                feedback.getCreatedAt()
        );
    }

    public static PublicIssueSummaryResponse toPublicIssueSummaryResponse(Complaint c) {
        String desc = c.getDescription();
        String preview = desc.length() > 160 ? desc.substring(0, 157) + "..." : desc;
        return new PublicIssueSummaryResponse(
                c.getId(),
                c.getComplaintNumber(),
                c.getTitle(),
                preview,
                c.getCategory().getCategoryName(),
                c.getDepartment() != null ? c.getDepartment().getDepartmentName() : null,
                c.getPriority(),
                c.getStatus(),
                c.getArea(),
                c.getSubmittedAt(),
                c.getResolvedAt()
        );
    }

    public static PublicIssueDetailResponse toPublicIssueDetailResponse(
            Complaint c,
            List<ComplaintAttachment> attachments,
            List<ComplaintStatusHistory> history
    ) {
        return new PublicIssueDetailResponse(
                c.getId(),
                c.getComplaintNumber(),
                c.getTitle(),
                c.getDescription(),
                c.getCategory().getCategoryName(),
                c.getDepartment() != null ? c.getDepartment().getDepartmentName() : null,
                c.getPriority(),
                c.getStatus(),
                c.getLocationAddress(),
                c.getArea(),
                c.getLandmark(),
                c.getLatitude(),
                c.getLongitude(),
                c.getSubmittedAt(),
                c.getUpdatedAt(),
                c.getResolvedAt(),
                c.getClosedAt(),
                attachments.stream().map(DtoMapper::toAttachmentResponse).toList(),
                history.stream().map(DtoMapper::toPublicStatusHistoryResponse).toList()
        );
    }

    public static ComplaintSummaryResponse toComplaintSummaryResponse(Complaint c) {
        return new ComplaintSummaryResponse(
                c.getId(),
                c.getComplaintNumber(),
                c.getTitle(),
                c.getCategory().getId(),
                c.getCategory().getCategoryName(),
                c.getDepartment() != null ? c.getDepartment().getId() : null,
                c.getDepartment() != null ? c.getDepartment().getDepartmentName() : null,
                c.getAssignedOfficer() != null ? c.getAssignedOfficer().getId() : null,
                c.getAssignedOfficer() != null ? c.getAssignedOfficer().getFullName() : null,
                c.getCitizen().getFullName(),
                c.getPriority(),
                c.getStatus(),
                c.getArea(),
                c.isPublic(),
                c.getSubmittedAt(),
                c.getUpdatedAt(),
                c.getResolvedAt()
        );
    }

    public static ComplaintDetailResponse toComplaintDetailResponse(
            Complaint c,
            boolean reopenEligible,
            List<ComplaintAttachment> attachments,
            List<ComplaintAssignment> assignments,
            List<ComplaintStatusHistory> history,
            Feedback feedback
    ) {
        return new ComplaintDetailResponse(
                c.getId(),
                c.getComplaintNumber(),
                c.getTitle(),
                c.getDescription(),
                c.getCategory().getId(),
                c.getCategory().getCategoryName(),
                c.getDepartment() != null ? c.getDepartment().getId() : null,
                c.getDepartment() != null ? c.getDepartment().getDepartmentName() : null,
                c.getAssignedOfficer() != null ? c.getAssignedOfficer().getId() : null,
                c.getAssignedOfficer() != null ? c.getAssignedOfficer().getFullName() : null,
                c.getCitizen().getId(),
                c.getCitizen().getFullName(),
                c.getCitizen().getEmail(),
                c.getCitizen().getPhone(),
                c.getPriority(),
                c.getStatus(),
                c.getLocationAddress(),
                c.getArea(),
                c.getLandmark(),
                c.getLatitude(),
                c.getLongitude(),
                c.isPublic(),
                c.getAiSuggestedCategory() != null ? c.getAiSuggestedCategory().getId() : null,
                c.getAiSuggestedCategory() != null ? c.getAiSuggestedCategory().getCategoryName() : null,
                c.getAiSuggestedPriority(),
                c.getAiConfidence(),
                c.getAiExplanation(),
                c.getAiAnalysisSource(),
                c.getSubmittedAt(),
                c.getUpdatedAt(),
                c.getResolvedAt(),
                c.getClosedAt(),
                reopenEligible,
                attachments.stream().map(DtoMapper::toAttachmentResponse).toList(),
                assignments.stream().map(DtoMapper::toAssignmentResponse).toList(),
                history.stream().map(DtoMapper::toStatusHistoryResponse).toList(),
                feedback != null ? toFeedbackResponse(feedback) : null
        );
    }

    public static NotificationResponse toNotificationResponse(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getTitle(),
                n.getMessage(),
                n.isRead(),
                n.getCreatedAt()
        );
    }

    public static <T> PagedResponse<T> toPagedResponse(Page<T> page) {
        return new PagedResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }
}
