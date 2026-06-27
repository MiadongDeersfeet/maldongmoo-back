package com.maldongmu.api.chat.service;

import com.maldongmu.api.chat.domain.RoomChat;
import com.maldongmu.api.chat.dto.ChatMessageResponse;
import com.maldongmu.api.chat.dto.ChatMessageRow;
import com.maldongmu.api.chat.dto.ChatReadCursorRow;
import com.maldongmu.api.chat.dto.MarkChatReadRequest;
import com.maldongmu.api.chat.dto.SendChatMessageRequest;
import com.maldongmu.api.chat.mapper.ChatMapper;
import com.maldongmu.api.chat.mapper.RoomChatReadMapper;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.push.service.PushNotificationService;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import com.maldongmu.api.room.websocket.RoomEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
public class ChatService {

    private static final String STATUS_ACTIVE = "Y";
    private static final int MAX_MESSAGE_LENGTH = 300;

    private final ChatMapper chatMapper;
    private final RoomChatReadMapper roomChatReadMapper;
    private final RoomMapper roomMapper;
    private final RoomMemberMapper roomMemberMapper;
    private final RoomEventPublisher roomEventPublisher;
    private final PushNotificationService pushNotificationService;
    private final ChatReactionService chatReactionService;

    public ChatService(
            ChatMapper chatMapper,
            RoomChatReadMapper roomChatReadMapper,
            RoomMapper roomMapper,
            RoomMemberMapper roomMemberMapper,
            @Lazy RoomEventPublisher roomEventPublisher,
            PushNotificationService pushNotificationService,
            ChatReactionService chatReactionService
    ) {
        this.chatMapper = chatMapper;
        this.roomChatReadMapper = roomChatReadMapper;
        this.roomMapper = roomMapper;
        this.roomMemberMapper = roomMemberMapper;
        this.roomEventPublisher = roomEventPublisher;
        this.pushNotificationService = pushNotificationService;
        this.chatReactionService = chatReactionService;
    }

    public List<ChatMessageResponse> getChatMessages(Long roomId, Long memberId) {
        if (roomId == null || memberId == null) {
            throw new BusinessException(ErrorCode.CHAT_INVALID_REQUEST);
        }

        validateRoomAndMemberAccess(roomId, memberId);

        List<ChatMessageRow> rows = chatMapper.findMessagesByRoomId(roomId);
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyList();
        }

        List<ChatReadCursorRow> cursors = roomChatReadMapper.findActiveCursorsByRoomId(roomId);
        final List<ChatReadCursorRow> readCursors =
                cursors == null ? Collections.emptyList() : cursors;

        List<ChatMessageResponse> enriched = rows.stream()
                .map(ChatMessageRow::toResponse)
                .map(message -> enrichWithUnreadCount(message, memberId, roomId, readCursors))
                .toList();

