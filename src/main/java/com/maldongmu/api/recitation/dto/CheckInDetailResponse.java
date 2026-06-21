package com.maldongmu.api.recitation.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

/**
 * Active check-in detail within today's recitation check-in.
 * <p>{@code voiceFileUrl} uses MVP public static serving ({@code /uploads/voice/...}).
 * E-15 room feed must return it only to active room members; secure streaming API is deferred.
 */
public record CheckInDetailResponse(
        Long checkInDetailId,
        String certType,
        String voiceFileUrl,
        Integer counterCount,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime createdAt
) {
}
