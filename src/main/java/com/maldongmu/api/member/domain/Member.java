package com.maldongmu.api.member.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * MyBatis result mapping model for {@code TB_MEMBER}.
 * Not a JPA entity.
 * <p>{@code memberId} is {@code null} before insert; MyBatis sets it from Oracle Identity after insert.
 */
@Getter
@Setter
@NoArgsConstructor
public class Member {

    private Long memberId;
    private String kakaoId;
    private String memberName;
    private String profileImageUrl;
    private String role;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
