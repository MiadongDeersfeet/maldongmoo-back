package com.maldongmu.api.recitation.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * MyBatis result mapping model for {@code TB_RECITATION_AMEN}.
 */
@Getter
@Setter
@NoArgsConstructor
public class RecitationAmen {

    private Long amenId;
    private Long checkInId;
    private Long memberId;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
