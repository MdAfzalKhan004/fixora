package com.fixora.fixora.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiAnalyzeRequest(
        @NotBlank(message = "Complaint title is required for AI analysis.")
        @Size(min = 5, max = 150, message = "Title must be between 5 and 150 characters.")
        String title,

        @NotBlank(message = "Complaint description is required for AI analysis.")
        @Size(min = 10, max = 4000, message = "Description must be between 10 and 4000 characters.")
        String description
) {
}
