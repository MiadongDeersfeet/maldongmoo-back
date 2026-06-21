package com.maldongmu.api.room.dto;

/**
 * Request body for {@code POST /api/rooms}.
 */
public record CreateRoomRequest(
        String roomName,
        Integer memberLimit
) {
}
