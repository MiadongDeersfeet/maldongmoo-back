package com.maldongmu.api.room.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * MyBatis result mapping model for {@code TB_ROOM_INVITE}.
 * Not a JPA entity.
 * <p>{@code inviteId} is {@code null} before insert; MyBatis sets it from Oracle Identity after insert.
 */
@Getter
@Setter
@NoArgsConstructor
public class RoomInvite {

    private Long inviteId;
    private Long roomId;
    private String inviteCode;
    private Long createdBy;
    private Integer useCount;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
