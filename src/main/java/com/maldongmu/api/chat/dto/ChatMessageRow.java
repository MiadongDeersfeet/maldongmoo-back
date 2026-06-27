package com.maldongmu.api.chat.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.maldongmu.api.global.support.AppDateTimeSupport;

import java.time.LocalDateTime;
import java.util.Collections;

/**
 * MyBatis row for {@code TB_ROOM_CHAT} list/detail queries.
 * Reaction fields are enriched in {@link com.maldongmu.api.chat.service.ChatReactionService}.
 */
public record ChatMessageRow(
        Long messageId,
        Long roomId,
        Long memberId,
        String memberName,
        String profileImageUrl,
        String messageText,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime createdAt,
        String isDeleted,
        Integer unreadCount
) {
    public ChatMessageResponse toResponse() {
        return new ChatMessageResponse(
                messageId,
                roomId,
                memberId,
                memberName,
                profileImageUrl,
                messageText,
                AppDateTimeSupport.toDisplayDateTime(createdAt),
                isDeleted,
                unreadCount,
                Collections.emptyList(),
                null
        );
    }
}
