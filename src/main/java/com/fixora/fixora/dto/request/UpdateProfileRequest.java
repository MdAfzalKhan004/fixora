package com.fixora.fixora.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required.")
        @Size(min = 3, max = 120, message = "Full name must be between 3 and 120 characters.")
        String fullName,

        @Pattern(regexp = "^$|^[+0-9\\s()-]{7,20}$", message = "Please enter a valid phone number.")
        String phone
) {
}
