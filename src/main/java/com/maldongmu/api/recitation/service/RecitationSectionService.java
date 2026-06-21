package com.maldongmu.api.recitation.service;

import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.recitation.domain.RecitationSection;
import com.maldongmu.api.recitation.dto.CreateRecitationSectionRequest;
import com.maldongmu.api.recitation.dto.RecitationSectionResponse;
import com.maldongmu.api.recitation.dto.UpdateRecitationSectionRequest;
import com.maldongmu.api.recitation.mapper.RecitationSectionMapper;
import com.maldongmu.api.room.domain.RoomMember;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RecitationSectionService {

    private static final int MAX_SECTION_TITLE_LENGTH = 100;
    private static final int MAX_SECTION_RANGE_LENGTH = 100;
    private static final String ROLE_LEADER = "LEADER";
    private static final String ROLE_SUB_LEADER = "SUB_LEADER";
    private static final String STATUS_ACTIVE = "Y";

    private final RecitationSectionMapper recitationSectionMapper;
    private final RoomMemberMapper roomMemberMapper;

    public List<RecitationSectionResponse> getSections(Long roomId, Long memberId) {
        validateRoomId(roomId);
        requireActiveMember(roomId, memberId);
        return recitationSectionMapper.findActiveSectionsByRoomId(roomId);
    }

    @Transactional
    public RecitationSectionResponse createSection(
            Long roomId,
            Long memberId,
            CreateRecitationSectionRequest request
    ) {
        validateRoomId(roomId);
        RoomMember member = requireActiveMember(roomId, memberId);
        requireLeaderOrSubLeader(member);
        validateCreateRequest(request);

        recitationSectionMapper.deactivateActiveSectionsByRoomId(roomId, memberId);

        RecitationSection section = new RecitationSection();
        section.setRoomId(roomId);
        section.setSectionTitle(request.sectionTitle().trim());
        section.setSectionRange(request.sectionRange().trim());
        section.setSectionContent(request.sectionContent().trim());
        section.setDisplayOrder(resolveDisplayOrder(roomId, request.displayOrder()));
        section.setIsActive(STATUS_ACTIVE);
        section.setCreatedBy(memberId);

        int inserted = recitationSectionMapper.insert(section);
        if (inserted == 0 || section.getSectionId() == null) {
            throw new BusinessException(ErrorCode.SECTION_CREATE_FAILED);
        }

        return requireSectionResponse(section.getSectionId(), roomId);
    }

    @Transactional
    public RecitationSectionResponse updateSection(
            Long roomId,
            Long sectionId,
            Long memberId,
            UpdateRecitationSectionRequest request
    ) {
        validateRoomId(roomId);
        validateSectionId(sectionId);
        RoomMember member = requireActiveMember(roomId, memberId);
        requireLeaderOrSubLeader(member);

        RecitationSection section = recitationSectionMapper.findById(sectionId);
        if (!isActiveSectionInRoom(section, roomId)) {
            throw new BusinessException(ErrorCode.SECTION_NOT_FOUND);
        }

        validateUpdateRequest(request);

        section.setSectionTitle(request.sectionTitle().trim());
        section.setSectionRange(request.sectionRange().trim());
        section.setSectionContent(request.sectionContent().trim());

        if (request.displayOrder() != null) {
            section.setDisplayOrder(request.displayOrder());
        }

        if (request.isActive() != null) {
            String isActive = request.isActive().trim();
            if (STATUS_ACTIVE.equals(isActive)) {
                recitationSectionMapper.deactivateActiveSectionsByRoomId(roomId, memberId);
                section.setIsActive(STATUS_ACTIVE);
            } else {
                section.setIsActive("N");
            }
        }

        section.setUpdatedBy(memberId);

        int updated = recitationSectionMapper.update(section);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.SECTION_UPDATE_FAILED);
        }

        return requireSectionResponse(sectionId, roomId);
    }

    private void validateRoomId(Long roomId) {
        if (roomId == null) {
            throw new BusinessException(ErrorCode.SECTION_INVALID_REQUEST);
        }
    }

    private void validateSectionId(Long sectionId) {
        if (sectionId == null) {
            throw new BusinessException(ErrorCode.SECTION_INVALID_REQUEST);
        }
    }

    private RoomMember requireActiveMember(Long roomId, Long memberId) {
        RoomMember member = roomMemberMapper.findActiveByRoomIdAndMemberId(roomId, memberId);
        if (member == null) {
            throw new BusinessException(ErrorCode.ROOM_ACCESS_DENIED);
        }
        return member;
    }

    private void requireLeaderOrSubLeader(RoomMember member) {
        String role = member.getRoomRole();
        if (!ROLE_LEADER.equals(role) && !ROLE_SUB_LEADER.equals(role)) {
            throw new BusinessException(ErrorCode.ROOM_PERMISSION_DENIED);
        }
    }

    private void validateCreateRequest(CreateRecitationSectionRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.SECTION_INVALID_REQUEST);
        }
        validateSectionTitle(request.sectionTitle());
        validateSectionRange(request.sectionRange());
        validateSectionContent(request.sectionContent());
    }

    private void validateUpdateRequest(UpdateRecitationSectionRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.SECTION_INVALID_REQUEST);
        }
        validateSectionTitle(request.sectionTitle());
        validateSectionRange(request.sectionRange());
        validateSectionContent(request.sectionContent());
        if (request.isActive() != null) {
            String isActive = request.isActive().trim();
            if (!STATUS_ACTIVE.equals(isActive) && !"N".equals(isActive)) {
                throw new BusinessException(ErrorCode.SECTION_INVALID_REQUEST);
            }
        }
    }

    private void validateSectionTitle(String sectionTitle) {
        if (sectionTitle == null || sectionTitle.isBlank()) {
            throw new BusinessException(ErrorCode.SECTION_INVALID_REQUEST);
        }
        if (sectionTitle.trim().length() > MAX_SECTION_TITLE_LENGTH) {
            throw new BusinessException(ErrorCode.SECTION_INVALID_REQUEST);
        }
    }

    private void validateSectionRange(String sectionRange) {
        if (sectionRange == null || sectionRange.isBlank()) {
            throw new BusinessException(ErrorCode.SECTION_INVALID_REQUEST);
        }
        if (sectionRange.trim().length() > MAX_SECTION_RANGE_LENGTH) {
            throw new BusinessException(ErrorCode.SECTION_INVALID_REQUEST);
        }
    }

    private void validateSectionContent(String sectionContent) {
        if (sectionContent == null || sectionContent.isBlank()) {
            throw new BusinessException(ErrorCode.SECTION_INVALID_REQUEST);
        }
    }

    private Integer resolveDisplayOrder(Long roomId, Integer requestedOrder) {
        if (requestedOrder != null) {
            return requestedOrder;
        }
        Integer maxOrder = recitationSectionMapper.findMaxDisplayOrderByRoomId(roomId);
        return maxOrder == null ? 1 : maxOrder + 1;
    }

    private boolean isActiveSectionInRoom(RecitationSection section, Long roomId) {
        return section != null
                && roomId.equals(section.getRoomId())
                && STATUS_ACTIVE.equals(section.getStatus())
                && section.getDeletedAt() == null;
    }

    private RecitationSectionResponse requireSectionResponse(Long sectionId, Long roomId) {
        RecitationSection section = recitationSectionMapper.findById(sectionId);
        if (!isActiveSectionInRoom(section, roomId)) {
            throw new BusinessException(ErrorCode.SECTION_NOT_FOUND);
        }
        return toResponse(section);
    }

    private RecitationSectionResponse toResponse(RecitationSection section) {
        return new RecitationSectionResponse(
                section.getSectionId(),
                section.getRoomId(),
                section.getSectionTitle(),
                section.getSectionRange(),
                section.getSectionContent(),
                section.getDisplayOrder(),
                section.getIsActive(),
                section.getCreatedBy(),
                section.getUpdatedBy(),
                section.getCreatedAt(),
                section.getUpdatedAt()
        );
    }
}
