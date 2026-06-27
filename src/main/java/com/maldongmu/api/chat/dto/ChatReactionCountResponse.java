package com.maldongmu.api.chat.dto;

public record ChatReactionCountResponse(
        String reactionType,
        int count
) {
}
