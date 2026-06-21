package com.maldongmu.api.recitation.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Check-in feed card for a room on a given date.
 * <p>{@code voiceFileUrl} inside {@code details} is returned only to callers who pass
 * active-member access checks in this feed API (E-15). Static {@code /uploads/**} URLs
 * remain publicly reachable if known; see {@code UploadResourceConfig}.
 */
public record CheckInFeedResponse(
        Long checkInId,
        Long roomId,
        Long memberId,
        String memberName,
        String profileImageUrl,
        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate checkInDate,
        String status,
        List<CheckInDetailResponse> details,
        Integer amenCount,
        Boolean amenedByMe,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime createdAt
) {
}
