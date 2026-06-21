package com.maldongmu.api.room.dto;

/**
 * Result of leaving a room.
 */
public record LeaveRoomResponse(
        Long roomId,
        Long memberId,
        Boolean left
) {
}
