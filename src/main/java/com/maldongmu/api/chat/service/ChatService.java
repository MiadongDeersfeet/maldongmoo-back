package com.maldongmu.api.chat.service;

import com.maldongmu.api.chat.domain.RoomChat;
import com.maldongmu.api.chat.dto.ChatMessageResponse;
import com.maldongmu.api.chat.dto.SendChatMessageRequest;
import com.maldongmu.api.chat.mapper.ChatMapper;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatService {

    private static final String STATUS_ACTIVE = "Y";
    private static final int MAX_MESSAGE_LENGTH = 300;

    private final ChatMapper chatMapper;
    private final RoomMapper roomMapper;
    private final RoomMemberMapper roomMemberMapper;

    public List<ChatMessageResponse> getChatMessages(Long roomId, Long memberId) {
        if (roomId == null || memberId == null) {
            throw new BusinessException(ErrorCode.CHAT_INVALID_REQUEST);
        }

        validateRoomAndMemberAccess(roomId, memberId);

        List<ChatMessageResponse> messages = chatMapper.findMessagesByRoomId(roomId);
        if (messages == null) {
            return Collections.emptyList();
        }
        return messages;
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

        ChatMessageResponse response = chatMapper.findMessageById(roomChat.getChatId());
        if (response == null) {
            throw new BusinessException(ErrorCode.CHAT_CREATE_FAILED);
        }

        return response;
    }

    /**
     * Validates that the member can access the room. Used by REST and STOMP layers.
     */
    public void assertRoomMemberAccess(Long roomId, Long memberId) {
        validateRoomAndMemberAccess(roomId, memberId);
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
