package com.fixora.fixora.dto.response;

import com.fixora.fixora.enums.AiAnalysisSource;
import com.fixora.fixora.enums.ComplaintPriority;

public record AiAnalysisResponse(
        Long suggestedCategoryId,
        String suggestedCategoryName,
        ComplaintPriority suggestedPriority,
        Double confidence,
        String explanation,
        AiAnalysisSource analysisSource
) {
}
