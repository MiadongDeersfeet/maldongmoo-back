package com.maldongmu.api.chat.dto;

import java.util.List;

public record ChatReactionUpdateResponse(
        Long messageId,
        Long roomId,
        List<ChatReactionCountResponse> reactions,
        String myReactionType
) {
}
