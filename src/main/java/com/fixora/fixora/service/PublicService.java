package com.fixora.fixora.service;

import com.fixora.fixora.dto.response.CategoryResponse;
import com.fixora.fixora.dto.response.PagedResponse;
import com.fixora.fixora.dto.response.PublicIssueDetailResponse;
import com.fixora.fixora.dto.response.PublicIssueSummaryResponse;
import com.fixora.fixora.dto.response.PublicStatsResponse;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;

import java.util.List;

public interface PublicService {

    PublicStatsResponse getStats();

    List<CategoryResponse> getActiveCategories();

    PagedResponse<PublicIssueSummaryResponse> getPublicIssues(
            String search,
            Long categoryId,
            ComplaintPriority priority,
            ComplaintStatus status,
            int page,
            int size,
            String sort
    );

    PublicIssueDetailResponse getPublicIssueById(Long id);
}
