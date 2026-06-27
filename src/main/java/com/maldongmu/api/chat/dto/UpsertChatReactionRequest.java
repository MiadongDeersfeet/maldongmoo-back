package com.maldongmu.api.chat.dto;

import jakarta.validation.constraints.NotBlank;

public record UpsertChatReactionRequest(
        @NotBlank
        String reactionType
) {
}
