package com.maldongmu.api.chat.dto;

public record ChatReactionAggregateRow(
        Long chatId,
        String reactionType,
        int count
) {
}
