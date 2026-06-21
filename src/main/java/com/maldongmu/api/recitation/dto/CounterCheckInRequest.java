package com.maldongmu.api.recitation.dto;

/**
 * Request body for {@code POST /api/rooms/{roomId}/check-ins/counter}.
 */
public record CounterCheckInRequest(
        Integer counterCount
) {
}
