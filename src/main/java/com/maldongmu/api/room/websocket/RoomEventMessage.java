package com.maldongmu.api.room.websocket;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record RoomEventMessage(
        RoomEventType type,
        Long roomId,
        Long sectionId,
        Long checkInId,
        Long memberId,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime occurredAt
) {

    public static RoomEventMessage of(
            RoomEventType type,
            Long roomId,
            Long sectionId,
            Long checkInId,
            Long memberId
    ) {
        return new RoomEventMessage(type, roomId, sectionId, checkInId, memberId, LocalDateTime.now());
    }
}
