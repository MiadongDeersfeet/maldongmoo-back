package com.maldongmu.api.room.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * MyBatis result mapping model for {@code TB_ROOM}.
 * Not a JPA entity.
 * <p>{@code roomId} is {@code null} before insert; MyBatis sets it from Oracle Identity after insert.
 */
@Getter
@Setter
@NoArgsConstructor
public class Room {

    private Long roomId;
    private String roomName;
    private Long leaderId;
    private Integer memberLimit;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
