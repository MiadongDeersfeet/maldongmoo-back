package com.maldongmu.api.chat.mapper;

import com.maldongmu.api.chat.dto.ChatReadCursorRow;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * MyBatis mapper for {@code TB_ROOM_CHAT_READ}.
 */
public interface RoomChatReadMapper {

    /**
     * Read cursors for active room members.
     */
    List<ChatReadCursorRow> findActiveCursorsByRoomId(@Param("roomId") Long roomId);

    /**
     * Upserts the member read cursor, advancing only when {@code lastReadChatId} is greater.
     *
     * @return number of affected rows (expected {@code 1})
     */
    int upsertLastRead(
            @Param("roomId") Long roomId,
            @Param("memberId") Long memberId,
            @Param("lastReadChatId") Long lastReadChatId
    );

    /**
     * Returns the room id for an active chat message, or {@code null} if not found.
     */
    Long findActiveChatRoomId(@Param("chatId") Long chatId);
}
