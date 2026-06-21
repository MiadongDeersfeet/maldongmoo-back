package com.maldongmu.api.auth.dto;

/**
 * CSRF token metadata for SPA clients.
 * <p>The {@code token} value matches the {@code XSRF-TOKEN} cookie set by {@code GET /api/csrf}.
 */
public record CsrfTokenResponse(
        String headerName,
        String parameterName,
        String token
) {
}
