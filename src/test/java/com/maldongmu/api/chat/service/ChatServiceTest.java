package com.maldongmu.api.chat.service;

import com.maldongmu.api.chat.dto.ChatMessageResponse;
import com.maldongmu.api.chat.dto.ChatMessageRow;
import com.maldongmu.api.chat.dto.ChatReadCursorRow;
import com.maldongmu.api.chat.dto.MarkChatReadRequest;
import com.maldongmu.api.chat.dto.SendChatMessageRequest;
import com.maldongmu.api.chat.mapper.ChatMapper;
import com.maldongmu.api.chat.mapper.RoomChatReadMapper;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.domain.RoomMember;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import com.maldongmu.api.room.websocket.RoomEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    private static final Long ROOM_ID = 100L;
    private static final Long MEMBER_ID = 1L;
    private static final Long OTHER_MEMBER_ID = 2L;

    @Mock
    private ChatMapper chatMapper;

    @Mock
    private RoomChatReadMapper roomChatReadMapper;

    @Mock
    private RoomMapper roomMapper;

    @Mock
    private RoomMemberMapper roomMemberMapper;

    @Mock
    private RoomEventPublisher roomEventPublisher;

    @Mock
    private com.maldongmu.api.push.service.PushNotificationService pushNotificationService;

    @Mock
    private ChatReactionService chatReactionService;

    @InjectMocks
    private ChatService chatService;

    @Test
    void getChatMessagesRejectsNullRoomId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> chatService.getChatMessages(null, MEMBER_ID)
        );

        assertEquals(ErrorCode.CHAT_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void getChatMessagesRejectsNonMember() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(activeRoom());
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> chatService.getChatMessages(ROOM_ID, MEMBER_ID)
        );

        assertEquals(ErrorCode.ROOM_ACCESS_DENIED, exception.getErrorCode());
        verify(chatMapper, never()).findMessagesByRoomId(any());
    }

    @Test
    void getChatMessagesReturnsUnreadCountForOwnMessages() {
        stubRoomAccess();
        when(roomMemberMapper.countActiveMembersByRoomId(ROOM_ID)).thenReturn(2);
        ChatMessageRow ownMessage = sampleRow(MEMBER_ID, 10L);
        ChatMessageRow otherMessage = sampleRow(OTHER_MEMBER_ID, 11L);
        when(chatMapper.findMessagesByRoomId(ROOM_ID)).thenReturn(List.of(otherMessage, ownMessage));
        when(roomChatReadMapper.findActiveCursorsByRoomId(ROOM_ID)).thenReturn(List.of(
                new ChatReadCursorRow(OTHER_MEMBER_ID, 10L)
        ));

        List<ChatMessageResponse> result = chatService.getChatMessages(ROOM_ID, MEMBER_ID);

        assertEquals(2, result.size());
        assertNull(result.get(0).unreadCount());
        assertEquals(0, result.get(1).unreadCount());
    }

    @Test
    void getChatMessagesReturnsUnreadWhenOtherMemberHasNotRead() {
        stubRoomAccess();
        when(roomMemberMapper.countActiveMembersByRoomId(ROOM_ID)).thenReturn(2);
        ChatMessageRow ownMessage = sampleRow(MEMBER_ID, 10L);
        when(chatMapper.findMessagesByRoomId(ROOM_ID)).thenReturn(List.of(ownMessage));
        when(roomChatReadMapper.findActiveCursorsByRoomId(ROOM_ID)).thenReturn(Collections.emptyList());

        List<ChatMessageResponse> result = chatService.getChatMessages(ROOM_ID, MEMBER_ID);

        assertEquals(1, result.get(0).unreadCount());
    }

    @Test
    void getChatMessagesReturnsEmptyListWhenNullFromMapper() {
        stubRoomAccess();
        when(chatMapper.findMessagesByRoomId(ROOM_ID)).thenReturn(null);

        List<ChatMessageResponse> result = chatService.getChatMessages(ROOM_ID, MEMBER_ID);

        assertEquals(Collections.emptyList(), result);
    }

    @Test
    void sendChatMessageRejectsBlankText() {
        stubRoomAccess();

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> chatService.sendChatMessage(ROOM_ID, MEMBER_ID, new SendChatMessageRequest("   "))
        );

        assertEquals(ErrorCode.CHAT_INVALID_REQUEST, exception.getErrorCode());
        verify(chatMapper, never()).insertMessage(any());
    }

    @Test
    void sendChatMessageTrimsAndPersists() {
        stubRoomAccess();
        when(chatMapper.insertMessage(any())).thenAnswer(invocation -> {
            com.maldongmu.api.chat.domain.RoomChat chat = invocation.getArgument(0);
            chat.setChatId(10L);
            return 1;
        });
        ChatMessageRow saved = sampleRow(MEMBER_ID, 10L);
        when(chatMapper.findMessageById(10L)).thenReturn(saved);
        when(roomChatReadMapper.upsertLastRead(ROOM_ID, MEMBER_ID, 10L)).thenReturn(1);
        when(roomChatReadMapper.findActiveCursorsByRoomId(ROOM_ID)).thenReturn(Collections.emptyList());
        when(roomMemberMapper.countActiveMembersByRoomId(ROOM_ID)).thenReturn(2);

        ChatMessageResponse response = chatService.sendChatMessage(
                ROOM_ID,
                MEMBER_ID,
                new SendChatMessageRequest("  안녕하세요  ")
        );

        assertEquals("안녕하세요", response.messageText());
        assertEquals(1, response.unreadCount());
    }

    @Test
    void markChatAsReadUpsertsCursorAndPublishesEvent() {
        stubRoomAccess();
        when(roomChatReadMapper.findActiveChatRoomId(10L)).thenReturn(ROOM_ID);
        when(roomChatReadMapper.upsertLastRead(ROOM_ID, MEMBER_ID, 10L)).thenReturn(1);

        chatService.markChatAsRead(ROOM_ID, MEMBER_ID, new MarkChatReadRequest(10L));

        verify(roomEventPublisher).publishChatReadUpdated(ROOM_ID, MEMBER_ID);
    }

    private void stubRoomAccess() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(activeRoom());
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(activeMember());
        lenient().when(chatReactionService.attachReactions(anyList(), eq(ROOM_ID), eq(MEMBER_ID)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Room activeRoom() {
        Room room = new Room();
        room.setRoomId(ROOM_ID);
        room.setStatus("Y");
        return room;
    }

    private RoomMember activeMember() {
        RoomMember member = new RoomMember();
        member.setRoomId(ROOM_ID);
        member.setMemberId(MEMBER_ID);
        member.setRoomRole("MEMBER");
        member.setStatus("Y");
        return member;
    }

    private ChatMessageRow sampleRow(Long memberId, Long messageId) {
        return new ChatMessageRow(
                messageId,
                ROOM_ID,
                memberId,
                "테스트 사용자",
                "https://example.com/profile.png",
                "안녕하세요",
                LocalDateTime.of(2026, 6, 13, 8, 45, 0),
                "N",
                null
        );
    }
}
