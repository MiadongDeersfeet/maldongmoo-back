package com.maldongmu.api.recitation.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Counter check-in registration result.
 */
public record CounterCheckInResponse(
        Long checkInId,
        Long checkInDetailId,
        Long roomId,
        Long memberId,
        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate checkInDate,
        String certType,
        Integer counterCount,
        String status,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime createdAt
) {
}
