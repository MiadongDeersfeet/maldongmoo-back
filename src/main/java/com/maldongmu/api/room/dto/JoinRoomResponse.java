package com.maldongmu.api.room.dto;

/**
 * Response body for a successful room join.
 */
public record JoinRoomResponse(
        Long roomId,
        String roomName,
        String myRole,
        Integer memberCount
) {
}
