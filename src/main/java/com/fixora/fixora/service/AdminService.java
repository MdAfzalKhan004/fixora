package com.fixora.fixora.service;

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

import java.util.List;

public interface AdminService {

    AdminDashboardResponse getDashboard();

    PagedResponse<ComplaintSummaryResponse> getComplaints(
            String search,
            Long categoryId,
            Long departmentId,
            Long officerId,
            ComplaintPriority priority,
            ComplaintStatus status,
            int page,
            int size,
            String sort
    );

    ComplaintDetailResponse getComplaintById(Long complaintId);

    ComplaintDetailResponse updateComplaintStatus(Long adminId, Long complaintId, AdminComplaintStatusUpdateRequest request);

    ComplaintDetailResponse assignComplaint(Long adminId, Long complaintId, AssignComplaintRequest request);

    List<UserResponse> getOfficers();

    UserResponse createOfficer(CreateOfficerRequest request);

    UserResponse updateOfficer(Long officerId, UpdateOfficerRequest request);

    List<DepartmentResponse> getDepartments();

    DepartmentResponse createDepartment(CreateDepartmentRequest request);

    DepartmentResponse updateDepartment(Long departmentId, UpdateDepartmentRequest request);

    List<CategoryResponse> getCategories();

    CategoryResponse createCategory(CreateCategoryRequest request);

    CategoryResponse updateCategory(Long categoryId, UpdateCategoryRequest request);

    AdminAnalyticsResponse getAnalytics();
}
