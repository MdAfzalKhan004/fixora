package com.fixora.fixora.controller;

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
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.service.AdminService;
import com.fixora.fixora.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardResponse> getDashboard() {
        return ResponseEntity.ok(adminService.getDashboard());
    }

    @GetMapping("/complaints")
    public ResponseEntity<PagedResponse<ComplaintSummaryResponse>> getComplaints(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long officerId,
            @RequestParam(required = false) ComplaintPriority priority,
            @RequestParam(required = false) ComplaintStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "newest") String sort
    ) {
        return ResponseEntity.ok(adminService.getComplaints(
                search, categoryId, departmentId, officerId, priority, status, page, size, sort));
    }

    @GetMapping("/complaints/{id}")
    public ResponseEntity<ComplaintDetailResponse> getComplaintById(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.getComplaintById(id));
    }

    @PatchMapping("/complaints/{id}/status")
    public ResponseEntity<ComplaintDetailResponse> updateComplaintStatus(
            @PathVariable Long id,
            @Valid @RequestBody AdminComplaintStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(adminService.updateComplaintStatus(SecurityUtils.getCurrentUserId(), id, request));
    }

    @PostMapping("/complaints/{id}/assign")
    public ResponseEntity<ComplaintDetailResponse> assignComplaint(
            @PathVariable Long id,
            @Valid @RequestBody AssignComplaintRequest request
    ) {
        return ResponseEntity.ok(adminService.assignComplaint(SecurityUtils.getCurrentUserId(), id, request));
    }

    @GetMapping("/officers")
    public ResponseEntity<List<UserResponse>> getOfficers() {
        return ResponseEntity.ok(adminService.getOfficers());
    }

    @PostMapping("/officers")
    public ResponseEntity<UserResponse> createOfficer(@Valid @RequestBody CreateOfficerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createOfficer(request));
    }

    @PatchMapping("/officers/{id}")
    public ResponseEntity<UserResponse> updateOfficer(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOfficerRequest request
    ) {
        return ResponseEntity.ok(adminService.updateOfficer(id, request));
    }

    @GetMapping("/departments")
    public ResponseEntity<List<DepartmentResponse>> getDepartments() {
        return ResponseEntity.ok(adminService.getDepartments());
    }

    @PostMapping("/departments")
    public ResponseEntity<DepartmentResponse> createDepartment(@Valid @RequestBody CreateDepartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createDepartment(request));
    }

    @PatchMapping("/departments/{id}")
    public ResponseEntity<DepartmentResponse> updateDepartment(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDepartmentRequest request
    ) {
        return ResponseEntity.ok(adminService.updateDepartment(id, request));
    }

    @GetMapping("/categories")
    public ResponseEntity<List<CategoryResponse>> getCategories() {
        return ResponseEntity.ok(adminService.getCategories());
    }

    @PostMapping("/categories")
    public ResponseEntity<CategoryResponse> createCategory(@Valid @RequestBody CreateCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createCategory(request));
    }

    @PatchMapping("/categories/{id}")
    public ResponseEntity<CategoryResponse> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCategoryRequest request
    ) {
        return ResponseEntity.ok(adminService.updateCategory(id, request));
    }

    @GetMapping("/analytics")
    public ResponseEntity<AdminAnalyticsResponse> getAnalytics() {
        return ResponseEntity.ok(adminService.getAnalytics());
    }
}
