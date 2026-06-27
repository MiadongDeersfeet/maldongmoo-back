package com.maldongmu.api.recitation.dto;

/**
 * Marks check-in feed cards up to {@code lastReadCheckInDetailId} as read for the logged-in member.
 */
public record MarkCheckInReadRequest(
        Long lastReadCheckInDetailId
) {
}
