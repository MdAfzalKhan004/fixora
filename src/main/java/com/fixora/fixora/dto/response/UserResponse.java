package com.fixora.fixora.dto.response;

import com.fixora.fixora.enums.UserRole;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        UserRole role,
        Long departmentId,
        String departmentName,
        boolean active,
        boolean mustChangePassword,
        LocalDateTime createdAt
) {
}
