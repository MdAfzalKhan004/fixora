package com.fixora.fixora.dto.request;

import jakarta.validation.constraints.Size;

public record UpdateCategoryRequest(
        @Size(min = 2, max = 120, message = "Category name must be between 2 and 120 characters.")
        String categoryName,

        @Size(max = 500, message = "Description must not exceed 500 characters.")
        String description,

        Long defaultDepartmentId,

        Boolean active
) {
}
