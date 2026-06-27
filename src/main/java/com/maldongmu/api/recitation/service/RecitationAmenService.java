package com.maldongmu.api.recitation.service;

import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.push.service.PushNotificationService;
import com.maldongmu.api.recitation.domain.RecitationAmen;
import com.maldongmu.api.recitation.dto.AmenResponse;
import com.maldongmu.api.recitation.dto.CheckInTarget;
import com.maldongmu.api.recitation.mapper.RecitationAmenMapper;
import com.maldongmu.api.recitation.mapper.RecitationCheckInMapper;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import com.maldongmu.api.room.websocket.RoomEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RecitationAmenService {

    private static final String STATUS_ACTIVE = "Y";
    private static final String STATUS_INACTIVE = "N";

    private final RecitationCheckInMapper recitationCheckInMapper;
    private final RecitationAmenMapper recitationAmenMapper;
    private final RoomMapper roomMapper;
    private final RoomMemberMapper roomMemberMapper;
    private final RoomEventPublisher roomEventPublisher;
    private final PushNotificationService pushNotificationService;

    @Transactional
    public AmenResponse addAmen(Long checkInId, Long loginMemberId) {
        validateRequestIds(checkInId, loginMemberId);
        CheckInTarget target = requireActiveCheckInTarget(checkInId);
        validateActiveRoomMember(target.roomId(), loginMemberId);

        boolean newlyAdded = false;
        RecitationAmen existingAmen = recitationAmenMapper.findByCheckInIdAndMemberId(checkInId, loginMemberId);
        if (existingAmen == null) {
            recitationAmenMapper.insert(checkInId, loginMemberId);
            newlyAdded = true;
        } else if (STATUS_INACTIVE.equals(existingAmen.getStatus())) {
            recitationAmenMapper.activate(checkInId, loginMemberId);
            newlyAdded = true;
        }

        AmenResponse response = buildAmenResponse(checkInId, loginMemberId, target.roomId());
        if (newlyAdded) {
            pushNotificationService.sendAmenPush(target.roomId(), target.memberId(), loginMemberId);
        }
        return response;
    }

    @Transactional
    public AmenResponse cancelAmen(Long checkInId, Long loginMemberId) {
        validateRequestIds(checkInId, loginMemberId);
        CheckInTarget target = requireActiveCheckInTarget(checkInId);
        validateActiveRoomMember(target.roomId(), loginMemberId);

        if (recitationAmenMapper.existsActiveByCheckInIdAndMemberId(checkInId, loginMemberId)) {
            recitationAmenMapper.deactivate(checkInId, loginMemberId);
        }

        return buildAmenResponse(checkInId, loginMemberId, target.roomId());
    }

    private void validateRequestIds(Long checkInId, Long loginMemberId) {
        if (checkInId == null || loginMemberId == null) {
            throw new BusinessException(ErrorCode.AMEN_INVALID_REQUEST);
        }
    }

    private CheckInTarget requireActiveCheckInTarget(Long checkInId) {
        CheckInTarget target = recitationCheckInMapper.findTargetByCheckInId(checkInId);
        if (target == null) {
            throw new BusinessException(ErrorCode.CHECK_IN_NOT_FOUND);
        }
        return target;
    }

    private void validateActiveRoomMember(Long roomId, Long loginMemberId) {
        Room room = roomMapper.findById(roomId);
        if (room == null || !STATUS_ACTIVE.equals(room.getStatus()) || room.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.ROOM_NOT_FOUND);
        }

        if (roomMemberMapper.findActiveByRoomIdAndMemberId(roomId, loginMemberId) == null) {
            throw new BusinessException(ErrorCode.ROOM_ACCESS_DENIED);
        }
    }

    private AmenResponse buildAmenResponse(Long checkInId, Long loginMemberId, Long roomId) {
        int amenCount = recitationAmenMapper.countActiveByCheckInId(checkInId);
        boolean amenedByMe = recitationAmenMapper.existsActiveByCheckInIdAndMemberId(checkInId, loginMemberId);
        roomEventPublisher.publishAmenUpdated(roomId, checkInId, loginMemberId);
        return new AmenResponse(checkInId, amenCount, amenedByMe);
    }
}
