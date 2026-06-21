package com.maldongmu.api.chat.dto;

/**
 * Request body for {@code POST /api/rooms/{roomId}/chats}.
 */
public record SendChatMessageRequest(
        String messageText
) {
}
