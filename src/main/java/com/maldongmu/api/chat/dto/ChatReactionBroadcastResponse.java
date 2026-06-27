package com.maldongmu.api.chat.dto;

import java.util.List;

public record ChatReactionBroadcastResponse(
        Long messageId,
        Long roomId,
        List<ChatReactionCountResponse> reactions
) {
}
