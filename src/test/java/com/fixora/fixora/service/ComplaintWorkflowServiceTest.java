package com.fixora.fixora.service;

import com.fixora.fixora.config.AppProperties;
import com.fixora.fixora.dto.request.AdminComplaintStatusUpdateRequest;
import com.fixora.fixora.dto.request.AssignComplaintRequest;
import com.fixora.fixora.dto.request.CreateComplaintRequest;
import com.fixora.fixora.dto.request.OfficerStatusUpdateRequest;
import com.fixora.fixora.dto.request.ReopenComplaintRequest;
import com.fixora.fixora.dto.response.AiAnalysisResponse;
import com.fixora.fixora.dto.response.ComplaintDetailResponse;
import com.fixora.fixora.entity.Complaint;
import com.fixora.fixora.entity.ComplaintAssignment;
import com.fixora.fixora.entity.Department;
import com.fixora.fixora.entity.IssueCategory;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.AiAnalysisSource;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.enums.UserRole;
import com.fixora.fixora.exception.BadRequestException;
import com.fixora.fixora.exception.ForbiddenOperationException;
import com.fixora.fixora.repository.ComplaintAssignmentRepository;
import com.fixora.fixora.repository.ComplaintAttachmentRepository;
import com.fixora.fixora.repository.ComplaintRepository;
import com.fixora.fixora.repository.ComplaintStatusHistoryRepository;
import com.fixora.fixora.repository.DepartmentRepository;
import com.fixora.fixora.repository.FeedbackRepository;
import com.fixora.fixora.repository.IssueCategoryRepository;
import com.fixora.fixora.repository.NotificationRepository;
import com.fixora.fixora.repository.UserRepository;
import com.fixora.fixora.service.impl.AdminServiceImpl;
import com.fixora.fixora.service.impl.CitizenServiceImpl;
import com.fixora.fixora.service.impl.ComplaintSupport;
import com.fixora.fixora.service.impl.OfficerServiceImpl;
import com.fixora.fixora.util.ComplaintNumberGenerator;
import com.fixora.fixora.validation.ComplaintTransitionValidator;
import com.fixora.fixora.validation.FileUploadValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComplaintWorkflowServiceTest {

    @Mock private ComplaintRepository complaintRepository;
    @Mock private IssueCategoryRepository categoryRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private ComplaintAssignmentRepository assignmentRepository;
    @Mock private ComplaintAttachmentRepository attachmentRepository;
    @Mock private ComplaintStatusHistoryRepository statusHistoryRepository;
    @Mock private FeedbackRepository feedbackRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private UserRepository userRepository;
    @Mock private AiCategorizationService aiService;
    @Mock private FileStorageService fileStorageService;
    @Mock private NotificationService notificationService;

    private CitizenServiceImpl citizenService;
    private AdminServiceImpl adminService;
    private OfficerServiceImpl officerService;

    private User citizen;
    private User otherCitizen;
    private User admin;
    private User officer;
    private Department roadsDept;
    private Department waterDept;
    private IssueCategory roadCategory;

    @BeforeEach
    void setUp() {
        ComplaintTransitionValidator transitionValidator = new ComplaintTransitionValidator();
        FileUploadValidator fileUploadValidator = new FileUploadValidator(new AppProperties());
        ComplaintNumberGenerator numberGenerator = new ComplaintNumberGenerator(complaintRepository);
        ComplaintSupport complaintSupport = new ComplaintSupport(
                complaintRepository, attachmentRepository, assignmentRepository,
                statusHistoryRepository, feedbackRepository, userRepository, transitionValidator);

        citizenService = new CitizenServiceImpl(
                complaintRepository, categoryRepository, assignmentRepository,
                feedbackRepository, notificationRepository, userRepository,
                numberGenerator, aiService, fileStorageService,
                fileUploadValidator, transitionValidator, notificationService, complaintSupport);

        adminService = new AdminServiceImpl(
                complaintRepository, assignmentRepository, departmentRepository,
                categoryRepository, userRepository, feedbackRepository,
                new BCryptPasswordEncoder(), transitionValidator, notificationService, complaintSupport);

        officerService = new OfficerServiceImpl(
                complaintRepository, notificationRepository, userRepository,
                transitionValidator, fileStorageService, notificationService, complaintSupport);

        roadsDept = new Department();
        roadsDept.setId(1L);
        roadsDept.setDepartmentName("Public Works & Roads");
        roadsDept.setActive(true);

        waterDept = new Department();
        waterDept.setId(2L);
        waterDept.setDepartmentName("Municipal Water Board");
        waterDept.setActive(true);

        roadCategory = new IssueCategory();
        roadCategory.setId(1L);
        roadCategory.setCategoryName("Road Damage");
        roadCategory.setDefaultDepartment(roadsDept);
        roadCategory.setActive(true);

        citizen = new User();
        citizen.setId(100L);
        citizen.setFullName("Ananya Sharma");
        citizen.setEmail("ananya@example.com");
        citizen.setRole(UserRole.CITIZEN);
        citizen.setActive(true);

        otherCitizen = new User();
        otherCitizen.setId(101L);
        otherCitizen.setFullName("Rahul Verma");
        otherCitizen.setEmail("rahul@example.com");
        otherCitizen.setRole(UserRole.CITIZEN);
        otherCitizen.setActive(true);

        admin = new User();
        admin.setId(1L);
        admin.setFullName("Portal Admin");
        admin.setEmail("admin@fixora.example");
        admin.setRole(UserRole.ADMIN);
        admin.setActive(true);

        officer = new User();
        officer.setId(200L);
        officer.setFullName("Arjun Nair");
        officer.setEmail("arjun@fixora.example");
        officer.setRole(UserRole.OFFICER);
        officer.setDepartment(roadsDept);
        officer.setActive(true);
    }

    @Test
    void citizenCreatesComplaintWithInitialSubmittedStatusAndNotification() {
        CreateComplaintRequest req = new CreateComplaintRequest();
        req.setTitle("Deep pothole near Central Market");
        req.setDescription("Large pothole causing severe traffic hazard near pedestrian crossing.");
        req.setCategoryId(1L);
        req.setLocationAddress("14 Market Road");
        req.setArea("Ward 4");
        req.setIsPublic(true);

        when(userRepository.findByIdWithDepartment(100L)).thenReturn(Optional.of(citizen));
        when(categoryRepository.findWithDepartmentById(1L)).thenReturn(Optional.of(roadCategory));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(roadCategory));
        when(aiService.analyze(any(), any())).thenReturn(new AiAnalysisResponse(
                1L, "Road Damage", ComplaintPriority.HIGH, null, "Rule-based", AiAnalysisSource.RULE_BASED));
        when(complaintRepository.findTopByComplaintNumberStartingWithOrderByComplaintNumberDesc(any()))
                .thenReturn(Optional.empty());
        when(complaintRepository.save(any(Complaint.class))).thenAnswer(inv -> {
            Complaint c = inv.getArgument(0);
            c.setId(50L);
            return c;
        });

        ComplaintDetailResponse res = citizenService.createComplaint(100L, req, null);

        assertEquals(50L, res.id());
        assertEquals(ComplaintStatus.SUBMITTED, res.status());
        assertEquals(ComplaintPriority.HIGH, res.priority());
        assertEquals(AiAnalysisSource.RULE_BASED, res.aiAnalysisSource());
        verify(statusHistoryRepository).save(any());
        verify(notificationService).notifyUser(eq(citizen), any(), any());
        verify(notificationService).notifyAdmins(any(), any());
    }

    @Test
    void citizenCannotAccessAnotherCitizensComplaint() {
        Complaint complaint = buildComplaint(50L, citizen, null, ComplaintStatus.SUBMITTED);
        when(complaintRepository.findDetailedById(50L)).thenReturn(Optional.of(complaint));

        assertThrows(ForbiddenOperationException.class,
                () -> citizenService.getMyComplaintById(otherCitizen.getId(), 50L));
    }

    @Test
    void officerCannotAccessUnassignedComplaint() {
        Complaint complaint = buildComplaint(50L, citizen, officer, ComplaintStatus.ASSIGNED);
        when(complaintRepository.findDetailedById(50L)).thenReturn(Optional.of(complaint));

        assertThrows(ForbiddenOperationException.class,
                () -> officerService.getAssignedComplaintById(999L, 50L));
    }

    @Test
    void adminCannotAssignOfficerFromWrongDepartment() {
        Complaint complaint = buildComplaint(50L, citizen, null, ComplaintStatus.UNDER_REVIEW);
        when(complaintRepository.findDetailedById(50L)).thenReturn(Optional.of(complaint));
        when(userRepository.findByIdWithDepartment(1L)).thenReturn(Optional.of(admin));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(waterDept));
        when(userRepository.findByIdWithDepartment(200L)).thenReturn(Optional.of(officer));

        AssignComplaintRequest req = new AssignComplaintRequest(2L, 200L, "Assign to water", null, null);
        assertThrows(BadRequestException.class, () -> adminService.assignComplaint(1L, 50L, req));
    }

    @Test
    void adminAssignmentAndOfficerResolutionAndCitizenReopenWorkEndToEnd() {
        Complaint complaint = buildComplaint(50L, citizen, null, ComplaintStatus.UNDER_REVIEW);

        when(complaintRepository.findDetailedById(50L)).thenReturn(Optional.of(complaint));
        when(userRepository.findByIdWithDepartment(1L)).thenReturn(Optional.of(admin));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(roadsDept));
        when(userRepository.findByIdWithDepartment(200L)).thenReturn(Optional.of(officer));
        when(assignmentRepository.findByComplaintIdAndCurrentTrue(50L)).thenReturn(Optional.empty());
        when(complaintRepository.save(any(Complaint.class))).thenAnswer(inv -> inv.getArgument(0));

        ComplaintDetailResponse assigned = adminService.assignComplaint(
                1L, 50L, new AssignComplaintRequest(1L, 200L, "Dispatching crew", ComplaintPriority.URGENT, null));
        assertEquals(ComplaintStatus.ASSIGNED, assigned.status());
        assertEquals(ComplaintPriority.URGENT, assigned.priority());
        assertEquals(200L, assigned.assignedOfficerId());
        verify(assignmentRepository).save(any(ComplaintAssignment.class));

        // Officer moves ASSIGNED -> IN_PROGRESS -> RESOLVED
        OfficerStatusUpdateRequest inProgReq = new OfficerStatusUpdateRequest(
                ComplaintStatus.IN_PROGRESS, "Team reached site and began asphalt repair.");
        ComplaintDetailResponse inProg = officerService.updateComplaintStatus(200L, 50L, inProgReq);
        assertEquals(ComplaintStatus.IN_PROGRESS, inProg.status());

        OfficerStatusUpdateRequest resolveReq = new OfficerStatusUpdateRequest(
                ComplaintStatus.RESOLVED, "Pothole filled and compacted.");
        ComplaintDetailResponse resolved = officerService.updateComplaintStatus(200L, 50L, resolveReq);
        assertEquals(ComplaintStatus.RESOLVED, resolved.status());
        assertNotNull(resolved.resolvedAt());

        // Citizen reopens within 7 days
        complaint.setResolvedAt(LocalDateTime.now(ZoneOffset.UTC).minusDays(1));
        ComplaintDetailResponse reopened = citizenService.reopenComplaint(
                100L, 50L, new ReopenComplaintRequest("Surface sunk again after rain."));
        assertEquals(ComplaintStatus.REOPENED, reopened.status());
        assertNull(reopened.assignedOfficerId());
    }

    @Test
    void adminRejectionRequiresRemarks() {
        Complaint complaint = buildComplaint(50L, citizen, null, ComplaintStatus.SUBMITTED);
        when(complaintRepository.findDetailedById(50L)).thenReturn(Optional.of(complaint));
        when(userRepository.findByIdWithDepartment(1L)).thenReturn(Optional.of(admin));

        assertThrows(BadRequestException.class, () -> adminService.updateComplaintStatus(
                1L, 50L, new AdminComplaintStatusUpdateRequest(ComplaintStatus.REJECTED, "", null, null)));
    }

    private Complaint buildComplaint(Long id, User owner, User assigned, ComplaintStatus status) {
        Complaint c = new Complaint();
        c.setId(id);
        c.setComplaintNumber("FX-2026-000001");
        c.setCitizen(owner);
        c.setTitle("Deep pothole near Central Market");
        c.setDescription("Large pothole causing traffic hazard.");
        c.setCategory(roadCategory);
        c.setPriority(ComplaintPriority.HIGH);
        c.setStatus(status);
        c.setLocationAddress("14 Market Road");
        c.setArea("Ward 4");
        c.setAssignedOfficer(assigned);
        c.setDepartment(assigned != null ? assigned.getDepartment() : null);
        c.setPublic(true);
        return c;
    }
}
