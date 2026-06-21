package com.maldongmu.api.recitation.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * MyBatis result mapping model for {@code TB_RECITATION_SECTION}.
 */
@Getter
@Setter
@NoArgsConstructor
public class RecitationSection {

    private Long sectionId;
    private Long roomId;
    private String sectionTitle;
    private String sectionRange;
    private String sectionContent;
    private Integer displayOrder;
    private String isActive;
    private String status;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
