package com.maldongmu.api.recitation.dto;

/**
 * Request body for {@code POST /api/rooms/{roomId}/sections}.
 */
public record CreateRecitationSectionRequest(
        String sectionTitle,
        String sectionRange,
        String sectionContent,
        Integer displayOrder
) {
}
