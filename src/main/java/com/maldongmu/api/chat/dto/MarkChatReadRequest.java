package com.maldongmu.api.chat.dto;

/**
 * Marks chat messages up to {@code lastReadChatId} as read for the logged-in member.
 */
public record MarkChatReadRequest(
        Long lastReadChatId
) {
}
