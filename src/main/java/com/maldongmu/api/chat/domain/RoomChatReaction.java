package com.maldongmu.api.chat.domain;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class RoomChatReaction {

    private Long chatReactionId;
    private Long chatId;
    private Long memberId;
    private String reactionType;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
