package com.maldongmu.api.room.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

/**
 * Detailed view of a room for an actively participating member.
 */
public record RoomDetailResponse(
        Long roomId,
        String roomName,
        Long leaderId,
        Integer memberLimit,
        Integer memberCount,
        String myRole,
        String inviteCode,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime createdAt
) {
}
