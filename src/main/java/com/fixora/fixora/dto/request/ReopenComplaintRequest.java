package com.fixora.fixora.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReopenComplaintRequest(
        @NotBlank(message = "Reopen reason is required.")
        @Size(min = 5, max = 500, message = "Remarks must be between 5 and 500 characters.")
        String remarks
) {
}
