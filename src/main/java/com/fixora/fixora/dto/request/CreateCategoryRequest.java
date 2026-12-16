package com.fixora.fixora.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(
        @NotBlank(message = "Category name is required.")
        @Size(min = 2, max = 120, message = "Category name must be between 2 and 120 characters.")
        String categoryName,

        @Size(max = 500, message = "Description must not exceed 500 characters.")
        String description,

        @NotNull(message = "Default department ID is required.")
        Long defaultDepartmentId
) {
}
