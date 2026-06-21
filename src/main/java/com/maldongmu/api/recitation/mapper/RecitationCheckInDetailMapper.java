package com.maldongmu.api.recitation.mapper;

import com.maldongmu.api.recitation.domain.RecitationCheckInDetail;
import com.maldongmu.api.recitation.dto.CheckInDetailResponse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RecitationCheckInDetailMapper {

    List<CheckInDetailResponse> findActiveDetailsByCheckInId(@Param("checkInId") Long checkInId);

    int insertCounterDetail(RecitationCheckInDetail detail);

    int insertVoiceDetail(RecitationCheckInDetail detail);
}
