package com.maldongmu.api.recitation.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.util.List;

/**
 * Today's recitation check-in status for the logged-in member within a room.
 */
public record TodayCheckInResponse(
        Boolean checkedIn,
        Long checkInId,
        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate checkInDate,
        String status,
        List<CheckInDetailResponse> details
) {
}
