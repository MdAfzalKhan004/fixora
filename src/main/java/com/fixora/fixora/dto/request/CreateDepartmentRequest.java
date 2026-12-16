package com.fixora.fixora.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDepartmentRequest(
        @NotBlank(message = "Department name is required.")
        @Size(min = 2, max = 120, message = "Department name must be between 2 and 120 characters.")
        String departmentName,

        @Size(max = 500, message = "Description must not exceed 500 characters.")
        String description
) {
}
