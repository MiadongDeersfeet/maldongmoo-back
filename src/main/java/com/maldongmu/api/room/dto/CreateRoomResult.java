package com.maldongmu.api.room.dto;

/**
 * Result of a successful room creation transaction.
 */
public record CreateRoomResult(
        Long roomId,
        String roomName,
        Long leaderId,
        Integer memberLimit,
        String inviteCode
) {
}
