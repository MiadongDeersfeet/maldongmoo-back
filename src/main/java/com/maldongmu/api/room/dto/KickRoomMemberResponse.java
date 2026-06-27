package com.maldongmu.api.room.dto;

public record KickRoomMemberResponse(
        Long roomId,
        Long memberId,
        Boolean kicked
) {
}
