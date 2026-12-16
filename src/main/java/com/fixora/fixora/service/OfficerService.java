package com.fixora.fixora.service;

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
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface OfficerService {

    OfficerDashboardResponse getDashboard(Long officerId);

    PagedResponse<ComplaintSummaryResponse> getAssignedComplaints(
            Long officerId,
            String search,
            ComplaintPriority priority,
            ComplaintStatus status,
            int page,
            int size,
            String sort
    );

    ComplaintDetailResponse getAssignedComplaintById(Long officerId, Long complaintId);

    ComplaintDetailResponse updateComplaintStatus(Long officerId, Long complaintId, OfficerStatusUpdateRequest request);

    ComplaintDetailResponse addProgressUpdate(
            Long officerId,
            Long complaintId,
            OfficerProgressUpdateRequest request,
            List<MultipartFile> images
    );

    UserResponse getProfile(Long officerId);

    UserResponse updateProfile(Long officerId, UpdateProfileRequest request);
}
