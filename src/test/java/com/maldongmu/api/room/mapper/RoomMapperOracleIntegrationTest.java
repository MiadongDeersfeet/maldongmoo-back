package com.maldongmu.api.room.mapper;

import com.maldongmu.api.member.domain.Member;
import com.maldongmu.api.member.mapper.MemberMapper;
import com.maldongmu.api.room.domain.Room;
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
 * Opt-in Oracle integration test for {@link RoomMapper}.
 * Runs only when {@code RUN_ORACLE_INTEGRATION_TESTS=true} and local Oracle env vars are set.
 */
@SpringBootTest
@ActiveProfiles("local")
@Transactional
@EnabledIfEnvironmentVariable(named = "RUN_ORACLE_INTEGRATION_TESTS", matches = "true")
class RoomMapperOracleIntegrationTest {

    private static final String TEST_MEMBER_NAME = "integration-test-room-leader";

    @Autowired
    private MemberMapper memberMapper;

    @Autowired
    private RoomMapper roomMapper;

    @Test
    void insertReturnsGeneratedKeyAndFindByIdReflectsDbDefaults() {
        Member leader = insertTemporaryLeader();
        String roomName = buildTemporaryRoomName();

        Room room = new Room();
        room.setRoomName(roomName);
        room.setLeaderId(leader.getMemberId());
        room.setMemberLimit(10);

        assertNull(room.getRoomId());

        int affectedRows = roomMapper.insert(room);

        assertEquals(1, affectedRows);
        assertNotNull(room.getRoomId());

        Room reloaded = roomMapper.findById(room.getRoomId());

        assertNotNull(reloaded);
        assertEquals(room.getRoomId(), reloaded.getRoomId());
        assertEquals(roomName, reloaded.getRoomName());
        assertEquals(leader.getMemberId(), reloaded.getLeaderId());
        assertEquals(10, reloaded.getMemberLimit());
        assertEquals("Y", reloaded.getStatus());
        assertNotNull(reloaded.getCreatedAt());
        assertNull(reloaded.getUpdatedAt());
        assertNull(reloaded.getDeletedAt());
    }

    private Member insertTemporaryLeader() {
        Member member = new Member();
        member.setKakaoId(buildTemporaryKakaoId());
        member.setMemberName(TEST_MEMBER_NAME);
        member.setProfileImageUrl(null);

        int affectedRows = memberMapper.insert(member);
        assertEquals(1, affectedRows);
        assertNotNull(member.getMemberId());
        return member;
    }

    private static String buildTemporaryKakaoId() {
        String kakaoId = "itest-room-" + UUID.randomUUID().toString().replace("-", "");
        if (kakaoId.length() > 100) {
            throw new IllegalStateException("Temporary KAKAO_ID exceeds 100 characters");
        }
        return kakaoId;
    }

    private static String buildTemporaryRoomName() {
        String roomName = "itest-room-" + UUID.randomUUID().toString().replace("-", "");
        if (roomName.length() > 100) {
            throw new IllegalStateException("Temporary ROOM_NAME exceeds 100 characters");
        }
        return roomName;
    }
}
