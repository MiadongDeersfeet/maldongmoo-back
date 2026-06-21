package com.maldongmu.api.recitation.dto;

/**
 * Request body for {@code PUT /api/rooms/{roomId}/sections/{sectionId}}.
 */
public record UpdateRecitationSectionRequest(
        String sectionTitle,
        String sectionRange,
        String sectionContent,
        String isActive,
        Integer displayOrder
) {
}
