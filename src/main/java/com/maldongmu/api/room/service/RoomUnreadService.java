package com.maldongmu.api.room.service;

import com.maldongmu.api.chat.mapper.ChatMapper;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.recitation.mapper.RoomCheckInReadMapper;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.dto.MyRoomResponse;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RoomUnreadService {

    private static final String STATUS_ACTIVE = "Y";

    private final ChatMapper chatMapper;
    private final RoomCheckInReadMapper roomCheckInReadMapper;
    private final RoomMapper roomMapper;
    private final RoomMemberMapper roomMemberMapper;

    public int getUnreadChatCount(Long roomId, Long memberId) {
        validateRoomAndMemberAccess(roomId, memberId);
        return Math.max(0, chatMapper.countUnreadMessagesForMember(roomId, memberId));
    }

    public int getUnreadCheckInCount(Long roomId, Long memberId) {
        validateRoomAndMemberAccess(roomId, memberId);
        return Math.max(0, roomCheckInReadMapper.countUnreadDetailsForMember(roomId, memberId));
    }

    public List<MyRoomResponse> enrichMyRooms(List<MyRoomResponse> rooms, Long memberId) {
        if (rooms == null || rooms.isEmpty()) {
            return Collections.emptyList();
        }

        return rooms.stream()
                .map(room -> enrichRoom(room, memberId))
                .toList();
    }

    private MyRoomResponse enrichRoom(MyRoomResponse room, Long memberId) {
        int unreadChatCount = getUnreadChatCount(room.roomId(), memberId);
        int unreadCheckInCount = getUnreadCheckInCount(room.roomId(), memberId);

        return new MyRoomResponse(
                room.roomId(),
                room.roomName(),
                room.leaderId(),
                room.memberLimit(),
                room.memberCount(),
                room.myRole(),
                room.joinedAt(),
                room.inviteCode(),
                unreadChatCount,
                unreadCheckInCount,
                unreadChatCount > 0 || unreadCheckInCount > 0
        );
    }

    private void validateRoomAndMemberAccess(Long roomId, Long memberId) {
        if (roomId == null || memberId == null) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_REQUEST);
        }

        Room room = roomMapper.findById(roomId);
        if (room == null || !STATUS_ACTIVE.equals(room.getStatus()) || room.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.ROOM_NOT_FOUND);
        }

        if (roomMemberMapper.findActiveByRoomIdAndMemberId(roomId, memberId) == null) {
            throw new BusinessException(ErrorCode.ROOM_ACCESS_DENIED);
        }
    }
}
