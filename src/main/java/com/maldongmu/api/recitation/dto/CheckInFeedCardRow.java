package com.maldongmu.api.recitation.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Check-in feed card row from {@code findFeedByRoomIdAndDate} before details are loaded.
 */
public record CheckInFeedCardRow(
        Long checkInId,
        Long roomId,
        Long memberId,
        String memberName,
        String profileImageUrl,
        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate checkInDate,
        String status,
        Integer amenCount,
        Boolean amenedByMe,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime createdAt
) {
}
