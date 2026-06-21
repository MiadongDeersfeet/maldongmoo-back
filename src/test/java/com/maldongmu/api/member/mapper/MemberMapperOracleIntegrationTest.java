package com.maldongmu.api.member.mapper;

import com.maldongmu.api.member.domain.Member;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Opt-in Oracle integration test for {@link MemberMapper}.
 * Runs only when {@code RUN_ORACLE_INTEGRATION_TESTS=true} and local Oracle env vars are set.
 */
@SpringBootTest
@ActiveProfiles("local")
@Transactional
@EnabledIfEnvironmentVariable(named = "RUN_ORACLE_INTEGRATION_TESTS", matches = "true")
class MemberMapperOracleIntegrationTest {

    private static final String TEST_MEMBER_NAME = "integration-test-member";

    @Autowired
    private MemberMapper memberMapper;

    @Test
    void insertReturnsGeneratedKeyAndFindByKakaoIdReflectsDbDefaults() {
        String kakaoId = buildTemporaryKakaoId();

        Member member = new Member();
        member.setKakaoId(kakaoId);
        member.setMemberName(TEST_MEMBER_NAME);
        member.setProfileImageUrl(null);

        assertNull(member.getMemberId());

        int affectedRows = memberMapper.insert(member);

        assertEquals(1, affectedRows);
        assertNotNull(member.getMemberId());

        Member reloaded = memberMapper.findByKakaoId(kakaoId);

        assertNotNull(reloaded);
        assertEquals(member.getMemberId(), reloaded.getMemberId());
        assertEquals(kakaoId, reloaded.getKakaoId());
        assertEquals(TEST_MEMBER_NAME, reloaded.getMemberName());
        assertNull(reloaded.getProfileImageUrl());
        assertEquals("MEMBER", reloaded.getRole());
        assertEquals("Y", reloaded.getStatus());
        assertNotNull(reloaded.getCreatedAt());
    }

    private static String buildTemporaryKakaoId() {
        String kakaoId = "itest-" + UUID.randomUUID().toString().replace("-", "");
        if (kakaoId.length() > 100) {
            throw new IllegalStateException("Temporary KAKAO_ID exceeds 100 characters");
        }
        return kakaoId;
    }
}
