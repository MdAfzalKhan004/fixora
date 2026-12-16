package com.fixora.fixora.dto.response;

import java.util.List;

public record CitizenDashboardResponse(
        long totalComplaints,
        long openComplaints,
        long resolvedComplaints,
        long closedComplaints,
        long unreadNotifications,
        List<ComplaintSummaryResponse> recentComplaints
) {
}
