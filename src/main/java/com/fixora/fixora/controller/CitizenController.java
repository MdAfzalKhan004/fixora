package com.fixora.fixora.controller;

import com.fixora.fixora.dto.request.CloseComplaintRequest;
import com.fixora.fixora.dto.request.CreateComplaintRequest;
import com.fixora.fixora.dto.request.FeedbackRequest;
import com.fixora.fixora.dto.request.ReopenComplaintRequest;
import com.fixora.fixora.dto.request.UpdateProfileRequest;
import com.fixora.fixora.dto.response.CitizenDashboardResponse;
import com.fixora.fixora.dto.response.ComplaintDetailResponse;
import com.fixora.fixora.dto.response.ComplaintSummaryResponse;
import com.fixora.fixora.dto.response.FeedbackResponse;
import com.fixora.fixora.dto.response.PagedResponse;
import com.fixora.fixora.dto.response.UserResponse;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.service.CitizenService;
import com.fixora.fixora.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/v1/citizen")
public class CitizenController {

    private final CitizenService citizenService;

    public CitizenController(CitizenService citizenService) {
        this.citizenService = citizenService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<CitizenDashboardResponse> getDashboard() {
        return ResponseEntity.ok(citizenService.getDashboard(SecurityUtils.getCurrentUserId()));
    }

    @PostMapping(value = "/complaints", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ComplaintDetailResponse> createComplaint(
            @Valid @ModelAttribute CreateComplaintRequest request,
            @RequestParam(value = "images", required = false) List<MultipartFile> images
    ) {
        ComplaintDetailResponse response = citizenService.createComplaint(
                SecurityUtils.getCurrentUserId(), request, images);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/complaints")
    public ResponseEntity<PagedResponse<ComplaintSummaryResponse>> getMyComplaints(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) ComplaintPriority priority,
            @RequestParam(required = false) ComplaintStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "newest") String sort
    ) {
        return ResponseEntity.ok(citizenService.getMyComplaints(
                SecurityUtils.getCurrentUserId(), search, categoryId, priority, status, page, size, sort));
    }

    @GetMapping("/complaints/{id}")
    public ResponseEntity<ComplaintDetailResponse> getMyComplaintById(@PathVariable Long id) {
        return ResponseEntity.ok(citizenService.getMyComplaintById(SecurityUtils.getCurrentUserId(), id));
    }

    @PostMapping("/complaints/{id}/reopen")
    public ResponseEntity<ComplaintDetailResponse> reopenComplaint(
            @PathVariable Long id,
            @Valid @RequestBody ReopenComplaintRequest request
    ) {
        return ResponseEntity.ok(citizenService.reopenComplaint(SecurityUtils.getCurrentUserId(), id, request));
    }

    @PostMapping("/complaints/{id}/close")
    public ResponseEntity<ComplaintDetailResponse> closeComplaint(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CloseComplaintRequest request
    ) {
        return ResponseEntity.ok(citizenService.closeComplaint(SecurityUtils.getCurrentUserId(), id, request));
    }

    @PostMapping("/complaints/{id}/feedback")
    public ResponseEntity<FeedbackResponse> submitFeedback(
            @PathVariable Long id,
            @Valid @RequestBody FeedbackRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(citizenService.submitFeedback(SecurityUtils.getCurrentUserId(), id, request));
    }

    @GetMapping("/profile")
    public ResponseEntity<UserResponse> getProfile() {
        return ResponseEntity.ok(citizenService.getProfile(SecurityUtils.getCurrentUserId()));
    }

    @PatchMapping("/profile")
    public ResponseEntity<UserResponse> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(citizenService.updateProfile(SecurityUtils.getCurrentUserId(), request));
    }
}
