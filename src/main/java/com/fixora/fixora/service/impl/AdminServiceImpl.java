package com.fixora.fixora.service.impl;

import com.fixora.fixora.dto.request.AdminComplaintStatusUpdateRequest;
import com.fixora.fixora.dto.request.AssignComplaintRequest;
import com.fixora.fixora.dto.request.CreateCategoryRequest;
import com.fixora.fixora.dto.request.CreateDepartmentRequest;
import com.fixora.fixora.dto.request.CreateOfficerRequest;
import com.fixora.fixora.dto.request.UpdateCategoryRequest;
import com.fixora.fixora.dto.request.UpdateDepartmentRequest;
import com.fixora.fixora.dto.request.UpdateOfficerRequest;
import com.fixora.fixora.dto.response.AdminAnalyticsResponse;
import com.fixora.fixora.dto.response.AdminDashboardResponse;
import com.fixora.fixora.dto.response.CategoryResponse;
import com.fixora.fixora.dto.response.ComplaintDetailResponse;
import com.fixora.fixora.dto.response.ComplaintSummaryResponse;
import com.fixora.fixora.dto.response.DepartmentResponse;
import com.fixora.fixora.dto.response.PagedResponse;
import com.fixora.fixora.dto.response.UserResponse;
import com.fixora.fixora.entity.Complaint;
import com.fixora.fixora.entity.ComplaintAssignment;
import com.fixora.fixora.entity.Department;
import com.fixora.fixora.entity.IssueCategory;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.enums.UserRole;
import com.fixora.fixora.exception.BadRequestException;
import com.fixora.fixora.exception.ConflictException;
import com.fixora.fixora.exception.InvalidStatusTransitionException;
import com.fixora.fixora.exception.ResourceNotFoundException;
import com.fixora.fixora.repository.ComplaintAssignmentRepository;
import com.fixora.fixora.repository.ComplaintRepository;
import com.fixora.fixora.repository.DepartmentRepository;
import com.fixora.fixora.repository.FeedbackRepository;
import com.fixora.fixora.repository.IssueCategoryRepository;
import com.fixora.fixora.repository.UserRepository;
import com.fixora.fixora.service.AdminService;
import com.fixora.fixora.service.NotificationService;
import com.fixora.fixora.util.ComplaintSpecifications;
import com.fixora.fixora.util.DtoMapper;
import com.fixora.fixora.validation.ComplaintTransitionValidator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AdminServiceImpl implements AdminService {

    private final ComplaintRepository complaintRepository;
    private final ComplaintAssignmentRepository assignmentRepository;
    private final DepartmentRepository departmentRepository;
    private final IssueCategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final FeedbackRepository feedbackRepository;
    private final PasswordEncoder passwordEncoder;
    private final ComplaintTransitionValidator transitionValidator;
    private final NotificationService notificationService;
    private final ComplaintSupport complaintSupport;

    public AdminServiceImpl(
            ComplaintRepository complaintRepository,
            ComplaintAssignmentRepository assignmentRepository,
            DepartmentRepository departmentRepository,
            IssueCategoryRepository categoryRepository,
            UserRepository userRepository,
            FeedbackRepository feedbackRepository,
            PasswordEncoder passwordEncoder,
            ComplaintTransitionValidator transitionValidator,
            NotificationService notificationService,
            ComplaintSupport complaintSupport
    ) {
        this.complaintRepository = complaintRepository;
        this.assignmentRepository = assignmentRepository;
        this.departmentRepository = departmentRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.feedbackRepository = feedbackRepository;
        this.passwordEncoder = passwordEncoder;
        this.transitionValidator = transitionValidator;
        this.notificationService = notificationService;
        this.complaintSupport = complaintSupport;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {
        long total = complaintRepository.count();
        long pendingReview = complaintRepository.countByStatus(ComplaintStatus.SUBMITTED)
                + complaintRepository.countByStatus(ComplaintStatus.UNDER_REVIEW);
        long assigned = complaintRepository.countByStatus(ComplaintStatus.ASSIGNED);
        long inProgress = complaintRepository.countByStatus(ComplaintStatus.IN_PROGRESS);
        long resolved = complaintRepository.countByStatus(ComplaintStatus.RESOLVED);
        long closed = complaintRepository.countByStatus(ComplaintStatus.CLOSED);
        long reopened = complaintRepository.countByStatus(ComplaintStatus.REOPENED);
        long rejected = complaintRepository.countByStatus(ComplaintStatus.REJECTED);
        long activeOfficers = userRepository.countByRoleAndActiveTrue(UserRole.OFFICER);
        long activeDepts = departmentRepository.countByActiveTrue();

        Map<String, Long> priorityBreakdown = buildPriorityBreakdown();

        Page<Complaint> recent = complaintRepository.findAll(
                ComplaintSpecifications.filter(null, null, null, null, null, null, null, null),
                PageRequest.of(0, 6, Sort.by(Sort.Direction.DESC, "submittedAt"))
        );

        return new AdminDashboardResponse(
                total,
                pendingReview,
                assigned,
                inProgress,
                resolved,
                closed,
                reopened,
                rejected,
                activeOfficers,
                activeDepts,
                priorityBreakdown,
                recent.getContent().stream().map(DtoMapper::toComplaintSummaryResponse).toList()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ComplaintSummaryResponse> getComplaints(
            String search,
            Long categoryId,
            Long departmentId,
            Long officerId,
            ComplaintPriority priority,
            ComplaintStatus status,
            int page,
            int size,
            String sort
    ) {
        Pageable pageable = complaintSupport.buildComplaintPageable(page, size, sort);
        Page<Complaint> result = complaintRepository.findAll(
                ComplaintSpecifications.filter(search, categoryId, departmentId, null, officerId, priority, status, null),
                pageable
        );
        return DtoMapper.toPagedResponse(result.map(DtoMapper::toComplaintSummaryResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public ComplaintDetailResponse getComplaintById(Long complaintId) {
        Complaint complaint = complaintSupport.getComplaintOrThrow(complaintId);
        return complaintSupport.toDetailResponse(complaint);
    }

    @Override
    @Transactional
    public ComplaintDetailResponse updateComplaintStatus(
            Long adminId,
            Long complaintId,
            AdminComplaintStatusUpdateRequest request
    ) {
        Complaint complaint = complaintSupport.getComplaintOrThrow(complaintId);
        User admin = complaintSupport.getUserOrThrow(adminId);
        ComplaintStatus previousStatus = complaint.getStatus();
        ComplaintStatus targetStatus = request.status();

        transitionValidator.validateTransition(previousStatus, targetStatus, UserRole.ADMIN, request.remarks());

        if (request.categoryId() != null) {
            IssueCategory category = categoryRepository.findById(request.categoryId())
                    .filter(categoryToCheck -> categoryToCheck.isActive())
                    .orElseThrow(() -> new BadRequestException("Category not found or inactive."));
            complaint.setCategory(category);
        }
        if (request.priority() != null) {
            complaint.setPriority(request.priority());
        }

        complaint.setStatus(targetStatus);
        if (targetStatus == ComplaintStatus.CLOSED) {
            complaint.setClosedAt(LocalDateTime.now(ZoneOffset.UTC));
        }

        Complaint saved = complaintRepository.save(complaint);
        String remarks = request.remarks() != null && !request.remarks().isBlank()
                ? request.remarks().trim()
                : "Status updated to " + targetStatus + " by administrator.";

        complaintSupport.recordStatusHistory(saved, previousStatus, targetStatus, admin, remarks);

        if (targetStatus == ComplaintStatus.REJECTED) {
            notificationService.notifyUser(
                    saved.getCitizen(),
                    "Complaint Rejected: " + saved.getComplaintNumber(),
                    "Your complaint '" + saved.getTitle() + "' was rejected. Reason: " + remarks
            );
        } else {
            notificationService.notifyUser(
                    saved.getCitizen(),
                    "Complaint Status Updated: " + saved.getComplaintNumber(),
                    "Your complaint status changed from " + previousStatus + " to " + targetStatus + "."
            );
        }

        if (saved.getAssignedOfficer() != null && targetStatus == ComplaintStatus.REJECTED) {
            notificationService.notifyUser(
                    saved.getAssignedOfficer(),
                    "Assigned Complaint Rejected: " + saved.getComplaintNumber(),
                    "Complaint '" + saved.getTitle() + "' was rejected by administrator."
            );
        }

        return complaintSupport.toDetailResponse(saved);
    }

    @Override
    @Transactional
    public ComplaintDetailResponse assignComplaint(
            Long adminId,
            Long complaintId,
            AssignComplaintRequest request
    ) {
        Complaint complaint = complaintSupport.getComplaintOrThrow(complaintId);
        User admin = complaintSupport.getUserOrThrow(adminId);

        ComplaintStatus currentStatus = complaint.getStatus();
        boolean isReassignment = currentStatus == ComplaintStatus.ASSIGNED || currentStatus == ComplaintStatus.IN_PROGRESS;
        if (currentStatus != ComplaintStatus.UNDER_REVIEW && !isReassignment) {
            throw new InvalidStatusTransitionException(
                    "Complaint must be in UNDER_REVIEW status before assignment (or ASSIGNED/IN_PROGRESS for reassignment). Current status: " + currentStatus);
        }

        Department department = departmentRepository.findById(request.departmentId())
                .filter(departmentToCheck -> departmentToCheck.isActive())
                .orElseThrow(() -> new BadRequestException("Department not found or inactive."));

        User officer = userRepository.findByIdWithDepartment(request.officerId())
                .orElseThrow(() -> new ResourceNotFoundException("Officer not found with id: " + request.officerId()));

        if (officer.getRole() != UserRole.OFFICER || !officer.isActive()) {
            throw new BadRequestException("Selected user is not an active department officer.");
        }
        if (officer.getDepartment() == null || !officer.getDepartment().getId().equals(department.getId())) {
            throw new BadRequestException("Selected officer does not belong to the assigned department.");
        }

        if (request.categoryId() != null) {
            IssueCategory category = categoryRepository.findById(request.categoryId())
                    .filter(categoryToCheck -> categoryToCheck.isActive())
                    .orElseThrow(() -> new BadRequestException("Category not found or inactive."));
            complaint.setCategory(category);
        }
        if (request.priority() != null) {
            complaint.setPriority(request.priority());
        }

        User previousOfficer = complaint.getAssignedOfficer();

        assignmentRepository.findByComplaintIdAndCurrentTrue(complaintId).ifPresent(existing -> {
            existing.setCurrent(false);
            assignmentRepository.save(existing);
        });

        ComplaintAssignment assignment = new ComplaintAssignment();
        assignment.setComplaint(complaint);
        assignment.setDepartment(department);
        assignment.setOfficer(officer);
        assignment.setAssignedBy(admin);
        assignment.setAssignmentRemarks(request.assignmentRemarks() != null ? request.assignmentRemarks().trim() : null);
        assignment.setCurrent(true);
        assignmentRepository.save(assignment);

        complaint.setDepartment(department);
        complaint.setAssignedOfficer(officer);
        complaint.setStatus(ComplaintStatus.ASSIGNED);
        Complaint saved = complaintRepository.save(complaint);

        String remarks = request.assignmentRemarks() != null && !request.assignmentRemarks().isBlank()
                ? request.assignmentRemarks().trim()
                : (isReassignment ? "Reassigned to " : "Assigned to ") + department.getDepartmentName() + " (" + officer.getFullName() + ").";

        complaintSupport.recordStatusHistory(saved, currentStatus, ComplaintStatus.ASSIGNED, admin, remarks);

        notificationService.notifyUser(
                officer,
                (isReassignment ? "Complaint Reassigned: " : "New Complaint Assigned: ") + saved.getComplaintNumber(),
                "Complaint '" + saved.getTitle() + "' (" + saved.getPriority() + " priority) has been assigned to you."
        );

        if (isReassignment && previousOfficer != null && !previousOfficer.getId().equals(officer.getId())) {
            notificationService.notifyUser(
                    previousOfficer,
                    "Complaint Reassigned: " + saved.getComplaintNumber(),
                    "Complaint '" + saved.getTitle() + "' has been reassigned to another officer."
            );
        }

        notificationService.notifyUser(
                saved.getCitizen(),
                (isReassignment ? "Complaint Reassigned: " : "Complaint Assigned: ") + saved.getComplaintNumber(),
                "Your complaint has been assigned to " + department.getDepartmentName() + "."
        );

        return complaintSupport.toDetailResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getOfficers() {
        return userRepository.findByRoleOrderByFullNameAsc(UserRole.OFFICER).stream()
                .map(DtoMapper::toUserResponse)
                .toList();
    }

    @Override
    @Transactional
    public UserResponse createOfficer(CreateOfficerRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email address already exists.");
        }
        Department department = departmentRepository.findById(request.departmentId())
                .filter(departmentToCheck -> departmentToCheck.isActive())
                .orElseThrow(() -> new BadRequestException("Department not found or inactive."));

        User officer = new User();
        officer.setFullName(request.fullName().trim());
        officer.setEmail(normalizedEmail);
        officer.setPhone(request.phone() != null && !request.phone().isBlank() ? request.phone().trim() : null);
        officer.setPasswordHash(passwordEncoder.encode(request.password()));
        officer.setRole(UserRole.OFFICER);
        officer.setDepartment(department);
        officer.setActive(true);
        officer.setMustChangePassword(request.mustChangePassword() == null || request.mustChangePassword());

        return DtoMapper.toUserResponse(userRepository.save(officer));
    }

    @Override
    @Transactional
    public UserResponse updateOfficer(Long officerId, UpdateOfficerRequest request) {
        User officer = userRepository.findByIdWithDepartment(officerId)
                .orElseThrow(() -> new ResourceNotFoundException("Officer not found with id: " + officerId));
        if (officer.getRole() != UserRole.OFFICER) {
            throw new BadRequestException("Target user is not a department officer.");
        }

        if (request.fullName() != null && !request.fullName().isBlank()) {
            officer.setFullName(request.fullName().trim());
        }
        if (request.phone() != null) {
            officer.setPhone(request.phone().isBlank() ? null : request.phone().trim());
        }
        if (request.departmentId() != null) {
            Department department = departmentRepository.findById(request.departmentId())
                    .filter(departmentToCheck -> departmentToCheck.isActive())
                    .orElseThrow(() -> new BadRequestException("Department not found or inactive."));
            officer.setDepartment(department);
        }
        if (request.active() != null) {
            officer.setActive(request.active());
        }

        return DtoMapper.toUserResponse(userRepository.save(officer));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentResponse> getDepartments() {
        return departmentRepository.findAllByOrderByDepartmentNameAsc().stream()
                .map(DtoMapper::toDepartmentResponse)
                .toList();
    }

    @Override
    @Transactional
    public DepartmentResponse createDepartment(CreateDepartmentRequest request) {
        String name = request.departmentName().trim();
        if (departmentRepository.existsByDepartmentNameIgnoreCase(name)) {
            throw new ConflictException("Department with name '" + name + "' already exists.");
        }
        Department dept = new Department();
        dept.setDepartmentName(name);
        dept.setDescription(request.description() != null ? request.description().trim() : null);
        dept.setActive(true);
        return DtoMapper.toDepartmentResponse(departmentRepository.save(dept));
    }

    @Override
    @Transactional
    public DepartmentResponse updateDepartment(Long departmentId, UpdateDepartmentRequest request) {
        Department dept = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + departmentId));
        if (request.departmentName() != null && !request.departmentName().isBlank()) {
            String newName = request.departmentName().trim();
            departmentRepository.findByDepartmentNameIgnoreCase(newName)
                    .filter(existing -> !existing.getId().equals(departmentId))
                    .ifPresent(existing -> {
                        throw new ConflictException("Department with name '" + newName + "' already exists.");
                    });
            dept.setDepartmentName(newName);
        }
        if (request.description() != null) {
            dept.setDescription(request.description().isBlank() ? null : request.description().trim());
        }
        if (request.active() != null) {
            dept.setActive(request.active());
        }
        return DtoMapper.toDepartmentResponse(departmentRepository.save(dept));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategories() {
        return categoryRepository.findAllByOrderByCategoryNameAsc().stream()
                .map(DtoMapper::toCategoryResponse)
                .toList();
    }

    @Override
    @Transactional
    public CategoryResponse createCategory(CreateCategoryRequest request) {
        String name = request.categoryName().trim();
        if (categoryRepository.existsByCategoryNameIgnoreCase(name)) {
            throw new ConflictException("Category with name '" + name + "' already exists.");
        }
        Department dept = departmentRepository.findById(request.defaultDepartmentId())
                .filter(departmentToCheck -> departmentToCheck.isActive())
                .orElseThrow(() -> new BadRequestException("Default department not found or inactive."));

        IssueCategory category = new IssueCategory();
        category.setCategoryName(name);
        category.setDescription(request.description() != null ? request.description().trim() : null);
        category.setDefaultDepartment(dept);
        category.setActive(true);
        return DtoMapper.toCategoryResponse(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(Long categoryId, UpdateCategoryRequest request) {
        IssueCategory category = categoryRepository.findWithDepartmentById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));
        if (request.categoryName() != null && !request.categoryName().isBlank()) {
            String newName = request.categoryName().trim();
            categoryRepository.findByCategoryNameIgnoreCase(newName)
                    .filter(existing -> !existing.getId().equals(categoryId))
                    .ifPresent(existing -> {
                        throw new ConflictException("Category with name '" + newName + "' already exists.");
                    });
            category.setCategoryName(newName);
        }
        if (request.description() != null) {
            category.setDescription(request.description().isBlank() ? null : request.description().trim());
        }
        if (request.defaultDepartmentId() != null) {
            Department dept = departmentRepository.findById(request.defaultDepartmentId())
                    .filter(departmentToCheck -> departmentToCheck.isActive())
                    .orElseThrow(() -> new BadRequestException("Default department not found or inactive."));
            category.setDefaultDepartment(dept);
        }
        if (request.active() != null) {
            category.setActive(request.active());
        }
        return DtoMapper.toCategoryResponse(categoryRepository.save(category));
    }

    @Override
    @Transactional(readOnly = true)
    public AdminAnalyticsResponse getAnalytics() {
        long total = complaintRepository.count();
        long resolvedOrClosed = complaintRepository.countByStatus(ComplaintStatus.RESOLVED)
                + complaintRepository.countByStatus(ComplaintStatus.CLOSED);
        double resolutionRate = total > 0 ? Math.round(((resolvedOrClosed * 100.0) / total) * 100.0) / 100.0 : 0.0;
        Double avgRating = feedbackRepository.findAverageRating();
        Double roundedRating = avgRating != null ? Math.round(avgRating * 100.0) / 100.0 : null;

        Map<String, Long> statusDist = new LinkedHashMap<>();
        for (ComplaintStatus s : ComplaintStatus.values()) {
            statusDist.put(s.name(), 0L);
        }
        for (Object[] row : complaintRepository.countGroupedByStatus()) {
            statusDist.put(((ComplaintStatus) row[0]).name(), (Long) row[1]);
        }

        Map<String, Long> priorityDist = buildPriorityBreakdown();

        Map<String, Long> categoryDist = new LinkedHashMap<>();
        for (Object[] row : complaintRepository.countGroupedByCategory()) {
            categoryDist.put((String) row[0], (Long) row[1]);
        }

        Map<String, Long> departmentDist = new LinkedHashMap<>();
        for (Object[] row : complaintRepository.countGroupedByDepartment()) {
            departmentDist.put((String) row[0], (Long) row[1]);
        }

        return new AdminAnalyticsResponse(
                total,
                resolvedOrClosed,
                resolutionRate,
                roundedRating,
                statusDist,
                priorityDist,
                categoryDist,
                departmentDist
        );
    }

    private Map<String, Long> buildPriorityBreakdown() {
        Map<String, Long> map = new LinkedHashMap<>();
        for (ComplaintPriority p : ComplaintPriority.values()) {
            map.put(p.name(), 0L);
        }
        for (Object[] row : complaintRepository.countGroupedByPriority()) {
            map.put(((ComplaintPriority) row[0]).name(), (Long) row[1]);
        }
        return map;
    }
}
