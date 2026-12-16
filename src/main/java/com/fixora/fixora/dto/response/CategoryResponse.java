package com.fixora.fixora.dto.response;

import java.time.LocalDateTime;

public record CategoryResponse(
        Long id,
        String categoryName,
        String description,
        Long defaultDepartmentId,
        String defaultDepartmentName,
        boolean active,
        LocalDateTime createdAt
) {
}
