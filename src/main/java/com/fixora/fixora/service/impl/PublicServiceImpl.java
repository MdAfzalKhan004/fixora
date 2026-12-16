package com.fixora.fixora.service.impl;

import com.fixora.fixora.dto.response.CategoryResponse;
import com.fixora.fixora.dto.response.PagedResponse;
import com.fixora.fixora.dto.response.PublicIssueDetailResponse;
import com.fixora.fixora.dto.response.PublicIssueSummaryResponse;
import com.fixora.fixora.dto.response.PublicStatsResponse;
import com.fixora.fixora.entity.Complaint;
import com.fixora.fixora.entity.ComplaintAttachment;
import com.fixora.fixora.entity.ComplaintStatusHistory;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.exception.ResourceNotFoundException;
import com.fixora.fixora.repository.ComplaintAttachmentRepository;
import com.fixora.fixora.repository.ComplaintRepository;
import com.fixora.fixora.repository.ComplaintStatusHistoryRepository;
import com.fixora.fixora.repository.DepartmentRepository;
import com.fixora.fixora.repository.FeedbackRepository;
import com.fixora.fixora.repository.IssueCategoryRepository;
import com.fixora.fixora.service.PublicService;
import com.fixora.fixora.util.ComplaintSpecifications;
import com.fixora.fixora.util.DtoMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PublicServiceImpl implements PublicService {

    private final ComplaintRepository complaintRepository;
    private final IssueCategoryRepository categoryRepository;
    private final DepartmentRepository departmentRepository;
    private final FeedbackRepository feedbackRepository;
    private final ComplaintAttachmentRepository attachmentRepository;
    private final ComplaintStatusHistoryRepository statusHistoryRepository;
    private final ComplaintSupport complaintSupport;

    public PublicServiceImpl(
            ComplaintRepository complaintRepository,
            IssueCategoryRepository categoryRepository,
            DepartmentRepository departmentRepository,
            FeedbackRepository feedbackRepository,
            ComplaintAttachmentRepository attachmentRepository,
            ComplaintStatusHistoryRepository statusHistoryRepository,
            ComplaintSupport complaintSupport
    ) {
        this.complaintRepository = complaintRepository;
        this.categoryRepository = categoryRepository;
        this.departmentRepository = departmentRepository;
        this.feedbackRepository = feedbackRepository;
        this.attachmentRepository = attachmentRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.complaintSupport = complaintSupport;
    }

    @Override
    @Transactional(readOnly = true)
    public PublicStatsResponse getStats() {
        long totalPublic = complaintRepository.countByIsPublicTrue();
        long resolvedOrClosed = complaintRepository.countByIsPublicTrueAndStatusIn(
                List.of(ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED));
        long activeInProgress = complaintRepository.countByIsPublicTrueAndStatusIn(
                List.of(
                        ComplaintStatus.SUBMITTED,
                        ComplaintStatus.UNDER_REVIEW,
                        ComplaintStatus.ASSIGNED,
                        ComplaintStatus.IN_PROGRESS,
                        ComplaintStatus.REOPENED
                ));
        long activeDepts = departmentRepository.countByActiveTrue();
        long activeCats = categoryRepository.findByActiveTrueOrderByCategoryNameAsc().size();
        Double avgRating = feedbackRepository.findAverageRating();
        Double roundedAvg = avgRating != null ? Math.round(avgRating * 100.0) / 100.0 : null;

        return new PublicStatsResponse(
                totalPublic,
                resolvedOrClosed,
                activeInProgress,
                activeDepts,
                activeCats,
                roundedAvg
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByCategoryNameAsc().stream()
                .map(DtoMapper::toCategoryResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<PublicIssueSummaryResponse> getPublicIssues(
            String search,
            Long categoryId,
            ComplaintPriority priority,
            ComplaintStatus status,
            int page,
            int size,
            String sort
    ) {
        Pageable pageable = complaintSupport.buildComplaintPageable(page, size, sort);
        Page<Complaint> result = complaintRepository.findAll(
                ComplaintSpecifications.filter(search, categoryId, null, null, null, priority, status, Boolean.TRUE),
                pageable
        );
        return DtoMapper.toPagedResponse(result.map(DtoMapper::toPublicIssueSummaryResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PublicIssueDetailResponse getPublicIssueById(Long id) {
        Complaint complaint = complaintRepository.findDetailedById(id)
                .filter(issue -> issue.isPublic())
                .orElseThrow(() -> new ResourceNotFoundException("Public issue not found with id: " + id));
        List<ComplaintAttachment> attachments = attachmentRepository.findByComplaintIdOrderByCreatedAtAsc(id);
        List<ComplaintStatusHistory> history = statusHistoryRepository.findByComplaintIdOrderByCreatedAtAsc(id);
        return DtoMapper.toPublicIssueDetailResponse(complaint, attachments, history);
    }
}
