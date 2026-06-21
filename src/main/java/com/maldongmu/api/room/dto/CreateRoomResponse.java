package com.maldongmu.api.room.dto;

/**
 * Response body for a successfully created room.
 */
public record CreateRoomResponse(
        Long roomId,
        String roomName,
        Long leaderId,
        Integer memberLimit,
        String inviteCode
) {

    public static CreateRoomResponse from(CreateRoomResult result) {
        return new CreateRoomResponse(
                result.roomId(),
                result.roomName(),
                result.leaderId(),
                result.memberLimit(),
                result.inviteCode()
        );
    }
}
