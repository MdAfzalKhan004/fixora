package com.fixora.fixora.dto.response;

import java.util.Map;

public record AdminAnalyticsResponse(
        long totalComplaints,
        long resolvedOrClosedCount,
        double resolutionRatePercent,
        Double averageFeedbackRating,
        Map<String, Long> statusDistribution,
        Map<String, Long> priorityDistribution,
        Map<String, Long> categoryDistribution,
        Map<String, Long> departmentDistribution
) {
}
