package com.maldongmu.api.recitation.mapper;

import com.maldongmu.api.recitation.domain.RecitationAmen;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RecitationAmenMapper {

    RecitationAmen findByCheckInIdAndMemberId(
            @Param("checkInId") Long checkInId,
            @Param("memberId") Long memberId
    );

    int countActiveByCheckInId(@Param("checkInId") Long checkInId);

    boolean existsActiveByCheckInIdAndMemberId(
            @Param("checkInId") Long checkInId,
            @Param("memberId") Long memberId
    );

    int insert(
            @Param("checkInId") Long checkInId,
            @Param("memberId") Long memberId
    );

    int activate(
            @Param("checkInId") Long checkInId,
            @Param("memberId") Long memberId
    );

    int deactivate(
            @Param("checkInId") Long checkInId,
            @Param("memberId") Long memberId
    );
}
