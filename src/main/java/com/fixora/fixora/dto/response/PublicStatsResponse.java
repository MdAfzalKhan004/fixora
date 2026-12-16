package com.fixora.fixora.dto.response;

public record PublicStatsResponse(
        long totalPublicIssues,
        long resolvedOrClosedCount,
        long activeInProgressCount,
        long activeDepartments,
        long activeCategories,
        Double averageFeedbackRating
) {
}
