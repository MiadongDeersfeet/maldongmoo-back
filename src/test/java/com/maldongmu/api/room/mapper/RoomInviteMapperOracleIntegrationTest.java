package com.maldongmu.api.room.mapper;

import com.maldongmu.api.member.domain.Member;
import com.maldongmu.api.member.mapper.MemberMapper;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.domain.RoomInvite;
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
 * Opt-in Oracle integration test for {@link RoomInviteMapper}.
 * Runs only when {@code RUN_ORACLE_INTEGRATION_TESTS=true} and local Oracle env vars are set.
 */
@SpringBootTest
@ActiveProfiles("local")
@Transactional
@EnabledIfEnvironmentVariable(named = "RUN_ORACLE_INTEGRATION_TESTS", matches = "true")
class RoomInviteMapperOracleIntegrationTest {

    private static final String TEST_MEMBER_NAME = "integration-test-room-invite-creator";

    @Autowired
    private MemberMapper memberMapper;

    @Autowired
    private RoomMapper roomMapper;

    @Autowired
    private RoomInviteMapper roomInviteMapper;

    @Test
    void insertReturnsGeneratedKeyAndFindMethodsReflectDbDefaults() {
        Member creator = insertTemporaryMember();
        Room room = insertTemporaryRoom(creator.getMemberId());
        String inviteCode = buildTemporaryInviteCode();

        RoomInvite roomInvite = new RoomInvite();
        roomInvite.setRoomId(room.getRoomId());
        roomInvite.setInviteCode(inviteCode);
        roomInvite.setCreatedBy(creator.getMemberId());

        assertNull(roomInvite.getInviteId());

        int affectedRows = roomInviteMapper.insert(roomInvite);

        assertEquals(1, affectedRows);
        assertNotNull(roomInvite.getInviteId());

        RoomInvite reloaded = roomInviteMapper.findById(roomInvite.getInviteId());

        assertNotNull(reloaded);
        assertEquals(roomInvite.getInviteId(), reloaded.getInviteId());
        assertEquals(room.getRoomId(), reloaded.getRoomId());
        assertEquals(inviteCode, reloaded.getInviteCode());
        assertEquals(creator.getMemberId(), reloaded.getCreatedBy());
        assertEquals(0, reloaded.getUseCount());
        assertEquals("Y", reloaded.getStatus());
        assertNotNull(reloaded.getCreatedAt());
        assertNull(reloaded.getUpdatedAt());
        assertNull(reloaded.getDeletedAt());

        RoomInvite byCode = roomInviteMapper.findActiveByInviteCode(inviteCode);

        assertNotNull(byCode);
        assertEquals(roomInvite.getInviteId(), byCode.getInviteId());

        RoomInvite byRoomId = roomInviteMapper.findActiveByRoomId(room.getRoomId());

        assertNotNull(byRoomId);
        assertEquals(roomInvite.getInviteId(), byRoomId.getInviteId());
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
        String kakaoId = "itest-ri-" + UUID.randomUUID().toString().replace("-", "");
        if (kakaoId.length() > 100) {
            throw new IllegalStateException("Temporary KAKAO_ID exceeds 100 characters");
        }
        return kakaoId;
    }

    private static String buildTemporaryRoomName() {
        String roomName = "itest-ri-room-" + UUID.randomUUID().toString().replace("-", "");
        if (roomName.length() > 100) {
            throw new IllegalStateException("Temporary ROOM_NAME exceeds 100 characters");
        }
        return roomName;
    }

    private static String buildTemporaryInviteCode() {
        String inviteCode = "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 19);
        if (inviteCode.length() > 20) {
            throw new IllegalStateException("Temporary INVITE_CODE exceeds 20 characters");
        }
        return inviteCode;
    }
}
