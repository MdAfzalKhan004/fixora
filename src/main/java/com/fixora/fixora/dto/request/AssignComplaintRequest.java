package com.fixora.fixora.dto.request;

import com.fixora.fixora.enums.ComplaintPriority;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AssignComplaintRequest(
        @NotNull(message = "Department ID is required.")
        Long departmentId,

        @NotNull(message = "Officer ID is required.")
        Long officerId,

        @Size(max = 500, message = "Assignment remarks must not exceed 500 characters.")
        String assignmentRemarks,

        ComplaintPriority priority,

        Long categoryId
) {
}
