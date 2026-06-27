package com.maldongmu.api.recitation.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RoomCheckInReadMapper {

    int countUnreadDetailsForMember(
            @Param("roomId") Long roomId,
            @Param("memberId") Long memberId
    );

    int upsertLastRead(
            @Param("roomId") Long roomId,
            @Param("memberId") Long memberId,
            @Param("lastReadCheckInDetailId") Long lastReadCheckInDetailId
    );

    Long findActiveDetailRoomId(@Param("checkInDetailId") Long checkInDetailId);
}
