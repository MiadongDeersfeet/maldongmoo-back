package com.maldongmu.api.room.mapper;

import com.maldongmu.api.member.domain.Member;
import com.maldongmu.api.member.mapper.MemberMapper;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.domain.RoomMember;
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
 * Opt-in Oracle integration test for {@link RoomMemberMapper}.
 * Runs only when {@code RUN_ORACLE_INTEGRATION_TESTS=true} and local Oracle env vars are set.
 */
@SpringBootTest
@ActiveProfiles("local")
@Transactional
@EnabledIfEnvironmentVariable(named = "RUN_ORACLE_INTEGRATION_TESTS", matches = "true")
class RoomMemberMapperOracleIntegrationTest {

    private static final String TEST_MEMBER_NAME = "integration-test-room-member-leader";
    private static final String TEST_ROOM_ROLE = "LEADER";

    @Autowired
    private MemberMapper memberMapper;

    @Autowired
    private RoomMapper roomMapper;

    @Autowired
    private RoomMemberMapper roomMemberMapper;

    @Test
    void insertReturnsGeneratedKeyAndFindByIdReflectsDbDefaults() {
        Member leader = insertTemporaryMember();
        Room room = insertTemporaryRoom(leader.getMemberId());

        RoomMember roomMember = new RoomMember();
        roomMember.setRoomId(room.getRoomId());
        roomMember.setMemberId(leader.getMemberId());
        roomMember.setRoomRole(TEST_ROOM_ROLE);

        assertNull(roomMember.getRoomMemberId());

        int affectedRows = roomMemberMapper.insert(roomMember);

        assertEquals(1, affectedRows);
        assertNotNull(roomMember.getRoomMemberId());

        RoomMember reloaded = roomMemberMapper.findById(roomMember.getRoomMemberId());

        assertNotNull(reloaded);
        assertEquals(roomMember.getRoomMemberId(), reloaded.getRoomMemberId());
        assertEquals(room.getRoomId(), reloaded.getRoomId());
        assertEquals(leader.getMemberId(), reloaded.getMemberId());
        assertEquals(TEST_ROOM_ROLE, reloaded.getRoomRole());
        assertEquals("Y", reloaded.getStatus());
        assertNotNull(reloaded.getJoinedAt());
        assertNotNull(reloaded.getCreatedAt());
        assertNull(reloaded.getLeftAt());
        assertNull(reloaded.getUpdatedAt());
        assertNull(reloaded.getDeletedAt());

        RoomMember active = roomMemberMapper.findActiveByRoomIdAndMemberId(room.getRoomId(), leader.getMemberId());

        assertNotNull(active);
        assertEquals(roomMember.getRoomMemberId(), active.getRoomMemberId());
    }

    private Member insertTemporaryMember() {
        Member member = new Member();
        member.setKakaoId(buildTemporaryKakaoId());
        member.setMemberName(TEST_MEMBER_NAME);
        member.setProfileImageUrl(null);

        int affectedRows = memberMapper.insert(member);
        assertEquals(1, affectedRows);
        assertNotNull(member.getMemberId());
        return member;
    }

    private Room insertTemporaryRoom(Long leaderId) {
        Room room = new Room();
        room.setRoomName(buildTemporaryRoomName());
        room.setLeaderId(leaderId);
        room.setMemberLimit(10);

        int affectedRows = roomMapper.insert(room);
        assertEquals(1, affectedRows);
        assertNotNull(room.getRoomId());
        return room;
    }

    private static String buildTemporaryKakaoId() {
        String kakaoId = "itest-rm-" + UUID.randomUUID().toString().replace("-", "");
        if (kakaoId.length() > 100) {
            throw new IllegalStateException("Temporary KAKAO_ID exceeds 100 characters");
        }
        return kakaoId;
    }

    private static String buildTemporaryRoomName() {
        String roomName = "itest-rm-room-" + UUID.randomUUID().toString().replace("-", "");
        if (roomName.length() > 100) {
            throw new IllegalStateException("Temporary ROOM_NAME exceeds 100 characters");
        }
        return roomName;
    }
}
