package com.fixora.fixora.dto.response;

import java.util.List;
import java.util.Map;

public record AdminDashboardResponse(
        long totalComplaints,
        long pendingReviewCount,
        long assignedCount,
        long inProgressCount,
        long resolvedCount,
        long closedCount,
        long reopenedCount,
        long rejectedCount,
        long activeOfficersCount,
        long activeDepartmentsCount,
        Map<String, Long> priorityBreakdown,
        List<ComplaintSummaryResponse> recentComplaints
) {
}
