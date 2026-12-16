package com.fixora.fixora.service.impl;

import com.fixora.fixora.dto.request.OfficerProgressUpdateRequest;
import com.fixora.fixora.dto.request.OfficerStatusUpdateRequest;
import com.fixora.fixora.dto.request.UpdateProfileRequest;
import com.fixora.fixora.dto.response.ComplaintDetailResponse;
import com.fixora.fixora.dto.response.ComplaintSummaryResponse;
import com.fixora.fixora.dto.response.OfficerDashboardResponse;
import com.fixora.fixora.dto.response.PagedResponse;
import com.fixora.fixora.dto.response.UserResponse;
import com.fixora.fixora.entity.Complaint;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.AttachmentType;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.enums.UserRole;
import com.fixora.fixora.exception.BadRequestException;
import com.fixora.fixora.exception.ForbiddenOperationException;
import com.fixora.fixora.exception.InvalidStatusTransitionException;
import com.fixora.fixora.exception.ResourceNotFoundException;
import com.fixora.fixora.repository.ComplaintRepository;
import com.fixora.fixora.repository.NotificationRepository;
import com.fixora.fixora.repository.UserRepository;
import com.fixora.fixora.service.FileStorageService;
import com.fixora.fixora.service.NotificationService;
import com.fixora.fixora.service.OfficerService;
import com.fixora.fixora.util.ComplaintSpecifications;
import com.fixora.fixora.util.DtoMapper;
import com.fixora.fixora.validation.ComplaintTransitionValidator;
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
public class OfficerServiceImpl implements OfficerService {

    private final ComplaintRepository complaintRepository;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final ComplaintTransitionValidator transitionValidator;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;
    private final ComplaintSupport complaintSupport;

    public OfficerServiceImpl(
            ComplaintRepository complaintRepository,
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            ComplaintTransitionValidator transitionValidator,
            FileStorageService fileStorageService,
            NotificationService notificationService,
            ComplaintSupport complaintSupport
    ) {
        this.complaintRepository = complaintRepository;
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.transitionValidator = transitionValidator;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
        this.complaintSupport = complaintSupport;
    }

