package com.maldongmu.api.member.mapper;

import com.maldongmu.api.member.domain.Member;

/**
 * MyBatis mapper for {@code TB_MEMBER}.
 */
public interface MemberMapper {

    /**
     * Finds a member by Kakao unique identifier.
     *
     * @param kakaoId Kakao user id (must not be null)
     * @return matching member, or {@code null} if none exists
     */
    Member findByKakaoId(String kakaoId);

    /**
     * Finds a member by primary key.
     *
     * @param memberId member id
     * @return matching member, or {@code null} if none exists
     */
    Member findById(Long memberId);

    /**
     * Inserts a new member. Only {@code kakaoId}, {@code memberName}, and {@code profileImageUrl} are written.
     * {@code memberId} is populated from Oracle Identity after insert.
     *
     * @param member member to insert ({@code memberId} must be {@code null})
     * @return number of affected rows (expected {@code 1})
     */
    int insert(Member member);
}
