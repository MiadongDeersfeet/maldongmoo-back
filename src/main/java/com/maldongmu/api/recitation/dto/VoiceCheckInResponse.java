package com.maldongmu.api.recitation.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Voice check-in registration result.
 */
public record VoiceCheckInResponse(
        Long checkInId,
        Long checkInDetailId,
        Long roomId,
        Long memberId,
        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate checkInDate,
        String certType,
        /**
         * Public static URL for MVP playback ({@code /uploads/voice/...}).
         * URL alone does not enforce auth; E-15 feed will limit exposure to active members.
         * Future: authenticated streaming via {@code /api/check-in-details/{checkInDetailId}/voice}.
         */
        String voiceFileUrl,
        String status,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime createdAt
) {
}
