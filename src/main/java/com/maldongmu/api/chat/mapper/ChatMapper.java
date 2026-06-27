package com.maldongmu.api.chat.mapper;

import com.maldongmu.api.chat.domain.RoomChat;
import com.maldongmu.api.chat.dto.ChatMessageRow;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * MyBatis mapper for {@code TB_ROOM_CHAT}.
 */
public interface ChatMapper {

    /**
     * Lists active chat messages for a room, oldest first.
     *
     * @param roomId room identifier (must not be null)
     * @return matching messages; empty list when none exist
     */
    List<ChatMessageRow> findMessagesByRoomId(@Param("roomId") Long roomId);

    /**
     * Finds a chat message by id with member profile fields.
     *
     * @param chatId chat identifier (must not be null)
     * @return matching message, or {@code null} if none exists
     */
    ChatMessageRow findMessageById(@Param("chatId") Long chatId);

    /**
     * Inserts a chat message. {@code chatId} is populated from Oracle Identity after insert.
     *
     * @param roomChat chat to insert ({@code chatId} must be {@code null})
     * @return number of affected rows (expected {@code 1})
     */
    int insertMessage(RoomChat roomChat);

    int countUnreadMessagesForMember(
            @Param("roomId") Long roomId,
            @Param("memberId") Long memberId
    );
}
