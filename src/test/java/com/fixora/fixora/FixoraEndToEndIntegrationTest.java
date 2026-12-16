package com.fixora.fixora;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FixoraEndToEndIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullCivicComplaintLifecycleWithFlywaySecurityCsrfAndJpaValidation() throws Exception {
        // 1. Public categories seeded by Flyway V2
        MvcResult catsResult = mockMvc.perform(get("/api/v1/public/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andReturn();
        JsonNode cats = objectMapper.readTree(catsResult.getResponse().getContentAsString());
        long roadCatId = cats.get(0).get("id").asLong();
        long roadDeptId = cats.get(0).get("defaultDepartmentId").asLong();

        // 2. Fetch CSRF token and register citizen
        CsrfBundle guestCsrf = fetchCsrf(null);
        String registerJson = """
                {
                  "fullName": "Integration Citizen",
                  "email": "citizen.e2e@example.com",
                  "phone": "+91 9876543210",
                  "password": "CitizenPass123!"
                }
                """;
        mockMvc.perform(post("/api/v1/auth/register")
                        .session(guestCsrf.session())
                        .header(guestCsrf.headerName(), guestCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CITIZEN"));

        // Duplicate email blocked
        mockMvc.perform(post("/api/v1/auth/register")
                        .session(guestCsrf.session())
                        .header(guestCsrf.headerName(), guestCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isConflict());

        // 3. Citizen logs in and creates multipart complaint (private so attachment auth is testable)
        MockHttpSession citizenSession = login("citizen.e2e@example.com", "CitizenPass123!");
        CsrfBundle citizenCsrf = fetchCsrf(citizenSession);

        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01};
        MockMultipartFile image = new MockMultipartFile("images", "pothole.png", "image/png", pngBytes);

        MvcResult createResult = mockMvc.perform(multipart("/api/v1/citizen/complaints")
                        .file(image)
                        .param("title", "Collapsed drain cover on Oak Avenue")
                        .param("description", "Exposed live wire and broken concrete cover near Oak Primary School gate.")
                        .param("categoryId", String.valueOf(roadCatId))
                        .param("locationAddress", "25 Oak Avenue")
                        .param("area", "Ward 3")
                        .param("isPublic", "false")
                        .session(citizenSession)
                        .header(citizenCsrf.headerName(), citizenCsrf.token()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.aiAnalysisSource").value("RULE_BASED"))
                .andExpect(jsonPath("$.attachments.length()").value(1))
                .andReturn();

        JsonNode createdComplaint = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long complaintId = createdComplaint.get("id").asLong();
        String attachmentUrl = createdComplaint.get("attachments").get(0).get("downloadUrl").asString();

        // Private complaint must NOT appear on public endpoint; private attachment requires auth
        mockMvc.perform(get("/api/v1/public/issues/" + complaintId)).andExpect(status().isNotFound());
        mockMvc.perform(get(attachmentUrl)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(attachmentUrl).session(citizenSession)).andExpect(status().isOk());

        // 4. Bootstrapped Admin logs in, creates Officer, reviews & assigns complaint
        MockHttpSession adminSession = login("admin@fixora.test", "AdminPass123!");
        CsrfBundle adminCsrf = fetchCsrf(adminSession);

        String officerJson = """
                {
                  "fullName": "Integration Officer",
                  "email": "officer.e2e@example.com",
                  "phone": "+91 9000011111",
                  "password": "OfficerPass123!",
                  "departmentId": %d,
                  "mustChangePassword": true
                }
                """.formatted(roadDeptId);
        MvcResult officerRes = mockMvc.perform(post("/api/v1/admin/officers")
                        .session(adminSession)
                        .header(adminCsrf.headerName(), adminCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(officerJson))
                .andExpect(status().isCreated())
                .andReturn();
        long officerId = objectMapper.readTree(officerRes.getResponse().getContentAsString()).get("id").asLong();

        // Admin moves SUBMITTED -> UNDER_REVIEW
        mockMvc.perform(patch("/api/v1/admin/complaints/" + complaintId + "/status")
                        .session(adminSession)
                        .header(adminCsrf.headerName(), adminCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"UNDER_REVIEW\", \"remarks\": \"Verified urgency.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));

        // Admin assigns UNDER_REVIEW -> ASSIGNED
        String assignJson = """
                {
                  "departmentId": %d,
                  "officerId": %d,
                  "assignmentRemarks": "Dispatch field team immediately.",
                  "priority": "URGENT"
                }
                """.formatted(roadDeptId, officerId);
        mockMvc.perform(post("/api/v1/admin/complaints/" + complaintId + "/assign")
                        .session(adminSession)
                        .header(adminCsrf.headerName(), adminCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.priority").value("URGENT"));

        // 5. Officer logs in, moves ASSIGNED -> IN_PROGRESS -> RESOLVED
        MockHttpSession officerSession = login("officer.e2e@example.com", "OfficerPass123!");
        CsrfBundle officerCsrf = fetchCsrf(officerSession);

        mockMvc.perform(patch("/api/v1/officer/complaints/" + complaintId + "/status")
                        .session(officerSession)
                        .header(officerCsrf.headerName(), officerCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"IN_PROGRESS\", \"remarks\": \"Crew arrived and barricaded site.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(patch("/api/v1/officer/complaints/" + complaintId + "/status")
                        .session(officerSession)
                        .header(officerCsrf.headerName(), officerCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"RESOLVED\", \"remarks\": \"Replaced cover and restored safety.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        // 6. Citizen closes resolved complaint and submits feedback
        citizenCsrf = fetchCsrf(citizenSession);
        mockMvc.perform(post("/api/v1/citizen/complaints/" + complaintId + "/close")
                        .session(citizenSession)
                        .header(citizenCsrf.headerName(), citizenCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remarks\": \"Verified and safe.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mockMvc.perform(post("/api/v1/citizen/complaints/" + complaintId + "/feedback")
                        .session(citizenSession)
                        .header(citizenCsrf.headerName(), citizenCsrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\": 5, \"comments\": \"Fast turnaround!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5));

        // 7. Citizen notifications populated & mark-all-read works
        MvcResult notifRes = mockMvc.perform(get("/api/v1/notifications").session(citizenSession))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode notifJson = objectMapper.readTree(notifRes.getResponse().getContentAsString());
        assertNotNull(notifJson.get("unreadCount"));
        assertEquals(true, notifJson.get("unreadCount").asLong() >= 3);

        mockMvc.perform(patch("/api/v1/notifications/read-all")
                        .session(citizenSession)
                        .header(citizenCsrf.headerName(), citizenCsrf.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // 8. Logout invalidates session
        mockMvc.perform(post("/api/v1/auth/logout")
                        .session(citizenSession)
                        .header(citizenCsrf.headerName(), citizenCsrf.token()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/auth/me").session(citizenSession))
                .andExpect(status().isUnauthorized());
    }

    private MockHttpSession login(String email, String password) throws Exception {
        CsrfBundle csrf = fetchCsrf(null);
        String body = objectMapper.writeValueAsString(java.util.Map.of("email", email, "password", password));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .session(csrf.session())
                        .header(csrf.headerName(), csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private CsrfBundle fetchCsrf(MockHttpSession existingSession) throws Exception {
        var req = get("/api/v1/auth/csrf");
        if (existingSession != null) {
            req.session(existingSession);
        }
        MvcResult res = mockMvc.perform(req).andExpect(status().isOk()).andReturn();
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        MockHttpSession session = (MockHttpSession) res.getRequest().getSession(true);
        return new CsrfBundle(session, node.get("headerName").asString(), node.get("token").asString());
    }

    private record CsrfBundle(MockHttpSession session, String headerName, String token) {
    }
}
