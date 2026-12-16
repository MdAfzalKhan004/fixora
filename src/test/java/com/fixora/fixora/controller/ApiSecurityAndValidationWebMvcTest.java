package com.fixora.fixora.controller;

import com.fixora.fixora.config.SecurityConfig;
import com.fixora.fixora.dto.response.ComplaintDetailResponse;
import com.fixora.fixora.dto.response.PagedResponse;
import com.fixora.fixora.dto.response.PublicStatsResponse;
import com.fixora.fixora.dto.response.UserResponse;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.enums.UserRole;
import com.fixora.fixora.exception.GlobalExceptionHandler;
import com.fixora.fixora.security.CustomUserDetails;
import com.fixora.fixora.security.RestAccessDeniedHandler;
import com.fixora.fixora.security.RestAuthenticationEntryPoint;
import com.fixora.fixora.service.AdminService;
import com.fixora.fixora.service.AiCategorizationService;
import com.fixora.fixora.service.AuthService;
import com.fixora.fixora.service.CitizenService;
import com.fixora.fixora.service.FileStorageService;
import com.fixora.fixora.service.NotificationService;
import com.fixora.fixora.service.OfficerService;
import com.fixora.fixora.service.PublicService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        AuthController.class,
        PublicController.class,
        CitizenController.class,
        AdminController.class,
        OfficerController.class,
        NotificationController.class,
        AiController.class,
        AttachmentController.class
})
@Import({
        SecurityConfig.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class ApiSecurityAndValidationWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private AuthService authService;
    @MockitoBean private PublicService publicService;
    @MockitoBean private CitizenService citizenService;
    @MockitoBean private AdminService adminService;
    @MockitoBean private OfficerService officerService;
    @MockitoBean private NotificationService notificationService;
    @MockitoBean private AiCategorizationService aiCategorizationService;
    @MockitoBean private FileStorageService fileStorageService;

    @Test
    void csrfAndPublicEndpointsAccessibleToGuests() throws Exception {
        when(publicService.getStats()).thenReturn(new PublicStatsResponse(5, 3, 2, 5, 6, 4.5));

        mockMvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"));

        mockMvc.perform(get("/api/v1/public/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPublicIssues").value(5));
    }

    @Test
    void registerRequiresCsrfAndValidPayload() throws Exception {
        String validJson = """
                {
                  "fullName": "Ananya Sharma",
                  "email": "ananya@example.com",
                  "phone": "+91 9876543210",
                  "password": "StrongPassword123!"
                }
                """;

        // Missing CSRF -> 403
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andExpect(status().isForbidden());

        // Invalid email/password -> 400 with fieldErrors
        String invalidJson = """
                {
                  "fullName": "An",
                  "email": "not-an-email",
                  "phone": "abc",
                  "password": "123"
                }
                """;
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        when(authService.registerCitizen(any())).thenReturn(new UserResponse(
                10L, "Ananya Sharma", "ananya@example.com", "+91 9876543210",
                UserRole.CITIZEN, null, null, true, false, LocalDateTime.now(ZoneOffset.UTC)));

        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CITIZEN"));
    }

    @Test
    void enforcesRoleBasedAuthorizationAcrossEndpoints() throws Exception {
        // Guest -> 401
        mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/citizen/dashboard")).andExpect(status().isUnauthorized());

        CustomUserDetails citizen = principal(100L, "citizen@example.com", UserRole.CITIZEN);
        CustomUserDetails officer = principal(200L, "officer@example.com", UserRole.OFFICER);
        CustomUserDetails admin = principal(1L, "admin@example.com", UserRole.ADMIN);

        // Citizen cannot hit admin or officer endpoints
        mockMvc.perform(get("/api/v1/admin/complaints").with(user(citizen))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/officer/complaints").with(user(citizen))).andExpect(status().isForbidden());

        // Officer cannot hit admin or citizen endpoints
        mockMvc.perform(get("/api/v1/admin/officers").with(user(officer))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/citizen/complaints").with(user(officer))).andExpect(status().isForbidden());

        // Admin can access admin complaints, Officer can access officer complaints
        when(adminService.getComplaints(any(), any(), any(), any(), any(), any(), eq(0), eq(10), eq("newest")))
                .thenReturn(new PagedResponse<>(List.of(), 0, 10, 0, 0, true));
        mockMvc.perform(get("/api/v1/admin/complaints").with(user(admin))).andExpect(status().isOk());

        when(officerService.getAssignedComplaints(eq(200L), any(), any(), any(), eq(0), eq(10), eq("newest")))
                .thenReturn(new PagedResponse<>(List.of(), 0, 10, 0, 0, true));
        mockMvc.perform(get("/api/v1/officer/complaints").with(user(officer))).andExpect(status().isOk());
    }

    @Test
    void citizenCanSubmitMultipartComplaintAndInvalidFeedbackFailsValidation() throws Exception {
        CustomUserDetails citizen = principal(100L, "citizen@example.com", UserRole.CITIZEN);
        byte[] pngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile image = new MockMultipartFile("images", "evidence.png", "image/png", pngHeader);

        ComplaintDetailResponse detail = new ComplaintDetailResponse(
                55L, "FX-2026-000001", "Broken streetlight outside station",
                "Streetlight pole has been dark for five nights creating safety concerns.",
                5L, "Street Lighting", null, null, null, null,
                100L, "Ananya Sharma", "citizen@example.com", "9876543210",
                ComplaintPriority.HIGH, ComplaintStatus.SUBMITTED,
                "12 Station Road", "Ward 4", "Metro Exit 2", null, null, true,
                5L, "Street Lighting", ComplaintPriority.HIGH, null, "Rule-based", null,
                LocalDateTime.now(ZoneOffset.UTC), LocalDateTime.now(ZoneOffset.UTC), null, null,
                false, List.of(), List.of(), List.of(), null
        );
        when(citizenService.createComplaint(eq(100L), any(), any())).thenReturn(detail);

        mockMvc.perform(multipart("/api/v1/citizen/complaints")
                        .file(image)
                        .param("title", "Broken streetlight outside station")
                        .param("description", "Streetlight pole has been dark for five nights creating safety concerns.")
                        .param("categoryId", "5")
                        .param("locationAddress", "12 Station Road")
                        .param("area", "Ward 4")
                        .param("isPublic", "true")
                        .with(user(citizen))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.complaintNumber").value("FX-2026-000001"))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        // Invalid rating > 5 -> 400 Bad Request
        mockMvc.perform(post("/api/v1/citizen/complaints/55/feedback")
                        .with(user(citizen))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\": 9, \"comments\": \"Too high\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.rating").exists());

        // Malformed status enum -> 400 Bad Request
        CustomUserDetails admin = principal(1L, "admin@example.com", UserRole.ADMIN);
        mockMvc.perform(patch("/api/v1/admin/complaints/55/status")
                        .with(user(admin))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"UNKNOWN_STATUS\"}"))
                .andExpect(status().isBadRequest());
    }

    private CustomUserDetails principal(Long id, String email, UserRole role) {
        User u = new User();
        u.setId(id);
        u.setFullName("Test " + role.name());
        u.setEmail(email);
        u.setPasswordHash("encoded");
        u.setRole(role);
        u.setActive(true);
        return new CustomUserDetails(u);
    }
}
