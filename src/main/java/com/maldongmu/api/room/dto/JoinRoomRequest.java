package com.maldongmu.api.room.dto;

/**
 * Request body for {@code POST /api/rooms/join}.
 */
public record JoinRoomRequest(
        String inviteCode
) {
}
