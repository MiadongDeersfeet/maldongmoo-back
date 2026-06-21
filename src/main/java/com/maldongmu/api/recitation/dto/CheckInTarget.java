package com.maldongmu.api.recitation.dto;

/**
 * Minimal check-in fields required for amen authorization.
 */
public record CheckInTarget(
        Long checkInId,
        Long roomId,
        Long memberId,
        String status
) {
}
