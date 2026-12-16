package com.fixora.fixora.service;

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
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CitizenService {

    CitizenDashboardResponse getDashboard(Long citizenId);

    ComplaintDetailResponse createComplaint(Long citizenId, CreateComplaintRequest request, List<MultipartFile> images);

    PagedResponse<ComplaintSummaryResponse> getMyComplaints(
            Long citizenId,
            String search,
            Long categoryId,
            ComplaintPriority priority,
            ComplaintStatus status,
            int page,
            int size,
            String sort
    );

    ComplaintDetailResponse getMyComplaintById(Long citizenId, Long complaintId);

    ComplaintDetailResponse reopenComplaint(Long citizenId, Long complaintId, ReopenComplaintRequest request);

    ComplaintDetailResponse closeComplaint(Long citizenId, Long complaintId, CloseComplaintRequest request);

    FeedbackResponse submitFeedback(Long citizenId, Long complaintId, FeedbackRequest request);

    UserResponse getProfile(Long citizenId);

    UserResponse updateProfile(Long citizenId, UpdateProfileRequest request);
}
