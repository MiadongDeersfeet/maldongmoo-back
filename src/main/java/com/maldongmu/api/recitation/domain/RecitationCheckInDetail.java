package com.maldongmu.api.recitation.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * MyBatis result mapping model for {@code TB_RECITATION_CHECK_IN_DETAIL}.
 */
@Getter
@Setter
@NoArgsConstructor
public class RecitationCheckInDetail {

    private Long checkInDetailId;
    private Long checkInId;
    private String certType;
    private String voiceFileUrl;
    private Integer counterCount;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
