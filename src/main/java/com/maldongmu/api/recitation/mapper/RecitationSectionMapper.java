package com.maldongmu.api.recitation.mapper;

import com.maldongmu.api.recitation.domain.RecitationSection;
import com.maldongmu.api.recitation.dto.RecitationSectionResponse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RecitationSectionMapper {

    List<RecitationSectionResponse> findActiveSectionsByRoomId(@Param("roomId") Long roomId);

    RecitationSection findById(@Param("sectionId") Long sectionId);

    int deactivateActiveSectionsByRoomId(@Param("roomId") Long roomId, @Param("updatedBy") Long updatedBy);

    Integer findMaxDisplayOrderByRoomId(@Param("roomId") Long roomId);

    int insert(RecitationSection section);

    int update(RecitationSection section);
}
