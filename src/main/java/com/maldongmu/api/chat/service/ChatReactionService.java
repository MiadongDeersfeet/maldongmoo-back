package com.maldongmu.api.chat.service;

import com.maldongmu.api.chat.domain.ChatReactionType;
import com.maldongmu.api.chat.domain.RoomChatReaction;
import com.maldongmu.api.chat.dto.ChatMessageResponse;
import com.maldongmu.api.chat.dto.ChatReactionAggregateRow;
import com.maldongmu.api.chat.dto.ChatReactionBroadcastResponse;
import com.maldongmu.api.chat.dto.ChatReactionCountResponse;
import com.maldongmu.api.chat.dto.ChatReactionMineRow;
import com.maldongmu.api.chat.dto.ChatReactionUpdateResponse;
import com.maldongmu.api.chat.mapper.ChatReactionMapper;
import com.maldongmu.api.chat.mapper.RoomChatReadMapper;
import com.maldongmu.api.chat.websocket.ChatStompDestinationSupport;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ChatReactionService {

    private static final String STATUS_ACTIVE = "Y";
    private static final List<String> REACTION_DISPLAY_ORDER = List.of("HEART", "CHECK", "BEST", "TEAR");

    private final ChatReactionMapper chatReactionMapper;
    private final RoomMapper roomMapper;
    private final RoomMemberMapper roomMemberMapper;
    private final RoomChatReadMapper roomChatReadMapper;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatReactionService(
            ChatReactionMapper chatReactionMapper,
            RoomMapper roomMapper,
            RoomMemberMapper roomMemberMapper,
            RoomChatReadMapper roomChatReadMapper,
            @Lazy SimpMessagingTemplate messagingTemplate
    ) {
        this.chatReactionMapper = chatReactionMapper;
        this.roomMapper = roomMapper;
        this.roomMemberMapper = roomMemberMapper;
        this.roomChatReadMapper = roomChatReadMapper;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public ChatReactionUpdateResponse upsertReaction(
            Long roomId,
            Long chatId,
            Long memberId,
            String reactionTypeCode
    ) {
        if (roomId == null || chatId == null || memberId == null) {
            throw new BusinessException(ErrorCode.CHAT_INVALID_REQUEST);
        }

        validateRoomAndMemberAccess(roomId, memberId);
        validateChatBelongsToRoom(roomId, chatId);

        ChatReactionType reactionType = ChatReactionType.fromCode(reactionTypeCode);
        String typeName = reactionType.name();

        RoomChatReaction existing = chatReactionMapper.findByChatIdAndMemberId(chatId, memberId);
        String myReactionType;

        if (existing != null
                && STATUS_ACTIVE.equals(existing.getStatus())
                && typeName.equals(existing.getReactionType())) {
            chatReactionMapper.deactivate(chatId, memberId);
            myReactionType = null;
        } else if (existing != null) {
            chatReactionMapper.updateActiveReaction(chatId, memberId, typeName);
            myReactionType = typeName;
        } else {
            RoomChatReaction reaction = new RoomChatReaction();
            reaction.setChatId(chatId);
            reaction.setMemberId(memberId);
            reaction.setReactionType(typeName);
            chatReactionMapper.insert(reaction);
            myReactionType = typeName;
        }

        List<ChatReactionCountResponse> reactions = findCountsForChat(chatId);
        ChatReactionUpdateResponse response = new ChatReactionUpdateResponse(
                chatId,
                roomId,
                reactions,
                myReactionType
        );

        messagingTemplate.convertAndSend(
                ChatStompDestinationSupport.reactionsTopicDestination(roomId),
                new ChatReactionBroadcastResponse(chatId, roomId, reactions)
        );

        return response;
    }

    public List<ChatMessageResponse> attachReactions(
            List<ChatMessageResponse> messages,
            Long roomId,
            Long memberId
    ) {
        if (messages == null || messages.isEmpty()) {
            return messages == null ? Collections.emptyList() : messages;
        }

        Map<Long, List<ChatReactionCountResponse>> countsByChatId = groupCountsByChatId(
                chatReactionMapper.findCountsByRoomId(roomId)
        );
        Map<Long, String> mineByChatId = groupMineByChatId(
                chatReactionMapper.findMineByRoomId(roomId, memberId)
        );

        return messages.stream()
                .map(message -> copyWithReactions(
                        message,
                        countsByChatId.getOrDefault(message.messageId(), Collections.emptyList()),
                        mineByChatId.get(message.messageId())
                ))
                .toList();
    }

    private List<ChatReactionCountResponse> findCountsForChat(Long chatId) {
        List<ChatReactionAggregateRow> rows = chatReactionMapper.findCountsByChatId(chatId);
        return sortCounts(rows == null ? Collections.emptyList() : rows);
    }

    private static Map<Long, List<ChatReactionCountResponse>> groupCountsByChatId(
            List<ChatReactionAggregateRow> rows
    ) {
        Map<Long, List<ChatReactionCountResponse>> grouped = new HashMap<>();
        if (rows == null) {
            return grouped;
        }

        for (ChatReactionAggregateRow row : rows) {
            if (row.chatId() == null || row.reactionType() == null) {
                continue;
            }
            grouped.computeIfAbsent(row.chatId(), ignored -> new ArrayList<>())
                    .add(new ChatReactionCountResponse(row.reactionType(), row.count()));
        }

        grouped.replaceAll((chatId, counts) -> sortCounts(counts));
        return grouped;
    }

    private static List<ChatReactionCountResponse> sortCounts(List<?> rows) {
        List<ChatReactionCountResponse> counts = new ArrayList<>();
        if (rows == null) {
            return counts;
        }

        for (Object row : rows) {
            if (row instanceof ChatReactionAggregateRow aggregateRow) {
                counts.add(new ChatReactionCountResponse(aggregateRow.reactionType(), aggregateRow.count()));
            } else if (row instanceof ChatReactionCountResponse countResponse) {
                counts.add(countResponse);
            }
        }

        counts.sort(Comparator.comparingInt(
                count -> REACTION_DISPLAY_ORDER.indexOf(count.reactionType())
        ));
        return counts;
    }

    private static Map<Long, String> groupMineByChatId(List<ChatReactionMineRow> rows) {
        Map<Long, String> grouped = new HashMap<>();
        if (rows == null) {
            return grouped;
        }

        for (ChatReactionMineRow row : rows) {
            if (row.chatId() != null && row.reactionType() != null) {
                grouped.put(row.chatId(), row.reactionType());
            }
        }
        return grouped;
    }

    private static ChatMessageResponse copyWithReactions(
            ChatMessageResponse message,
            List<ChatReactionCountResponse> reactions,
            String myReactionType
    ) {
        return new ChatMessageResponse(
                message.messageId(),
                message.roomId(),
                message.memberId(),
                message.memberName(),
                message.profileImageUrl(),
                message.messageText(),
                message.createdAt(),
                message.isDeleted(),
                message.unreadCount(),
                reactions,
                myReactionType
        );
    }

    private void validateChatBelongsToRoom(Long roomId, Long chatId) {
        Long chatRoomId = roomChatReadMapper.findActiveChatRoomId(chatId);
        if (chatRoomId == null || !roomId.equals(chatRoomId)) {
            throw new BusinessException(ErrorCode.CHAT_INVALID_REQUEST);
        }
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
