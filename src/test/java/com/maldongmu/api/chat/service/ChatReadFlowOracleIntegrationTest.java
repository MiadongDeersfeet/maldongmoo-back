package com.maldongmu.api.chat.service;

import com.maldongmu.api.chat.dto.ChatMessageResponse;
import com.maldongmu.api.chat.dto.MarkChatReadRequest;
import com.maldongmu.api.chat.dto.SendChatMessageRequest;
import com.maldongmu.api.chat.mapper.RoomChatReadMapper;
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
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * End-to-end unread-count flow against local Oracle (requires TB_ROOM_CHAT_READ DDL).
 * Run: set RUN_ORACLE_INTEGRATION_TESTS=true && gradlew test --tests ChatReadFlowOracleIntegrationTest
 */
@SpringBootTest
@ActiveProfiles("local")
@Transactional
@EnabledIfEnvironmentVariable(named = "RUN_ORACLE_INTEGRATION_TESTS", matches = "true")
class ChatReadFlowOracleIntegrationTest {

    @Autowired
    private ChatService chatService;

    @Autowired
    private RoomChatReadMapper roomChatReadMapper;

    @Autowired
    private MemberMapper memberMapper;

    @Autowired
    private RoomMapper roomMapper;

    @Autowired
    private RoomMemberMapper roomMemberMapper;

    @Test
    void unreadCountDecreasesWhenAnotherMemberMarksRead() {
        Member sender = insertMember("sender");
        Member reader = insertMember("reader");
        Room room = insertRoom(sender.getMemberId());
        joinRoom(room.getRoomId(), sender.getMemberId(), "LEADER");
        joinRoom(room.getRoomId(), reader.getMemberId(), "MEMBER");

        ChatMessageResponse sent = chatService.sendChatMessage(
                room.getRoomId(),
                sender.getMemberId(),
                new SendChatMessageRequest("unread-count integration test")
        );
        assertNotNull(sent.messageId());
        assertEquals(1, sent.unreadCount());

        List<ChatMessageResponse> beforeRead = chatService.getChatMessages(room.getRoomId(), sender.getMemberId());
        ChatMessageResponse senderViewBefore = findMessage(beforeRead, sent.messageId());
        assertEquals(1, senderViewBefore.unreadCount());

        chatService.markChatAsRead(
                room.getRoomId(),
                reader.getMemberId(),
                new MarkChatReadRequest(sent.messageId())
        );

        List<ChatMessageResponse> afterRead = chatService.getChatMessages(room.getRoomId(), sender.getMemberId());
        ChatMessageResponse senderViewAfter = findMessage(afterRead, sent.messageId());
        assertEquals(0, senderViewAfter.unreadCount());

        List<ChatMessageResponse> readerView = chatService.getChatMessages(room.getRoomId(), reader.getMemberId());
        ChatMessageResponse othersMessage = findMessage(readerView, sent.messageId());
        assertNull(othersMessage.unreadCount());
    }

    @Test
    void tableExistsAndUpsertWorks() {
        Member member = insertMember("read-cursor");
        Room room = insertRoom(member.getMemberId());
        joinRoom(room.getRoomId(), member.getMemberId(), "LEADER");

        ChatMessageResponse sent = chatService.sendChatMessage(
                room.getRoomId(),
                member.getMemberId(),
                new SendChatMessageRequest("cursor test")
        );

        assertEquals(1, roomChatReadMapper.upsertLastRead(room.getRoomId(), member.getMemberId(), sent.messageId()));
        assertNotNull(roomChatReadMapper.findActiveCursorsByRoomId(room.getRoomId()));
    }

    private static ChatMessageResponse findMessage(List<ChatMessageResponse> messages, Long messageId) {
        return messages.stream()
                .filter(message -> messageId.equals(message.messageId()))
                .findFirst()
                .orElseThrow();
    }

    private Member insertMember(String label) {
        Member member = new Member();
        member.setKakaoId("itest-read-" + label + "-" + UUID.randomUUID().toString().replace("-", ""));
        member.setMemberName("integration-" + label);
        member.setProfileImageUrl(null);
        assertEquals(1, memberMapper.insert(member));
        assertNotNull(member.getMemberId());
        return member;
    }

    private Room insertRoom(Long leaderId) {
        Room room = new Room();
        room.setRoomName("itest-read-room-" + UUID.randomUUID().toString().replace("-", ""));
        room.setLeaderId(leaderId);
        room.setMemberLimit(10);
        assertEquals(1, roomMapper.insert(room));
        assertNotNull(room.getRoomId());
        return room;
    }

    private void joinRoom(Long roomId, Long memberId, String role) {
        RoomMember roomMember = new RoomMember();
        roomMember.setRoomId(roomId);
        roomMember.setMemberId(memberId);
        roomMember.setRoomRole(role);
        assertEquals(1, roomMemberMapper.insert(roomMember));
    }
}
