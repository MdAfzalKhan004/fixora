package com.fixora.fixora.dto.response;

import java.time.LocalDateTime;

public record FeedbackResponse(
        Long id,
        Integer rating,
        String comments,
        String citizenName,
        LocalDateTime createdAt
) {
}
