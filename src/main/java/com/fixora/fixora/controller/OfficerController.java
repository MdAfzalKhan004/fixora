package com.fixora.fixora.controller;

import com.fixora.fixora.dto.request.OfficerProgressUpdateRequest;
import com.fixora.fixora.dto.request.OfficerStatusUpdateRequest;
import com.fixora.fixora.dto.request.UpdateProfileRequest;
import com.fixora.fixora.dto.response.ComplaintDetailResponse;
import com.fixora.fixora.dto.response.ComplaintSummaryResponse;
import com.fixora.fixora.dto.response.OfficerDashboardResponse;
import com.fixora.fixora.dto.response.PagedResponse;
import com.fixora.fixora.dto.response.UserResponse;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.service.OfficerService;
import com.fixora.fixora.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/officer")
public class OfficerController {

    private final OfficerService officerService;

    public OfficerController(OfficerService officerService) {
        this.officerService = officerService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<OfficerDashboardResponse> getDashboard() {
        return ResponseEntity.ok(officerService.getDashboard(SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/complaints")
    public ResponseEntity<PagedResponse<ComplaintSummaryResponse>> getAssignedComplaints(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ComplaintPriority priority,
            @RequestParam(required = false) ComplaintStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "newest") String sort
    ) {
        return ResponseEntity.ok(officerService.getAssignedComplaints(
                SecurityUtils.getCurrentUserId(), search, priority, status, page, size, sort));
    }

    @GetMapping("/complaints/{id}")
    public ResponseEntity<ComplaintDetailResponse> getAssignedComplaintById(@PathVariable Long id) {
        return ResponseEntity.ok(officerService.getAssignedComplaintById(SecurityUtils.getCurrentUserId(), id));
    }

    @PatchMapping("/complaints/{id}/status")
    public ResponseEntity<ComplaintDetailResponse> updateComplaintStatus(
            @PathVariable Long id,
            @Valid @RequestBody OfficerStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(officerService.updateComplaintStatus(
                SecurityUtils.getCurrentUserId(), id, request));
    }

    @PostMapping(value = "/complaints/{id}/updates", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ComplaintDetailResponse> addMultipartProgressUpdate(
            @PathVariable Long id,
            @Valid @ModelAttribute OfficerProgressUpdateRequest request,
            @RequestParam(value = "images", required = false) List<MultipartFile> images
    ) {
        return ResponseEntity.ok(officerService.addProgressUpdate(
                SecurityUtils.getCurrentUserId(), id, request, images));
    }

    @PostMapping(value = "/complaints/{id}/updates", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ComplaintDetailResponse> addJsonProgressUpdate(
            @PathVariable Long id,
            @Valid @RequestBody OfficerProgressUpdateRequest request
    ) {
        return ResponseEntity.ok(officerService.addProgressUpdate(
                SecurityUtils.getCurrentUserId(), id, request, null));
    }

    @GetMapping("/profile")
    public ResponseEntity<UserResponse> getProfile() {
        return ResponseEntity.ok(officerService.getProfile(SecurityUtils.getCurrentUserId()));
    }

    @PatchMapping("/profile")
    public ResponseEntity<UserResponse> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(officerService.updateProfile(SecurityUtils.getCurrentUserId(), request));
    }
}
