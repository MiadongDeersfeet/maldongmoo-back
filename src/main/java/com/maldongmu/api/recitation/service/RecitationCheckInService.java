package com.maldongmu.api.recitation.service;

import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.global.support.ApiDateTimeMapper;
import com.maldongmu.api.global.support.AppDateTimeSupport;
import com.maldongmu.api.recitation.domain.RecitationCheckIn;
import com.maldongmu.api.recitation.domain.RecitationCheckInDetail;
import com.maldongmu.api.recitation.dto.CheckInDetailResponse;
import com.maldongmu.api.recitation.dto.CheckInFeedCardRow;
import com.maldongmu.api.recitation.dto.CheckInFeedResponse;
import com.maldongmu.api.recitation.dto.CounterCheckInRequest;
import com.maldongmu.api.recitation.dto.CounterCheckInResponse;
import com.maldongmu.api.recitation.dto.MarkCheckInReadRequest;
import com.maldongmu.api.recitation.dto.TodayCheckInResponse;
import com.maldongmu.api.recitation.dto.VoiceCheckInResponse;
import com.maldongmu.api.recitation.mapper.RecitationCheckInDetailMapper;
import com.maldongmu.api.recitation.mapper.RecitationCheckInMapper;
import com.maldongmu.api.recitation.mapper.RoomCheckInReadMapper;
import com.maldongmu.api.recitation.support.CheckInDateSupport;
import com.maldongmu.api.recitation.support.VoiceFileStorage;
import com.maldongmu.api.push.service.PushNotificationService;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import com.maldongmu.api.room.websocket.RoomEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecitationCheckInService {

    private static final String STATUS_ACTIVE = "Y";
    private static final String STATUS_INACTIVE = "N";
    private static final String CERT_TYPE_COUNTER = "COUNTER";
    private static final String CERT_TYPE_VOICE = "VOICE";
    private static final int MIN_COUNTER_COUNT = 1;
    private static final int MAX_COUNTER_COUNT = 9999;

    private final RecitationCheckInMapper recitationCheckInMapper;
    private final RecitationCheckInDetailMapper recitationCheckInDetailMapper;
    private final RoomMapper roomMapper;
    private final RoomMemberMapper roomMemberMapper;
    private final VoiceFileStorage voiceFileStorage;
    private final RoomEventPublisher roomEventPublisher;
    private final RoomCheckInReadMapper roomCheckInReadMapper;
    private final PushNotificationService pushNotificationService;

    public TodayCheckInResponse getTodayCheckIn(Long roomId, Long memberId) {
        if (roomId == null || memberId == null) {
            throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        }

        validateRoomAndMemberAccess(roomId, memberId);

        LocalDate today = CheckInDateSupport.today();
        RecitationCheckIn checkIn = recitationCheckInMapper.findTodayByRoomIdAndMemberId(roomId, memberId, today);
        if (checkIn == null) {
            return new TodayCheckInResponse(
                    false,
                    null,
                    today,
                    STATUS_INACTIVE,
                    Collections.emptyList()
            );
        }

        List<CheckInDetailResponse> details = recitationCheckInDetailMapper.findActiveDetailsByCheckInId(
                checkIn.getCheckInId()
        );
        if (details == null) {
            details = Collections.emptyList();
        }

        boolean checkedIn = STATUS_ACTIVE.equals(checkIn.getStatus()) || !details.isEmpty();

        return new TodayCheckInResponse(
                checkedIn,
                checkIn.getCheckInId(),
                checkIn.getCheckInDate() != null ? checkIn.getCheckInDate() : today,
                checkIn.getStatus(),
                ApiDateTimeMapper.toDisplayDetails(details)
        );
    }

    public List<CheckInFeedResponse> getCheckInFeed(Long roomId, Long memberId, LocalDate date) {
        if (roomId == null || memberId == null) {
            throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        }

        validateRoomAndMemberAccess(roomId, memberId);

        LocalDate targetDate = date != null ? date : CheckInDateSupport.today();
        List<CheckInFeedCardRow> feeds = recitationCheckInMapper.findFeedByRoomIdAndDate(
                roomId,
                memberId,
                targetDate
        );
        if (feeds == null || feeds.isEmpty()) {
            return Collections.emptyList();
        }

        return feeds.stream()
                .map(this::toFeedResponseWithDetails)
                .collect(Collectors.toList());
    }

    @Transactional
    public CounterCheckInResponse createCounterCheckIn(
            Long roomId,
            Long memberId,
            CounterCheckInRequest request
    ) {
        validateCounterCheckInRequest(roomId, memberId, request);
        validateRoomAndMemberAccess(roomId, memberId);

        LocalDate today = CheckInDateSupport.today();
        CheckInResolution resolution = resolveOrCreateTodayCheckInId(roomId, memberId, today);
        Long checkInId = resolution.checkInId();

        RecitationCheckInDetail detail = new RecitationCheckInDetail();
        detail.setCheckInId(checkInId);
        detail.setCertType(CERT_TYPE_COUNTER);
        detail.setVoiceFileUrl(null);
        detail.setCounterCount(request.counterCount());
        detail.setStatus(STATUS_ACTIVE);

        int detailInserted = recitationCheckInDetailMapper.insertCounterDetail(detail);
        if (detailInserted == 0 || detail.getCheckInDetailId() == null) {
            throw new BusinessException(ErrorCode.CHECK_IN_DETAIL_CREATE_FAILED);
        }

        completeTodayCheckIn(checkInId);

        LocalDateTime createdAt = resolveDetailCreatedAt(checkInId, detail.getCheckInDetailId());

        publishCheckInEvent(roomId, checkInId, memberId, resolution.created(), CERT_TYPE_COUNTER);

        return new CounterCheckInResponse(
                checkInId,
                detail.getCheckInDetailId(),
                roomId,
                memberId,
                today,
                CERT_TYPE_COUNTER,
                request.counterCount(),
                STATUS_ACTIVE,
                AppDateTimeSupport.toDisplayDateTime(createdAt)
        );
    }

    @Transactional
    public VoiceCheckInResponse createVoiceCheckIn(
            Long roomId,
            Long memberId,
            MultipartFile voiceFile
    ) {
        if (roomId == null || memberId == null) {
            throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        }

        validateRoomAndMemberAccess(roomId, memberId);

        LocalDate today = CheckInDateSupport.today();
        CheckInResolution resolution = resolveOrCreateTodayCheckInId(roomId, memberId, today);
        Long checkInId = resolution.checkInId();
        String voiceFileUrl = voiceFileStorage.store(roomId, memberId, today, voiceFile);

        RecitationCheckInDetail detail = new RecitationCheckInDetail();
        detail.setCheckInId(checkInId);
        detail.setCertType(CERT_TYPE_VOICE);
        detail.setVoiceFileUrl(voiceFileUrl);
        detail.setCounterCount(null);
        detail.setStatus(STATUS_ACTIVE);

        int detailInserted = recitationCheckInDetailMapper.insertVoiceDetail(detail);
        if (detailInserted == 0 || detail.getCheckInDetailId() == null) {
            throw new BusinessException(ErrorCode.CHECK_IN_DETAIL_CREATE_FAILED);
        }

        completeTodayCheckIn(checkInId);

        LocalDateTime createdAt = resolveDetailCreatedAt(checkInId, detail.getCheckInDetailId());

        publishCheckInEvent(roomId, checkInId, memberId, resolution.created(), CERT_TYPE_VOICE);

        return new VoiceCheckInResponse(
                checkInId,
                detail.getCheckInDetailId(),
                roomId,
                memberId,
                today,
                CERT_TYPE_VOICE,
                voiceFileUrl,
                STATUS_ACTIVE,
                AppDateTimeSupport.toDisplayDateTime(createdAt)
        );
    }

    @Transactional
    public void markCheckInAsRead(Long roomId, Long memberId, MarkCheckInReadRequest request) {
        if (roomId == null || memberId == null) {
            throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        }
        if (request == null || request.lastReadCheckInDetailId() == null) {
            throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        }

        validateRoomAndMemberAccess(roomId, memberId);
        validateCheckInDetailBelongsToRoom(roomId, request.lastReadCheckInDetailId());

        int updated = roomCheckInReadMapper.upsertLastRead(
                roomId,
                memberId,
                request.lastReadCheckInDetailId()
        );
        if (updated == 0) {
            throw new BusinessException(ErrorCode.CHECK_IN_READ_UPDATE_FAILED);
        }
    }

    private void validateRoomAndMemberAccess(Long roomId, Long memberId) {
        Room room = roomMapper.findById(roomId);
        if (room == null || !STATUS_ACTIVE.equals(room.getStatus()) || room.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.ROOM_NOT_FOUND);
        }

        if (roomMemberMapper.findActiveByRoomIdAndMemberId(roomId, memberId) == null) {
            throw new BusinessException(ErrorCode.ROOM_ACCESS_DENIED);
        }
    }

    private CheckInResolution resolveOrCreateTodayCheckInId(Long roomId, Long memberId, LocalDate today) {
        RecitationCheckIn checkIn = recitationCheckInMapper.findTodayByRoomIdAndMemberId(roomId, memberId, today);
        if (checkIn != null) {
            return new CheckInResolution(checkIn.getCheckInId(), false);
        }

        RecitationCheckIn newCheckIn = new RecitationCheckIn();
        newCheckIn.setRoomId(roomId);
        newCheckIn.setMemberId(memberId);
        newCheckIn.setCheckInDate(today);
        newCheckIn.setStatus(STATUS_INACTIVE);

        int inserted = recitationCheckInMapper.insert(newCheckIn);
        if (inserted == 0 || newCheckIn.getCheckInId() == null) {
            throw new BusinessException(ErrorCode.CHECK_IN_CREATE_FAILED);
        }

        return new CheckInResolution(newCheckIn.getCheckInId(), true);
    }

    private void publishCheckInEvent(Long roomId, Long checkInId, Long memberId, boolean created, String certType) {
        if (created) {
            roomEventPublisher.publishCheckInCreated(roomId, checkInId, memberId);
            pushNotificationService.sendCheckInCreatedPush(roomId, memberId, certType);
        } else {
            roomEventPublisher.publishCheckInUpdated(roomId, checkInId, memberId);
        }
    }

    private void validateCheckInDetailBelongsToRoom(Long roomId, Long checkInDetailId) {
        Long detailRoomId = roomCheckInReadMapper.findActiveDetailRoomId(checkInDetailId);
        if (detailRoomId == null || !roomId.equals(detailRoomId)) {
            throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        }
    }

    private record CheckInResolution(Long checkInId, boolean created) {
    }

    private void completeTodayCheckIn(Long checkInId) {
        int completed = recitationCheckInMapper.completeCheckIn(checkInId);
        if (completed == 0) {
            throw new BusinessException(ErrorCode.CHECK_IN_UPDATE_FAILED);
        }
    }

    private void validateCounterCheckInRequest(Long roomId, Long memberId, CounterCheckInRequest request) {
        if (roomId == null || memberId == null) {
            throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        }
        if (request == null || request.counterCount() == null) {
            throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        }
        int counterCount = request.counterCount();
        if (counterCount < MIN_COUNTER_COUNT || counterCount > MAX_COUNTER_COUNT) {
            throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        }
    }

    private LocalDateTime resolveDetailCreatedAt(Long checkInId, Long checkInDetailId) {
        List<CheckInDetailResponse> details = recitationCheckInDetailMapper.findActiveDetailsByCheckInId(checkInId);
        if (details == null) {
            throw new BusinessException(ErrorCode.CHECK_IN_DETAIL_CREATE_FAILED);
        }
        return details.stream()
                .filter(detail -> checkInDetailId.equals(detail.checkInDetailId()))
                .map(CheckInDetailResponse::createdAt)
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.CHECK_IN_DETAIL_CREATE_FAILED));
    }

    private CheckInFeedResponse toFeedResponseWithDetails(CheckInFeedCardRow row) {
        List<CheckInDetailResponse> details = recitationCheckInDetailMapper.findActiveDetailsByCheckInId(
                row.checkInId()
        );
        if (details == null) {
            details = Collections.emptyList();
        }

        return new CheckInFeedResponse(
                row.checkInId(),
                row.roomId(),
                row.memberId(),
                row.memberName(),
                row.profileImageUrl(),
                row.checkInDate(),
                row.status(),
                ApiDateTimeMapper.toDisplayDetails(details),
                row.amenCount(),
                row.amenedByMe(),
                AppDateTimeSupport.toDisplayDateTime(row.createdAt())
        );
    }
}

