package com.maldongmu.api.chat.mapper;

import com.maldongmu.api.chat.domain.RoomChatReaction;
import com.maldongmu.api.chat.dto.ChatReactionAggregateRow;
import com.maldongmu.api.chat.dto.ChatReactionMineRow;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ChatReactionMapper {

    RoomChatReaction findByChatIdAndMemberId(
            @Param("chatId") Long chatId,
            @Param("memberId") Long memberId
    );

    int insert(RoomChatReaction reaction);

    int updateActiveReaction(
            @Param("chatId") Long chatId,
            @Param("memberId") Long memberId,
            @Param("reactionType") String reactionType
    );

    int deactivate(
            @Param("chatId") Long chatId,
            @Param("memberId") Long memberId
    );

    List<ChatReactionAggregateRow> findCountsByRoomId(@Param("roomId") Long roomId);

    List<ChatReactionMineRow> findMineByRoomId(
            @Param("roomId") Long roomId,
            @Param("memberId") Long memberId
    );

    List<ChatReactionAggregateRow> findCountsByChatId(@Param("chatId") Long chatId);

    String findMineByChatId(
            @Param("chatId") Long chatId,
            @Param("memberId") Long memberId
    );
}
