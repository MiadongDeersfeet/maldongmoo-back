package com.maldongmu.api.room.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * MyBatis result mapping model for {@code TB_ROOM_MEMBER}.
 * Not a JPA entity.
 * <p>{@code roomMemberId} is {@code null} before insert; MyBatis sets it from Oracle Identity after insert.
 */
@Getter
@Setter
@NoArgsConstructor
public class RoomMember {

    private Long roomMemberId;
    private Long roomId;
    private Long memberId;
    private String roomRole;
    private String status;
    private LocalDateTime joinedAt;
    private LocalDateTime leftAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
