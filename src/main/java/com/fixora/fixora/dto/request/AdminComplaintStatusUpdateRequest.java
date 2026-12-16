package com.fixora.fixora.dto.request;

import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdminComplaintStatusUpdateRequest(
        @NotNull(message = "Status is required.")
        ComplaintStatus status,

        @Size(max = 500, message = "Remarks must not exceed 500 characters.")
        String remarks,

        Long categoryId,

        ComplaintPriority priority
) {
}
