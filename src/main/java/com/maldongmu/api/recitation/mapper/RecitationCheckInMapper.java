package com.maldongmu.api.recitation.mapper;

import com.maldongmu.api.recitation.domain.RecitationCheckIn;
import com.maldongmu.api.recitation.dto.CheckInFeedCardRow;
import com.maldongmu.api.recitation.dto.CheckInTarget;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface RecitationCheckInMapper {

    RecitationCheckIn findTodayByRoomIdAndMemberId(
            @Param("roomId") Long roomId,
            @Param("memberId") Long memberId,
            @Param("checkInDate") LocalDate checkInDate
    );

    int insert(RecitationCheckIn checkIn);

    int completeCheckIn(@Param("checkInId") Long checkInId);

    List<CheckInFeedCardRow> findFeedByRoomIdAndDate(
            @Param("roomId") Long roomId,
            @Param("memberId") Long memberId,
            @Param("checkInDate") LocalDate checkInDate
    );

    CheckInTarget findTargetByCheckInId(@Param("checkInId") Long checkInId);
}
