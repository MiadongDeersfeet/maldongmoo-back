package com.maldongmu.api.chat.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

/**
 * Chat message for list and create responses.
 * <p>{@code isDeleted} follows front mock convention: {@code 'N'} = active message, {@code 'Y'} = deleted.
 */
public record ChatMessageResponse(
        Long messageId,
        Long roomId,
        Long memberId,
        String memberName,
        String profileImageUrl,
        String messageText,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime createdAt,
        String isDeleted
) {
}
