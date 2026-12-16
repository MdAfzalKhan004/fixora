package com.fixora.fixora.dto.response;

import java.time.LocalDateTime;

public record AssignmentResponse(
        Long id,
        Long departmentId,
        String departmentName,
        Long officerId,
        String officerName,
        String assignedByName,
        LocalDateTime assignedAt,
        String assignmentRemarks,
        boolean current
) {
}
