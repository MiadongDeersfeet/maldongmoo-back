package com.maldongmu.api.recitation.dto;

/**
 * Amen state for a check-in card after add or cancel.
 */
public record AmenResponse(
        Long checkInId,
        int amenCount,
        boolean amenedByMe
) {
}
