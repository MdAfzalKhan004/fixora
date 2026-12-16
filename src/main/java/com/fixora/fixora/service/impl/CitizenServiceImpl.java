package com.fixora.fixora.service.impl;

import com.fixora.fixora.dto.request.CloseComplaintRequest;
import com.fixora.fixora.dto.request.CreateComplaintRequest;
import com.fixora.fixora.dto.request.FeedbackRequest;
import com.fixora.fixora.dto.request.ReopenComplaintRequest;
import com.fixora.fixora.dto.request.UpdateProfileRequest;
import com.fixora.fixora.dto.response.AiAnalysisResponse;
import com.fixora.fixora.dto.response.CitizenDashboardResponse;
import com.fixora.fixora.dto.response.ComplaintDetailResponse;
import com.fixora.fixora.dto.response.ComplaintSummaryResponse;
import com.fixora.fixora.dto.response.FeedbackResponse;
import com.fixora.fixora.dto.response.PagedResponse;
import com.fixora.fixora.dto.response.UserResponse;
import com.fixora.fixora.entity.Complaint;
import com.fixora.fixora.entity.Feedback;
import com.fixora.fixora.entity.IssueCategory;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.AttachmentType;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.exception.BadRequestException;
import com.fixora.fixora.exception.ConflictException;
import com.fixora.fixora.exception.ForbiddenOperationException;
import com.fixora.fixora.exception.ResourceNotFoundException;
import com.fixora.fixora.repository.ComplaintAssignmentRepository;
import com.fixora.fixora.repository.ComplaintRepository;
import com.fixora.fixora.repository.FeedbackRepository;
import com.fixora.fixora.repository.IssueCategoryRepository;
import com.fixora.fixora.repository.NotificationRepository;
import com.fixora.fixora.repository.UserRepository;
import com.fixora.fixora.service.AiCategorizationService;
import com.fixora.fixora.service.CitizenService;
import com.fixora.fixora.service.FileStorageService;
import com.fixora.fixora.service.NotificationService;
import com.fixora.fixora.util.ComplaintNumberGenerator;
import com.fixora.fixora.util.ComplaintSpecifications;
import com.fixora.fixora.util.DtoMapper;
import com.fixora.fixora.validation.ComplaintTransitionValidator;
import com.fixora.fixora.validation.FileUploadValidator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class CitizenServiceImpl implements CitizenService {

    private final ComplaintRepository complaintRepository;
    private final IssueCategoryRepository categoryRepository;
    private final ComplaintAssignmentRepository assignmentRepository;
    private final FeedbackRepository feedbackRepository;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final ComplaintNumberGenerator complaintNumberGenerator;
    private final AiCategorizationService aiCategorizationService;
    private final FileStorageService fileStorageService;
    private final FileUploadValidator fileUploadValidator;
    private final ComplaintTransitionValidator transitionValidator;
    private final NotificationService notificationService;
    private final ComplaintSupport complaintSupport;

    public CitizenServiceImpl(
            ComplaintRepository complaintRepository,
            IssueCategoryRepository categoryRepository,
            ComplaintAssignmentRepository assignmentRepository,
            FeedbackRepository feedbackRepository,
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            ComplaintNumberGenerator complaintNumberGenerator,
            AiCategorizationService aiCategorizationService,
            FileStorageService fileStorageService,
            FileUploadValidator fileUploadValidator,
            ComplaintTransitionValidator transitionValidator,
            NotificationService notificationService,
            ComplaintSupport complaintSupport
    ) {
        this.complaintRepository = complaintRepository;
        this.categoryRepository = categoryRepository;
        this.assignmentRepository = assignmentRepository;
        this.feedbackRepository = feedbackRepository;
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.complaintNumberGenerator = complaintNumberGenerator;
        this.aiCategorizationService = aiCategorizationService;
        this.fileStorageService = fileStorageService;
        this.fileUploadValidator = fileUploadValidator;
        this.transitionValidator = transitionValidator;
        this.notificationService = notificationService;
        this.complaintSupport = complaintSupport;
    }

    @Override
    @Transactional(readOnly = true)
    public CitizenDashboardResponse getDashboard(Long citizenId) {
        long total = complaintRepository.countByCitizenId(citizenId);
        long open = complaintRepository.countByCitizenIdAndStatusIn(
                citizenId,
                List.of(
                        ComplaintStatus.SUBMITTED,
                        ComplaintStatus.UNDER_REVIEW,
                        ComplaintStatus.ASSIGNED,
                        ComplaintStatus.IN_PROGRESS,
                        ComplaintStatus.REOPENED
                )
        );
        long resolved = complaintRepository.countByCitizenIdAndStatus(citizenId, ComplaintStatus.RESOLVED);
        long closed = complaintRepository.countByCitizenIdAndStatus(citizenId, ComplaintStatus.CLOSED);
        long unreadNotifications = notificationRepository.countByUserIdAndReadFalse(citizenId);

        Page<Complaint> recent = complaintRepository.findAll(
                ComplaintSpecifications.filter(null, null, null, citizenId, null, null, null, null),
                PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "submittedAt"))
        );

        return new CitizenDashboardResponse(
                total,
                open,
                resolved,
                closed,
                unreadNotifications,
                recent.getContent().stream().map(DtoMapper::toComplaintSummaryResponse).toList()
        );
    }

    @Override
    @Transactional
    public ComplaintDetailResponse createComplaint(
            Long citizenId,
            CreateComplaintRequest request,
            List<MultipartFile> images
    ) {
        fileUploadValidator.validateFiles(images, 0);

        User citizen = complaintSupport.getUserOrThrow(citizenId);
        IssueCategory category = categoryRepository.findWithDepartmentById(request.getCategoryId())
                .filter(categoryToCheck -> categoryToCheck.isActive())
                .orElseThrow(() -> new BadRequestException("Selected issue category is invalid or inactive."));

        AiAnalysisResponse aiSuggestion = aiCategorizationService.analyze(request.getTitle(), request.getDescription());
        IssueCategory aiCategory = null;
        if (aiSuggestion.suggestedCategoryId() != null) {
            aiCategory = categoryRepository.findById(aiSuggestion.suggestedCategoryId()).orElse(null);
        }

        ComplaintPriority resolvedPriority = request.getPriority() != null
                ? request.getPriority()
                : (aiSuggestion.suggestedPriority() != null ? aiSuggestion.suggestedPriority() : ComplaintPriority.MEDIUM);

        Complaint complaint = new Complaint();
        complaint.setComplaintNumber(complaintNumberGenerator.nextComplaintNumber());
        complaint.setCitizen(citizen);
        complaint.setTitle(request.getTitle().trim());
        complaint.setDescription(request.getDescription().trim());
        complaint.setCategory(category);
        complaint.setPriority(resolvedPriority);
        complaint.setAiSuggestedCategory(aiCategory);
        complaint.setAiSuggestedPriority(aiSuggestion.suggestedPriority());
        complaint.setAiConfidence(aiSuggestion.confidence());
        complaint.setAiExplanation(aiSuggestion.explanation());
        complaint.setAiAnalysisSource(aiSuggestion.analysisSource());
        complaint.setStatus(ComplaintStatus.SUBMITTED);
        complaint.setLocationAddress(request.getLocationAddress().trim());
        complaint.setArea(request.getArea().trim());
        complaint.setLandmark(request.getLandmark() != null ? request.getLandmark().trim() : null);
        complaint.setLatitude(request.getLatitude());
        complaint.setLongitude(request.getLongitude());
        complaint.setPublic(request.getIsPublic() == null || request.getIsPublic());

        Complaint saved = complaintRepository.save(complaint);

        fileStorageService.storeAttachments(saved, citizen, images, AttachmentType.CITIZEN_EVIDENCE);

        complaintSupport.recordStatusHistory(
                saved,
                null,
                ComplaintStatus.SUBMITTED,
                citizen,
                "Complaint submitted by citizen."
        );

        notificationService.notifyUser(
                citizen,
                "Complaint Submitted: " + saved.getComplaintNumber(),
                "Your complaint '" + saved.getTitle() + "' has been received and queued for review."
        );
        notificationService.notifyAdmins(
                "New Complaint Submitted: " + saved.getComplaintNumber(),
                "A new " + saved.getPriority() + " complaint was submitted in " + saved.getArea() + "."
        );

        return complaintSupport.toDetailResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ComplaintSummaryResponse> getMyComplaints(
            Long citizenId,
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
                ComplaintSpecifications.filter(search, categoryId, null, citizenId, null, priority, status, null),
                pageable
        );
        return DtoMapper.toPagedResponse(result.map(DtoMapper::toComplaintSummaryResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public ComplaintDetailResponse getMyComplaintById(Long citizenId, Long complaintId) {
        Complaint complaint = getOwnedComplaintOrThrow(citizenId, complaintId);
        return complaintSupport.toDetailResponse(complaint);
    }

    @Override
    @Transactional
    public ComplaintDetailResponse reopenComplaint(
            Long citizenId,
            Long complaintId,
            ReopenComplaintRequest request
    ) {
        Complaint complaint = getOwnedComplaintOrThrow(citizenId, complaintId);
        transitionValidator.validateCitizenReopen(complaint.getStatus(), complaint.getResolvedAt());

        User citizen = complaint.getCitizen();
        User previousOfficer = complaint.getAssignedOfficer();
        ComplaintStatus previousStatus = complaint.getStatus();

        assignmentRepository.findByComplaintIdAndCurrentTrue(complaintId).ifPresent(current -> {
            current.setCurrent(false);
            assignmentRepository.save(current);
        });

        complaint.setStatus(ComplaintStatus.REOPENED);
        complaint.setAssignedOfficer(null);
        complaint.setResolvedAt(null);
        Complaint saved = complaintRepository.save(complaint);

        complaintSupport.recordStatusHistory(
                saved,
                previousStatus,
                ComplaintStatus.REOPENED,
                citizen,
                request.remarks().trim()
        );

        notificationService.notifyAdmins(
                "Complaint Reopened: " + saved.getComplaintNumber(),
                "Citizen reopened resolved complaint '" + saved.getTitle() + "'. Re-review and assignment required."
        );
        if (previousOfficer != null) {
            notificationService.notifyUser(
                    previousOfficer,
                    "Complaint Reopened: " + saved.getComplaintNumber(),
                    "Complaint '" + saved.getTitle() + "' was reopened by the citizen and returned to admin review."
            );
        }

        return complaintSupport.toDetailResponse(saved);
    }

    @Override
    @Transactional
    public ComplaintDetailResponse closeComplaint(
            Long citizenId,
            Long complaintId,
            CloseComplaintRequest request
    ) {
        Complaint complaint = getOwnedComplaintOrThrow(citizenId, complaintId);
        transitionValidator.validateCitizenClose(complaint.getStatus());

        User citizen = complaint.getCitizen();
        ComplaintStatus previousStatus = complaint.getStatus();
        complaint.setStatus(ComplaintStatus.CLOSED);
        complaint.setClosedAt(LocalDateTime.now(ZoneOffset.UTC));
        Complaint saved = complaintRepository.save(complaint);

        String remarks = (request != null && request.remarks() != null && !request.remarks().isBlank())
                ? request.remarks().trim()
                : "Resolution confirmed and closed by citizen.";

        complaintSupport.recordStatusHistory(saved, previousStatus, ComplaintStatus.CLOSED, citizen, remarks);

        if (saved.getAssignedOfficer() != null) {
            notificationService.notifyUser(
                    saved.getAssignedOfficer(),
                    "Complaint Closed: " + saved.getComplaintNumber(),
                    "Citizen confirmed resolution and closed complaint '" + saved.getTitle() + "'."
            );
        }
        notificationService.notifyAdmins(
                "Complaint Closed: " + saved.getComplaintNumber(),
                "Citizen confirmed resolution for complaint '" + saved.getTitle() + "'."
        );

        return complaintSupport.toDetailResponse(saved);
    }

    @Override
    @Transactional
    public FeedbackResponse submitFeedback(Long citizenId, Long complaintId, FeedbackRequest request) {
        Complaint complaint = getOwnedComplaintOrThrow(citizenId, complaintId);
        if (complaint.getStatus() != ComplaintStatus.RESOLVED && complaint.getStatus() != ComplaintStatus.CLOSED) {
            throw new BadRequestException("Feedback can only be submitted for RESOLVED or CLOSED complaints.");
        }
        if (feedbackRepository.existsByComplaintId(complaintId)) {
            throw new ConflictException("Feedback has already been submitted for this complaint.");
        }

        Feedback feedback = new Feedback();
        feedback.setComplaint(complaint);
        feedback.setCitizen(complaint.getCitizen());
        feedback.setRating(request.rating());
        feedback.setComments(request.comments() != null ? request.comments().trim() : null);

        Feedback saved = feedbackRepository.save(feedback);
        return DtoMapper.toFeedbackResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getProfile(Long citizenId) {
        return DtoMapper.toUserResponse(complaintSupport.getUserOrThrow(citizenId));
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Long citizenId, UpdateProfileRequest request) {
        User user = complaintSupport.getUserOrThrow(citizenId);
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone() != null && !request.phone().isBlank() ? request.phone().trim() : null);
        return DtoMapper.toUserResponse(userRepository.save(user));
    }

    private Complaint getOwnedComplaintOrThrow(Long citizenId, Long complaintId) {
        Complaint complaint = complaintRepository.findDetailedById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found with id: " + complaintId));
        if (!complaint.getCitizen().getId().equals(citizenId)) {
            throw new ForbiddenOperationException("You can only access your own complaints.");
        }
        return complaint;
    }
}
