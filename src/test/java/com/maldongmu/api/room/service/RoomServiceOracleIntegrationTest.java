package com.maldongmu.api.room.service;

import com.maldongmu.api.member.domain.Member;
import com.maldongmu.api.member.mapper.MemberMapper;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.domain.RoomInvite;
import com.maldongmu.api.room.domain.RoomMember;
import com.maldongmu.api.room.dto.CreateRoomCommand;
import com.maldongmu.api.room.dto.CreateRoomResult;
import com.maldongmu.api.room.mapper.RoomInviteMapper;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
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
 * Opt-in Oracle integration test for {@link RoomService#createRoom(CreateRoomCommand)}.
 */
@SpringBootTest
@ActiveProfiles("local")
@Transactional
@EnabledIfEnvironmentVariable(named = "RUN_ORACLE_INTEGRATION_TESTS", matches = "true")
class RoomServiceOracleIntegrationTest {

    private static final String TEST_MEMBER_NAME = "integration-test-room-service-leader";

    @Autowired
    private MemberMapper memberMapper;

    @Autowired
    private RoomService roomService;

    @Autowired
    private RoomMapper roomMapper;

    @Autowired
    private RoomMemberMapper roomMemberMapper;

    @Autowired
    private RoomInviteMapper roomInviteMapper;

    @Test
    void createRoomPersistsRoomMemberAndInviteInOneTransaction() {
        Member leader = insertTemporaryMember();
        String roomName = buildTemporaryRoomName();

        CreateRoomResult result = roomService.createRoom(
                new CreateRoomCommand(leader.getMemberId(), roomName, 10)
        );

        assertNotNull(result.roomId());
        assertEquals(roomName, result.roomName());
        assertEquals(leader.getMemberId(), result.leaderId());
        assertEquals(10, result.memberLimit());
        assertNotNull(result.inviteCode());
        assertEquals(8, result.inviteCode().length());

        Room room = roomMapper.findById(result.roomId());
        assertNotNull(room);
        assertEquals("Y", room.getStatus());
        assertEquals(roomName, room.getRoomName());
        assertEquals(leader.getMemberId(), room.getLeaderId());
        assertEquals(10, room.getMemberLimit());

        RoomMember roomMember = roomMemberMapper.findActiveByRoomIdAndMemberId(result.roomId(), leader.getMemberId());
        assertNotNull(roomMember);
        assertEquals("LEADER", roomMember.getRoomRole());
        assertEquals("Y", roomMember.getStatus());
        assertNotNull(roomMember.getJoinedAt());
        assertNull(roomMember.getLeftAt());

        RoomInvite roomInvite = roomInviteMapper.findActiveByInviteCode(result.inviteCode());
        assertNotNull(roomInvite);
        assertEquals(result.roomId(), roomInvite.getRoomId());
        assertEquals(leader.getMemberId(), roomInvite.getCreatedBy());
        assertEquals(0, roomInvite.getUseCount());
        assertEquals("Y", roomInvite.getStatus());
        assertNotNull(roomInvite.getCreatedAt());
        assertNull(roomInvite.getUpdatedAt());
        assertNull(roomInvite.getDeletedAt());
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

    private static String buildTemporaryKakaoId() {
        String kakaoId = "itest-rs-" + UUID.randomUUID().toString().replace("-", "");
        if (kakaoId.length() > 100) {
            throw new IllegalStateException("Temporary KAKAO_ID exceeds 100 characters");
        }
        return kakaoId;
    }

    private static String buildTemporaryRoomName() {
        String roomName = "itest-rs-room-" + UUID.randomUUID().toString().replace("-", "");
        if (roomName.length() > 100) {
            throw new IllegalStateException("Temporary ROOM_NAME exceeds 100 characters");
        }
        return roomName;
    }
}
