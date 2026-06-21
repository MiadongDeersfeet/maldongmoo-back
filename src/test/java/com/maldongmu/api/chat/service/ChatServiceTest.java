package com.maldongmu.api.chat.service;

import com.maldongmu.api.chat.dto.ChatMessageResponse;
import com.maldongmu.api.chat.dto.SendChatMessageRequest;
import com.maldongmu.api.chat.mapper.ChatMapper;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.domain.RoomMember;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    private static final Long ROOM_ID = 100L;
    private static final Long MEMBER_ID = 1L;

    @Mock
    private ChatMapper chatMapper;

    @Mock
    private RoomMapper roomMapper;

    @Mock
    private RoomMemberMapper roomMemberMapper;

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
    void getChatMessagesReturnsActiveMessages() {
        stubRoomAccess();
        ChatMessageResponse message = sampleMessage();
        when(chatMapper.findMessagesByRoomId(ROOM_ID)).thenReturn(List.of(message));

        List<ChatMessageResponse> result = chatService.getChatMessages(ROOM_ID, MEMBER_ID);

        assertEquals(1, result.size());
        assertEquals(message.messageId(), result.get(0).messageId());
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
    void sendChatMessageRejectsTooLongText() {
        stubRoomAccess();
        String tooLong = "a".repeat(301);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> chatService.sendChatMessage(ROOM_ID, MEMBER_ID, new SendChatMessageRequest(tooLong))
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
        ChatMessageResponse saved = sampleMessage();
        when(chatMapper.findMessageById(10L)).thenReturn(saved);

        ChatMessageResponse response = chatService.sendChatMessage(
                ROOM_ID,
                MEMBER_ID,
                new SendChatMessageRequest("  안녕하세요  ")
        );

        ArgumentCaptor<com.maldongmu.api.chat.domain.RoomChat> captor =
                ArgumentCaptor.forClass(com.maldongmu.api.chat.domain.RoomChat.class);
        verify(chatMapper).insertMessage(captor.capture());
        assertEquals("안녕하세요", captor.getValue().getChatContent());
        assertEquals(ROOM_ID, captor.getValue().getRoomId());
        assertEquals(MEMBER_ID, captor.getValue().getMemberId());
        assertEquals(saved.messageId(), response.messageId());
    }

    @Test
    void sendChatMessageRejectsInactiveRoom() {
        Room inactiveRoom = activeRoom();
        inactiveRoom.setStatus("N");
        when(roomMapper.findById(ROOM_ID)).thenReturn(inactiveRoom);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> chatService.sendChatMessage(ROOM_ID, MEMBER_ID, new SendChatMessageRequest("hello"))
        );

        assertEquals(ErrorCode.ROOM_NOT_FOUND, exception.getErrorCode());
    }

    private void stubRoomAccess() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(activeRoom());
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(activeMember());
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

    private ChatMessageResponse sampleMessage() {
        return new ChatMessageResponse(
                10L,
                ROOM_ID,
                MEMBER_ID,
                "테스트 사용자",
                "https://example.com/profile.png",
                "안녕하세요",
                LocalDateTime.of(2026, 6, 13, 8, 45, 0),
                "N"
        );
    }
}
