package com.maldongmu.api.room.dto;

public record EncourageRoomMemberResponse(
        Long roomId,
        Long memberId,
        Boolean encouraged
) {
}
