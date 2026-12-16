package com.fixora.fixora.dto.response;

public record ApiMessageResponse(
        boolean success,
        String message
) {
}
