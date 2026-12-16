package com.fixora.fixora.dto.response;

import java.util.List;

public record OfficerDashboardResponse(
        long totalAssigned,
        long pendingAcceptanceCount,
        long inProgressCount,
        long resolvedCount,
        long unreadNotifications,
        List<ComplaintSummaryResponse> recentAssignedComplaints
) {
}
