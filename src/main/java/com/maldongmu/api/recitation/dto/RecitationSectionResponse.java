package com.maldongmu.api.recitation.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

/**
 * Recitation section within a room.
 */
public record RecitationSectionResponse(
        Long sectionId,
        Long roomId,
        String sectionTitle,
        String sectionRange,
        String sectionContent,
        Integer displayOrder,
        String isActive,
        Long createdBy,
        Long updatedBy,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime createdAt,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime updatedAt
) {
}
