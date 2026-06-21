package com.maldongmu.api.room.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

/**
 * Active member profile within a room.
 */
public record RoomMemberResponse(
        Long memberId,
        String memberName,
        String profileImageUrl,
        String roomRole,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime joinedAt
) {
}
