package com.maldongmu.api.room.dto;

/**
 * Input for creating a new room. Login user resolution is handled by a future controller layer.
 */
public record CreateRoomCommand(
        Long leaderId,
        String roomName,
        Integer memberLimit
) {
}
