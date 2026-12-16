package com.fixora.fixora.service;

import com.fixora.fixora.dto.request.CreateCategoryRequest;
import com.fixora.fixora.dto.request.CreateDepartmentRequest;
import com.fixora.fixora.dto.request.CreateOfficerRequest;
import com.fixora.fixora.dto.request.UpdateOfficerRequest;
import com.fixora.fixora.dto.response.AdminAnalyticsResponse;
import com.fixora.fixora.dto.response.CategoryResponse;
import com.fixora.fixora.dto.response.DepartmentResponse;
import com.fixora.fixora.dto.response.PublicIssueDetailResponse;
import com.fixora.fixora.dto.response.PublicStatsResponse;
import com.fixora.fixora.dto.response.UserResponse;
import com.fixora.fixora.entity.Complaint;
import com.fixora.fixora.entity.ComplaintStatusHistory;
import com.fixora.fixora.entity.Department;
import com.fixora.fixora.entity.IssueCategory;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.enums.UserRole;
import com.fixora.fixora.exception.ConflictException;
import com.fixora.fixora.exception.ResourceNotFoundException;
import com.fixora.fixora.repository.ComplaintAssignmentRepository;
import com.fixora.fixora.repository.ComplaintAttachmentRepository;
import com.fixora.fixora.repository.ComplaintRepository;
import com.fixora.fixora.repository.ComplaintStatusHistoryRepository;
import com.fixora.fixora.repository.DepartmentRepository;
import com.fixora.fixora.repository.FeedbackRepository;
import com.fixora.fixora.repository.IssueCategoryRepository;
import com.fixora.fixora.repository.UserRepository;
import com.fixora.fixora.service.impl.AdminServiceImpl;
import com.fixora.fixora.service.impl.ComplaintSupport;
import com.fixora.fixora.service.impl.PublicServiceImpl;
import com.fixora.fixora.validation.ComplaintTransitionValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublicAndAdminCrudServiceTest {

    @Mock private ComplaintRepository complaintRepository;
    @Mock private ComplaintAssignmentRepository assignmentRepository;
    @Mock private ComplaintAttachmentRepository attachmentRepository;
    @Mock private ComplaintStatusHistoryRepository statusHistoryRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private IssueCategoryRepository categoryRepository;
    @Mock private UserRepository userRepository;
    @Mock private FeedbackRepository feedbackRepository;
    @Mock private NotificationService notificationService;

    private PublicServiceImpl publicService;
    private AdminServiceImpl adminService;

    private Department roadsDept;

    @BeforeEach
    void setUp() {
        ComplaintSupport support = new ComplaintSupport(
                complaintRepository, attachmentRepository, assignmentRepository,
                statusHistoryRepository, feedbackRepository, userRepository,
                new ComplaintTransitionValidator());

        publicService = new PublicServiceImpl(
                complaintRepository, categoryRepository, departmentRepository,
                feedbackRepository, attachmentRepository, statusHistoryRepository, support);

        adminService = new AdminServiceImpl(
                complaintRepository, assignmentRepository, departmentRepository,
                categoryRepository, userRepository, feedbackRepository,
                new BCryptPasswordEncoder(), new ComplaintTransitionValidator(),
                notificationService, support);

        roadsDept = new Department();
        roadsDept.setId(1L);
        roadsDept.setDepartmentName("Public Works & Roads");
        roadsDept.setActive(true);
    }

    @Test
    void publicServiceHidesPrivateComplaintsAndMasksCitizenIdentity() {
        User citizen = new User();
        citizen.setId(50L);
        citizen.setFullName("Private Citizen Name");
        citizen.setEmail("secret@example.com");
        citizen.setRole(UserRole.CITIZEN);

        IssueCategory cat = new IssueCategory();
        cat.setId(1L);
        cat.setCategoryName("Road Damage");
        cat.setDefaultDepartment(roadsDept);

        Complaint privateComplaint = new Complaint();
        privateComplaint.setId(10L);
        privateComplaint.setPublic(false);
        when(complaintRepository.findDetailedById(10L)).thenReturn(Optional.of(privateComplaint));
        assertThrows(ResourceNotFoundException.class, () -> publicService.getPublicIssueById(10L));

        Complaint publicComplaint = new Complaint();
        publicComplaint.setId(11L);
        publicComplaint.setComplaintNumber("FX-2026-000011");
        publicComplaint.setTitle("Broken curb on Main Street");
        publicComplaint.setDescription("Curbstone collapsed near bus stop.");
        publicComplaint.setCategory(cat);
        publicComplaint.setCitizen(citizen);
        publicComplaint.setPriority(ComplaintPriority.MEDIUM);
        publicComplaint.setStatus(ComplaintStatus.SUBMITTED);
        publicComplaint.setLocationAddress("10 Main Street");
        publicComplaint.setArea("Ward 2");
        publicComplaint.setPublic(true);

        ComplaintStatusHistory history = new ComplaintStatusHistory();
        history.setId(1L);
        history.setComplaint(publicComplaint);
        history.setNewStatus(ComplaintStatus.SUBMITTED);
        history.setChangedBy(citizen);
        history.setRemarks("Submitted");

        when(complaintRepository.findDetailedById(11L)).thenReturn(Optional.of(publicComplaint));
        when(attachmentRepository.findByComplaintIdOrderByCreatedAtAsc(11L)).thenReturn(List.of());
        when(statusHistoryRepository.findByComplaintIdOrderByCreatedAtAsc(11L)).thenReturn(List.of(history));

        PublicIssueDetailResponse detail = publicService.getPublicIssueById(11L);
        assertEquals("Citizen Reporter", detail.statusHistory().get(0).changedByName());
    }

    @Test
    void publicStatsComputedFromRepositories() {
        when(complaintRepository.countByIsPublicTrue()).thenReturn(12L);
        when(complaintRepository.countByIsPublicTrueAndStatusIn(any())).thenReturn(7L, 5L);
        when(departmentRepository.countByActiveTrue()).thenReturn(5L);
        when(categoryRepository.findByActiveTrueOrderByCategoryNameAsc()).thenReturn(List.of(new IssueCategory()));
        when(feedbackRepository.findAverageRating()).thenReturn(4.3333);

        PublicStatsResponse stats = publicService.getStats();
        assertEquals(12L, stats.totalPublicIssues());
        assertEquals(5L, stats.activeDepartments());
        assertEquals(4.33, stats.averageFeedbackRating());
    }

    @Test
    void adminManagesOfficersDepartmentsCategoriesAndAnalytics() {
        when(userRepository.existsByEmailIgnoreCase("officer1@fixora.example")).thenReturn(false);
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(roadsDept));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(300L);
            return u;
        });

        UserResponse officer = adminService.createOfficer(new CreateOfficerRequest(
                "Meera Krishnan", "officer1@fixora.example", "9876543210", "TempPass123!", 1L, true));
        assertEquals(UserRole.OFFICER, officer.role());
        assertTrue(officer.mustChangePassword());
        assertEquals("Public Works & Roads", officer.departmentName());

        // Deactivate officer
        User storedOfficer = new User();
        storedOfficer.setId(300L);
        storedOfficer.setFullName("Meera Krishnan");
        storedOfficer.setEmail("officer1@fixora.example");
        storedOfficer.setRole(UserRole.OFFICER);
        storedOfficer.setDepartment(roadsDept);
        storedOfficer.setActive(true);
        when(userRepository.findByIdWithDepartment(300L)).thenReturn(Optional.of(storedOfficer));

        UserResponse deactivated = adminService.updateOfficer(300L, new UpdateOfficerRequest(null, null, null, false));
        assertFalse(deactivated.active());

        // Department duplicate prevention & creation
        when(departmentRepository.existsByDepartmentNameIgnoreCase("Parks & Trees")).thenReturn(false, true);
        when(departmentRepository.save(any(Department.class))).thenAnswer(inv -> {
            Department d = inv.getArgument(0);
            d.setId(6L);
            return d;
        });
        DepartmentResponse deptRes = adminService.createDepartment(new CreateDepartmentRequest("Parks & Trees", "Urban greenery"));
        assertEquals("Parks & Trees", deptRes.departmentName());
        assertThrows(ConflictException.class,
                () -> adminService.createDepartment(new CreateDepartmentRequest("Parks & Trees", "Dup")));

        // Category creation
        when(categoryRepository.existsByCategoryNameIgnoreCase("Fallen Trees")).thenReturn(false);
        when(categoryRepository.save(any(IssueCategory.class))).thenAnswer(inv -> {
            IssueCategory c = inv.getArgument(0);
            c.setId(7L);
            return c;
        });
        CategoryResponse catRes = adminService.createCategory(new CreateCategoryRequest("Fallen Trees", "Tree hazards", 1L));
        assertEquals("Fallen Trees", catRes.categoryName());

        // Analytics
        when(complaintRepository.count()).thenReturn(10L);
        when(complaintRepository.countByStatus(ComplaintStatus.RESOLVED)).thenReturn(4L);
        when(complaintRepository.countByStatus(ComplaintStatus.CLOSED)).thenReturn(2L);
        when(feedbackRepository.findAverageRating()).thenReturn(4.5);
        when(complaintRepository.countGroupedByStatus()).thenReturn(List.<Object[]>of(new Object[]{ComplaintStatus.RESOLVED, 4L}));
        when(complaintRepository.countGroupedByPriority()).thenReturn(List.<Object[]>of(new Object[]{ComplaintPriority.HIGH, 3L}));
        when(complaintRepository.countGroupedByCategory()).thenReturn(List.<Object[]>of(new Object[]{"Road Damage", 5L}));
        when(complaintRepository.countGroupedByDepartment()).thenReturn(List.<Object[]>of(new Object[]{"Public Works & Roads", 5L}));

        AdminAnalyticsResponse analytics = adminService.getAnalytics();
        assertEquals(60.0, analytics.resolutionRatePercent());
        assertEquals(4L, analytics.statusDistribution().get("RESOLVED"));
        assertEquals(3L, analytics.priorityDistribution().get("HIGH"));
    }
}
