package com.maldongmu.api.chat.dto;

/**
 * Active room member read cursor for chat read-count calculation.
 */
public record ChatReadCursorRow(
        Long memberId,
        Long lastReadChatId
) {
}
