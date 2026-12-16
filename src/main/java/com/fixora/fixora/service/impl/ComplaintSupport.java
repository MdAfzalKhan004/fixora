package com.fixora.fixora.service.impl;

import com.fixora.fixora.dto.response.ComplaintDetailResponse;
import com.fixora.fixora.entity.Complaint;
import com.fixora.fixora.entity.ComplaintAssignment;
import com.fixora.fixora.entity.ComplaintAttachment;
import com.fixora.fixora.entity.ComplaintStatusHistory;
import com.fixora.fixora.entity.Feedback;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.exception.ResourceNotFoundException;
import com.fixora.fixora.repository.ComplaintAssignmentRepository;
import com.fixora.fixora.repository.ComplaintAttachmentRepository;
import com.fixora.fixora.repository.ComplaintRepository;
import com.fixora.fixora.repository.ComplaintStatusHistoryRepository;
import com.fixora.fixora.repository.FeedbackRepository;
import com.fixora.fixora.repository.UserRepository;
import com.fixora.fixora.util.DtoMapper;
import com.fixora.fixora.validation.ComplaintTransitionValidator;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ComplaintSupport {

    private final ComplaintRepository complaintRepository;
    private final ComplaintAttachmentRepository attachmentRepository;
    private final ComplaintAssignmentRepository assignmentRepository;
    private final ComplaintStatusHistoryRepository statusHistoryRepository;
    private final FeedbackRepository feedbackRepository;
    private final UserRepository userRepository;
    private final ComplaintTransitionValidator transitionValidator;

    public ComplaintSupport(
            ComplaintRepository complaintRepository,
            ComplaintAttachmentRepository attachmentRepository,
            ComplaintAssignmentRepository assignmentRepository,
            ComplaintStatusHistoryRepository statusHistoryRepository,
            FeedbackRepository feedbackRepository,
            UserRepository userRepository,
            ComplaintTransitionValidator transitionValidator
    ) {
        this.complaintRepository = complaintRepository;
        this.attachmentRepository = attachmentRepository;
        this.assignmentRepository = assignmentRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.feedbackRepository = feedbackRepository;
        this.userRepository = userRepository;
        this.transitionValidator = transitionValidator;
    }

    public Complaint getComplaintOrThrow(Long complaintId) {
        return complaintRepository.findDetailedById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found with id: " + complaintId));
    }

    public User getUserOrThrow(Long userId) {
        return userRepository.findByIdWithDepartment(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
    }

    public ComplaintDetailResponse toDetailResponse(Complaint complaint) {
        List<ComplaintAttachment> attachments = attachmentRepository.findByComplaintIdOrderByCreatedAtAsc(complaint.getId());
        List<ComplaintAssignment> assignments = assignmentRepository.findByComplaintIdOrderByAssignedAtDesc(complaint.getId());
        List<ComplaintStatusHistory> history = statusHistoryRepository.findByComplaintIdOrderByCreatedAtAsc(complaint.getId());
        Feedback feedback = feedbackRepository.findByComplaintId(complaint.getId()).orElse(null);
        boolean reopenEligible = transitionValidator.isReopenEligible(complaint.getStatus(), complaint.getResolvedAt());
        return DtoMapper.toComplaintDetailResponse(complaint, reopenEligible, attachments, assignments, history, feedback);
    }

    public void recordStatusHistory(
            Complaint complaint,
            ComplaintStatus previousStatus,
            ComplaintStatus newStatus,
            User changedBy,
            String remarks
    ) {
        ComplaintStatusHistory history = new ComplaintStatusHistory();
        history.setComplaint(complaint);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setChangedBy(changedBy);
        history.setRemarks(remarks);
        statusHistoryRepository.save(history);
    }

    public Pageable buildComplaintPageable(int page, int size, String sort) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Sort sortSpec = "oldest".equalsIgnoreCase(sort) || "submittedAt,asc".equalsIgnoreCase(sort)
                ? Sort.by(Sort.Direction.ASC, "submittedAt")
                : Sort.by(Sort.Direction.DESC, "submittedAt");
        return PageRequest.of(safePage, safeSize, sortSpec);
    }
}