        return chatReactionService.attachReactions(enriched, roomId, memberId);
    }

    @Transactional
    public ChatMessageResponse sendChatMessage(Long roomId, Long memberId, SendChatMessageRequest request) {
        if (roomId == null || memberId == null) {
            throw new BusinessException(ErrorCode.CHAT_INVALID_REQUEST);
        }

        validateRoomAndMemberAccess(roomId, memberId);
        String messageText = validateMessageText(request);

        RoomChat roomChat = new RoomChat();
        roomChat.setRoomId(roomId);
        roomChat.setMemberId(memberId);
        roomChat.setChatContent(messageText);

        int inserted = chatMapper.insertMessage(roomChat);
        if (inserted == 0 || roomChat.getChatId() == null) {
            throw new BusinessException(ErrorCode.CHAT_CREATE_FAILED);
        }

        ChatMessageRow savedRow = chatMapper.findMessageById(roomChat.getChatId());
        if (savedRow == null) {
            throw new BusinessException(ErrorCode.CHAT_CREATE_FAILED);
        }

        upsertOwnReadCursor(roomId, memberId, roomChat.getChatId());

        ChatMessageResponse enriched = enrichWithUnreadCount(
                savedRow.toResponse(),
                memberId,
                roomId,
                roomChatReadMapper.findActiveCursorsByRoomId(roomId)
        );

        pushNotificationService.sendChatPush(
                roomId,
                memberId,
                enriched.memberName(),
                enriched.messageText()
        );

        return chatReactionService.attachReactions(List.of(enriched), roomId, memberId).getFirst();
    }

    @Transactional
    public void markChatAsRead(Long roomId, Long memberId, MarkChatReadRequest request) {
        if (roomId == null || memberId == null) {
            throw new BusinessException(ErrorCode.CHAT_INVALID_REQUEST);
        }
        if (request == null || request.lastReadChatId() == null) {
            throw new BusinessException(ErrorCode.CHAT_INVALID_REQUEST);
        }

        validateRoomAndMemberAccess(roomId, memberId);
        validateChatBelongsToRoom(roomId, request.lastReadChatId());

        int updated = roomChatReadMapper.upsertLastRead(roomId, memberId, request.lastReadChatId());
        if (updated == 0) {
            throw new BusinessException(ErrorCode.CHAT_READ_UPDATE_FAILED);
        }

        roomEventPublisher.publishChatReadUpdated(roomId, memberId);
    }

    /**
     * Validates that the member can access the room. Used by REST and STOMP layers.
     */
    public void assertRoomMemberAccess(Long roomId, Long memberId) {
        validateRoomAndMemberAccess(roomId, memberId);
    }

    private void upsertOwnReadCursor(Long roomId, Long memberId, Long chatId) {
        int updated = roomChatReadMapper.upsertLastRead(roomId, memberId, chatId);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.CHAT_READ_UPDATE_FAILED);
        }
    }

    private void validateChatBelongsToRoom(Long roomId, Long chatId) {
        Long chatRoomId = roomChatReadMapper.findActiveChatRoomId(chatId);
        if (chatRoomId == null || !roomId.equals(chatRoomId)) {
            throw new BusinessException(ErrorCode.CHAT_INVALID_REQUEST);
        }
    }

    private ChatMessageResponse enrichWithUnreadCount(
            ChatMessageResponse message,
            Long viewerMemberId,
            Long roomId,
            List<ChatReadCursorRow> cursors
    ) {
        if (message == null) {
            return null;
        }
        if (!viewerMemberId.equals(message.memberId())) {
            return copyWithUnreadCount(message, null);
        }

        List<ChatReadCursorRow> safeCursors = cursors == null ? Collections.emptyList() : cursors;
        int audienceSize = Math.max(0, roomMemberMapper.countActiveMembersByRoomId(roomId) - 1);
        int readCount = countReaders(message.messageId(), message.memberId(), safeCursors);
        int unreadCount = Math.max(0, audienceSize - readCount);
        return copyWithUnreadCount(message, unreadCount);
    }

    private static int countReaders(Long chatId, Long senderMemberId, List<ChatReadCursorRow> cursors) {
        return (int) cursors.stream()
                .filter(cursor -> cursor.memberId() != null && cursor.lastReadChatId() != null)
                .filter(cursor -> !cursor.memberId().equals(senderMemberId))
                .filter(cursor -> cursor.lastReadChatId() >= chatId)
                .count();
    }

    private static ChatMessageResponse copyWithUnreadCount(ChatMessageResponse message, Integer unreadCount) {
        return new ChatMessageResponse(
                message.messageId(),
                message.roomId(),
                message.memberId(),
                message.memberName(),
                message.profileImageUrl(),
                message.messageText(),
                message.createdAt(),
                message.isDeleted(),
                unreadCount,
                message.reactions(),
                message.myReactionType()
        );
    }

    private String validateMessageText(SendChatMessageRequest request) {
        if (request == null || request.messageText() == null) {
            throw new BusinessException(ErrorCode.CHAT_INVALID_REQUEST);
        }

        String messageText = request.messageText().trim();
        if (messageText.isEmpty()) {
            throw new BusinessException(ErrorCode.CHAT_INVALID_REQUEST);
        }
        if (messageText.length() > MAX_MESSAGE_LENGTH) {
            throw new BusinessException(ErrorCode.CHAT_INVALID_REQUEST);
        }

        return messageText;
    }

    private void validateRoomAndMemberAccess(Long roomId, Long memberId) {
        Room room = roomMapper.findById(roomId);
        if (room == null || !STATUS_ACTIVE.equals(room.getStatus()) || room.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.ROOM_NOT_FOUND);
        }

        if (roomMemberMapper.findActiveByRoomIdAndMemberId(roomId, memberId) == null) {
            throw new BusinessException(ErrorCode.ROOM_ACCESS_DENIED);
        }
    }
}
