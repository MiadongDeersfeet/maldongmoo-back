package com.maldongmu.api.chat.domain;

import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public enum ChatReactionType {
    CHECK,
    BEST,
    HEART,
    TEAR;

    private static final Set<String> CODES = Arrays.stream(values())
            .map(Enum::name)
            .collect(Collectors.toUnmodifiableSet());

    public static ChatReactionType fromCode(String code) {
        if (code == null || code.isBlank()) {
            throw new BusinessException(ErrorCode.CHAT_INVALID_REQUEST);
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        if (!CODES.contains(normalized)) {
            throw new BusinessException(ErrorCode.CHAT_INVALID_REQUEST);
        }
        return ChatReactionType.valueOf(normalized);
    }
}
