package com.maldongmu.api.room.mapper;

import com.maldongmu.api.room.domain.RoomMember;
import com.maldongmu.api.room.dto.RoomMemberResponse;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * MyBatis mapper for {@code TB_ROOM_MEMBER}.
 */
public interface RoomMemberMapper {

    /**
     * Finds a room member row by primary key.
     *
     * @param roomMemberId room member identifier (must not be null)
     * @return matching row, or {@code null} if none exists
     */
    RoomMember findById(Long roomMemberId);

    /**
     * Finds an active room member row by room and member identifiers.
     *
     * @param roomId room identifier (must not be null)
     * @param memberId member identifier (must not be null)
     * @return matching active row ({@code STATUS = 'Y'}), or {@code null} if none exists
     */
    RoomMember findActiveByRoomIdAndMemberId(Long roomId, Long memberId);

    /**
     * Finds a room member row regardless of active status.
     *
     * @param roomId room identifier (must not be null)
     * @param memberId member identifier (must not be null)
     * @return matching row excluding soft-deleted rows, or {@code null} if none exists
     */
    RoomMember findByRoomIdAndMemberId(Long roomId, Long memberId);

    /**
     * Inserts a new room member. Only {@code roomId}, {@code memberId}, and {@code roomRole} are written.
     * {@code roomMemberId} is populated from Oracle Identity after insert.
     *
     * @param roomMember room member to insert ({@code roomMemberId} must be {@code null})
     * @return number of affected rows (expected {@code 1})
     */
    int insert(RoomMember roomMember);

    /**
     * Counts active members in a room.
     *
     * @param roomId room identifier (must not be null)
     * @return number of active members
     */
    int countActiveMembersByRoomId(Long roomId);

    /**
     * Finds active members in a room with member profile fields.
     *
     * @param roomId room identifier (must not be null)
     * @return active members ordered by role and join time
     */
    List<RoomMemberResponse> findActiveMembersByRoomId(Long roomId);

    /**
     * Marks an active room member as left.
     *
     * @param roomId   room identifier (must not be null)
     * @param memberId member identifier (must not be null)
     * @return number of affected rows (expected {@code 1})
     */
    int leaveRoomMember(
            @Param("roomId") Long roomId,
            @Param("memberId") Long memberId
    );

    /**
     * Reactivates a previously left or removed room member.
     *
     * @param roomId room identifier (must not be null)
     * @param memberId member identifier (must not be null)
     * @param roomRole role to restore (must not be null)
     * @return number of affected rows (expected {@code 1})
     */
    int reactivateRoomMember(
            @Param("roomId") Long roomId,
            @Param("memberId") Long memberId,
            @Param("roomRole") String roomRole
    );
}
