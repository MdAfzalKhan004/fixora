package com.fixora.fixora.dto.response;

import java.time.LocalDateTime;

public record DepartmentResponse(
        Long id,
        String departmentName,
        String description,
        boolean active,
        LocalDateTime createdAt
) {
}
