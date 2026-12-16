package com.fixora.fixora.dto.response;

public record CsrfTokenResponse(
        String token,
        String headerName,
        String parameterName
) {
}
