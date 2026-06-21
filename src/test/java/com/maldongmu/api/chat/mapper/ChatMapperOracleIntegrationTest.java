package com.maldongmu.api.chat.mapper;

import com.maldongmu.api.chat.domain.RoomChat;
import com.maldongmu.api.chat.dto.ChatMessageResponse;
import com.maldongmu.api.member.domain.Member;
import com.maldongmu.api.member.mapper.MemberMapper;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.domain.RoomMember;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("local")
@Transactional
@EnabledIfEnvironmentVariable(named = "RUN_ORACLE_INTEGRATION_TESTS", matches = "true")
class ChatMapperOracleIntegrationTest {

    @Autowired
    private MemberMapper memberMapper;

    @Autowired
    private RoomMapper roomMapper;

    @Autowired
    private RoomMemberMapper roomMemberMapper;

    @Autowired
    private ChatMapper chatMapper;

    @Test
    void insertMessageAndFindMessagesByRoomId() {
        Member member = insertTemporaryMember();
        Room room = insertTemporaryRoom(member.getMemberId());
        insertRoomMember(room.getRoomId(), member.getMemberId());

        RoomChat roomChat = new RoomChat();
        roomChat.setRoomId(room.getRoomId());
        roomChat.setMemberId(member.getMemberId());
        roomChat.setChatContent("integration chat message");

        assertEquals(1, chatMapper.insertMessage(roomChat));
        assertNotNull(roomChat.getChatId());

        ChatMessageResponse saved = chatMapper.findMessageById(roomChat.getChatId());
        assertNotNull(saved);
        assertEquals(roomChat.getChatId(), saved.messageId());
        assertEquals(room.getRoomId(), saved.roomId());
        assertEquals(member.getMemberId(), saved.memberId());
        assertEquals("integration chat message", saved.messageText());
        assertEquals("N", saved.isDeleted());

        List<ChatMessageResponse> messages = chatMapper.findMessagesByRoomId(room.getRoomId());
        assertTrue(messages.stream().anyMatch(message -> roomChat.getChatId().equals(message.messageId())));
    }

    private Member insertTemporaryMember() {
        Member member = new Member();
        member.setKakaoId("itest-chat-" + UUID.randomUUID().toString().replace("-", ""));
        member.setMemberName("integration-test-chat-member");
        member.setProfileImageUrl(null);
        assertEquals(1, memberMapper.insert(member));
        assertNotNull(member.getMemberId());
        return member;
    }

    private Room insertTemporaryRoom(Long leaderId) {
        Room room = new Room();
        room.setRoomName("itest-chat-room-" + UUID.randomUUID().toString().replace("-", ""));
        room.setLeaderId(leaderId);
        room.setMemberLimit(10);
        assertEquals(1, roomMapper.insert(room));
        assertNotNull(room.getRoomId());
        return room;
    }

    private void insertRoomMember(Long roomId, Long memberId) {
        RoomMember roomMember = new RoomMember();
        roomMember.setRoomId(roomId);
        roomMember.setMemberId(memberId);
        roomMember.setRoomRole("LEADER");
        assertEquals(1, roomMemberMapper.insert(roomMember));
    }
}
