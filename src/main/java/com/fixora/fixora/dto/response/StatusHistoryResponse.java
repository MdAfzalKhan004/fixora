package com.fixora.fixora.dto.response;

import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.enums.UserRole;

import java.time.LocalDateTime;

public record StatusHistoryResponse(
        Long id,
        ComplaintStatus previousStatus,
        ComplaintStatus newStatus,
        String changedByName,
        UserRole changedByRole,
        String remarks,
        LocalDateTime createdAt
) {
}
