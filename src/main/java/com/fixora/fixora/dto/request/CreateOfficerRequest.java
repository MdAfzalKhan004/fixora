package com.fixora.fixora.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateOfficerRequest(
        @NotBlank(message = "Full name is required.")
        @Size(min = 3, max = 120, message = "Full name must be between 3 and 120 characters.")
        String fullName,

        @NotBlank(message = "Email address is required.")
        @Email(message = "Please enter a valid email address.")
        @Size(max = 160, message = "Email must not exceed 160 characters.")
        String email,

        @Pattern(regexp = "^$|^[+0-9\\s()-]{7,20}$", message = "Please enter a valid phone number.")
        String phone,

        @NotBlank(message = "Temporary password is required.")
        @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters.")
        String password,

        @NotNull(message = "Department ID is required.")
        Long departmentId,

        Boolean mustChangePassword
) {
}
