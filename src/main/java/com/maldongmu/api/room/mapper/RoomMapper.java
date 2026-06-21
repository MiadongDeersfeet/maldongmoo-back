package com.maldongmu.api.room.mapper;

import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.dto.MyRoomResponse;
import com.maldongmu.api.room.dto.RoomDetailResponse;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * MyBatis mapper for {@code TB_ROOM}.
 */
public interface RoomMapper {

    /**
     * Finds a room by primary key.
     *
     * @param roomId room identifier (must not be null)
     * @return matching room, or {@code null} if none exists
     */
    Room findById(Long roomId);

    /**
     * Inserts a new room. Only {@code roomName}, {@code leaderId}, and {@code memberLimit} are written.
     * {@code roomId} is populated from Oracle Identity after insert.
     *
     * @param room room to insert ({@code roomId} must be {@code null})
     * @return number of affected rows (expected {@code 1})
     */
    int insert(Room room);

    /**
     * Finds active rooms the member participates in, ordered by most recently joined.
     *
     * @param memberId logged-in member identifier (must not be null)
     * @return matching rooms; empty list when none exist
     */
    List<MyRoomResponse> findMyActiveRooms(Long memberId);

    /**
     * Finds active room detail when the member actively participates in the room.
     *
     * @param roomId   room identifier (must not be null)
     * @param memberId logged-in member identifier (must not be null)
     * @return matching detail, or {@code null} when inaccessible or not found
     */
    RoomDetailResponse findActiveRoomDetailForMember(
            @Param("roomId") Long roomId,
            @Param("memberId") Long memberId
    );

    /**
     * Deactivates an active room.
     *
     * @param roomId room identifier (must not be null)
     * @return number of affected rows (expected {@code 1})
     */
    int deactivateRoom(Long roomId);
}
