package com.maldongmu.api.chat.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * MyBatis result mapping model for {@code TB_ROOM_CHAT}.
 */
@Getter
@Setter
@NoArgsConstructor
public class RoomChat {

    private Long chatId;
    private Long roomId;
    private Long memberId;
    private String chatContent;
    private Integer editCount;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