    @Override
    @Transactional(readOnly = true)
    public OfficerDashboardResponse getDashboard(Long officerId) {
        long totalAssigned = complaintRepository.countByAssignedOfficerId(officerId);
        long pendingAcceptance = complaintRepository.countByAssignedOfficerIdAndStatus(officerId, ComplaintStatus.ASSIGNED);
        long inProgress = complaintRepository.countByAssignedOfficerIdAndStatus(officerId, ComplaintStatus.IN_PROGRESS);
        long resolved = complaintRepository.countByAssignedOfficerIdAndStatusIn(
                officerId, List.of(ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED));
        long unreadNotifications = notificationRepository.countByUserIdAndReadFalse(officerId);

        Page<Complaint> recent = complaintRepository.findAll(
                ComplaintSpecifications.filter(null, null, null, null, officerId, null, null, null),
                PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "updatedAt"))
        );

        return new OfficerDashboardResponse(
                totalAssigned,
                pendingAcceptance,
                inProgress,
                resolved,
                unreadNotifications,
                recent.getContent().stream().map(DtoMapper::toComplaintSummaryResponse).toList()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ComplaintSummaryResponse> getAssignedComplaints(
            Long officerId,
            String search,
            ComplaintPriority priority,
            ComplaintStatus status,
            int page,
            int size,
            String sort
    ) {
        Pageable pageable = complaintSupport.buildComplaintPageable(page, size, sort);
        Page<Complaint> result = complaintRepository.findAll(
                ComplaintSpecifications.filter(search, null, null, null, officerId, priority, status, null),
                pageable
        );
        return DtoMapper.toPagedResponse(result.map(DtoMapper::toComplaintSummaryResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public ComplaintDetailResponse getAssignedComplaintById(Long officerId, Long complaintId) {
        Complaint complaint = getAssignedComplaintOrThrow(officerId, complaintId);
        return complaintSupport.toDetailResponse(complaint);
    }

    @Override
    @Transactional
    public ComplaintDetailResponse updateComplaintStatus(
            Long officerId,
            Long complaintId,
            OfficerStatusUpdateRequest request
    ) {
        Complaint complaint = getAssignedComplaintOrThrow(officerId, complaintId);
        User officer = complaintSupport.getUserOrThrow(officerId);

        ComplaintStatus previousStatus = complaint.getStatus();
        ComplaintStatus targetStatus = request.status();

        transitionValidator.validateTransition(previousStatus, targetStatus, UserRole.OFFICER, request.remarks());
        if (request.remarks() == null || request.remarks().trim().length() < 5) {
            throw new BadRequestException("Progress or resolution remarks (at least 5 characters) are required.");
        }

        complaint.setStatus(targetStatus);
        if (targetStatus == ComplaintStatus.RESOLVED) {
            complaint.setResolvedAt(LocalDateTime.now(ZoneOffset.UTC));
        }

        Complaint saved = complaintRepository.save(complaint);
        String remarks = request.remarks().trim();
        complaintSupport.recordStatusHistory(saved, previousStatus, targetStatus, officer, remarks);

        if (targetStatus == ComplaintStatus.RESOLVED) {
            notificationService.notifyUser(
                    saved.getCitizen(),
                    "Complaint Resolved: " + saved.getComplaintNumber(),
                    "Your complaint '" + saved.getTitle() + "' has been marked resolved. Please review and confirm or reopen within 7 days if needed."
            );
            notificationService.notifyAdmins(
                    "Complaint Resolved: " + saved.getComplaintNumber(),
                    "Officer " + officer.getFullName() + " resolved complaint '" + saved.getTitle() + "'."
            );
        } else {
            notificationService.notifyUser(
                    saved.getCitizen(),
                    "Work In Progress: " + saved.getComplaintNumber(),
                    "Department officer " + officer.getFullName() + " updated status to IN_PROGRESS."
            );
        }

        return complaintSupport.toDetailResponse(saved);
    }

    @Override
    @Transactional
    public ComplaintDetailResponse addProgressUpdate(
            Long officerId,
            Long complaintId,
            OfficerProgressUpdateRequest request,
            List<MultipartFile> images
    ) {
        Complaint complaint = getAssignedComplaintOrThrow(officerId, complaintId);
        User officer = complaintSupport.getUserOrThrow(officerId);

        if (complaint.getStatus() != ComplaintStatus.ASSIGNED && complaint.getStatus() != ComplaintStatus.IN_PROGRESS) {
            throw new InvalidStatusTransitionException(
                    "Progress updates can only be added to ASSIGNED or IN_PROGRESS complaints.");
        }

        AttachmentType attachmentType = request.getAttachmentType() == AttachmentType.RESOLUTION_PROOF
                ? AttachmentType.RESOLUTION_PROOF
                : AttachmentType.OFFICER_UPDATE;

        fileStorageService.storeAttachments(complaint, officer, images, attachmentType);

        complaintSupport.recordStatusHistory(
                complaint,
                complaint.getStatus(),
                complaint.getStatus(),
                officer,
                request.getRemarks().trim()
        );

        notificationService.notifyUser(
                complaint.getCitizen(),
                "Field Update: " + complaint.getComplaintNumber(),
                "Officer " + officer.getFullName() + " posted a progress update on your complaint."
        );

        return complaintSupport.toDetailResponse(complaint);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getProfile(Long officerId) {
        return DtoMapper.toUserResponse(complaintSupport.getUserOrThrow(officerId));
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Long officerId, UpdateProfileRequest request) {
        User officer = complaintSupport.getUserOrThrow(officerId);
        officer.setFullName(request.fullName().trim());
        officer.setPhone(request.phone() != null && !request.phone().isBlank() ? request.phone().trim() : null);
        return DtoMapper.toUserResponse(userRepository.save(officer));
    }

    private Complaint getAssignedComplaintOrThrow(Long officerId, Long complaintId) {
        Complaint complaint = complaintRepository.findDetailedById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found with id: " + complaintId));
        if (complaint.getAssignedOfficer() == null || !complaint.getAssignedOfficer().getId().equals(officerId)) {
            throw new ForbiddenOperationException("You do not have access to complaints not assigned to you.");
        }
        return complaint;
    }
}
