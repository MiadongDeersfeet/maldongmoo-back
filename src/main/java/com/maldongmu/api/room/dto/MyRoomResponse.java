package com.maldongmu.api.room.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

/**
 * A room the logged-in member is actively participating in.
 */
public record MyRoomResponse(
        Long roomId,
        String roomName,
        Long leaderId,
        Integer memberLimit,
        Integer memberCount,
        String myRole,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime joinedAt,
        String inviteCode,
        Integer unreadChatCount,
        Integer unreadCheckInCount,
        Boolean hasNewActivity
) {
}
