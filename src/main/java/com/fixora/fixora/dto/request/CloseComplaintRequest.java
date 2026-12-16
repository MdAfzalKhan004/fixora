package com.fixora.fixora.dto.request;

import jakarta.validation.constraints.Size;

public record CloseComplaintRequest(
        @Size(max = 500, message = "Remarks must not exceed 500 characters.")
        String remarks
) {
}
