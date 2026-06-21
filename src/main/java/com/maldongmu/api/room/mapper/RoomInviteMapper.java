package com.maldongmu.api.room.mapper;

import com.maldongmu.api.room.domain.RoomInvite;

/**
 * MyBatis mapper for {@code TB_ROOM_INVITE}.
 */
public interface RoomInviteMapper {

    /**
     * Finds a room invite row by primary key.
     *
     * @param inviteId invite identifier (must not be null)
     * @return matching row, or {@code null} if none exists
     */
    RoomInvite findById(Long inviteId);

    /**
     * Finds an active invite row by invite code.
     *
     * @param inviteCode invite code (must not be null)
     * @return matching active row ({@code STATUS = 'Y'} and {@code DELETED_AT IS NULL}), or {@code null}
     */
    RoomInvite findActiveByInviteCode(String inviteCode);

    /**
     * Finds an active invite row by room identifier.
     *
     * @param roomId room identifier (must not be null)
     * @return matching active row ({@code STATUS = 'Y'} and {@code DELETED_AT IS NULL}), or {@code null}
     */
    RoomInvite findActiveByRoomId(Long roomId);

    /**
     * Inserts a new room invite. Only {@code roomId}, {@code inviteCode}, and {@code createdBy} are written.
     * {@code inviteId} is populated from Oracle Identity after insert.
     *
     * @param roomInvite room invite to insert ({@code inviteId} must be {@code null})
     * @return number of affected rows (expected {@code 1})
     */
    int insert(RoomInvite roomInvite);

    /**
     * Increments use count for an active invite row.
     *
     * @param inviteId invite identifier (must not be null)
     * @return number of affected rows (expected {@code 1})
     */
    int increaseUseCount(Long inviteId);
}
