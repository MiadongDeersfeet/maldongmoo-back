package com.maldongmu.api.auth.dto;

/**
 * Current login session summary.
 */
public record MeResponse(
        boolean authenticated,
        Long memberId,
        String memberName,
        String profileImageUrl,
        String role
) {
}
