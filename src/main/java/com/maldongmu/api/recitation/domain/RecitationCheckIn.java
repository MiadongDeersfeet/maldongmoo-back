package com.maldongmu.api.recitation.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * MyBatis result mapping model for {@code TB_RECITATION_CHECK_IN}.
 */
@Getter
@Setter
@NoArgsConstructor
public class RecitationCheckIn {

    private Long checkInId;
    private Long roomId;
    private Long memberId;
    private LocalDate checkInDate;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
