package com.maldongmu.api.global.support;

import com.maldongmu.api.recitation.dto.CheckInDetailResponse;

import java.util.Collections;
import java.util.List;

public final class ApiDateTimeMapper {

    private ApiDateTimeMapper() {
    }

    public static CheckInDetailResponse toDisplay(CheckInDetailResponse detail) {
        if (detail == null) {
            return null;
        }
        return new CheckInDetailResponse(
                detail.checkInDetailId(),
                detail.certType(),
                detail.voiceFileUrl(),
                detail.counterCount(),
                AppDateTimeSupport.toDisplayDateTime(detail.createdAt())
        );
    }

    public static List<CheckInDetailResponse> toDisplayDetails(List<CheckInDetailResponse> details) {
        if (details == null || details.isEmpty()) {
            return Collections.emptyList();
        }
        return details.stream()
                .map(ApiDateTimeMapper::toDisplay)
                .toList();
    }
}
