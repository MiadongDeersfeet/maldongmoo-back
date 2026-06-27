package com.maldongmu.api.recitation.service;

import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.recitation.domain.RecitationCheckIn;
import com.maldongmu.api.recitation.domain.RecitationCheckInDetail;
import com.maldongmu.api.recitation.dto.CheckInDetailResponse;
import com.maldongmu.api.recitation.dto.CheckInFeedCardRow;
import com.maldongmu.api.recitation.dto.CheckInFeedResponse;
import com.maldongmu.api.recitation.dto.CounterCheckInRequest;
import com.maldongmu.api.recitation.dto.CounterCheckInResponse;
import com.maldongmu.api.recitation.dto.TodayCheckInResponse;
import com.maldongmu.api.recitation.dto.VoiceCheckInResponse;
import com.maldongmu.api.recitation.mapper.RecitationCheckInDetailMapper;
import com.maldongmu.api.recitation.mapper.RecitationCheckInMapper;
import com.maldongmu.api.global.support.AppDateTimeSupport;
import com.maldongmu.api.push.service.PushNotificationService;
import com.maldongmu.api.recitation.mapper.RoomCheckInReadMapper;
import com.maldongmu.api.recitation.support.CheckInDateSupport;
import com.maldongmu.api.recitation.support.VoiceFileStorage;
import com.maldongmu.api.room.websocket.RoomEventPublisher;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.domain.RoomMember;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecitationCheckInServiceTest {

    private static final Long ROOM_ID = 100L;
    private static final Long MEMBER_ID = 1L;
    private static final Long CHECK_IN_ID = 10L;
    private static final Long CHECK_IN_DETAIL_ID = 100L;
    private static final String VOICE_FILE_URL = "/uploads/voice/100/1/20260621/uuid.webm";

    @Mock
    private RecitationCheckInMapper recitationCheckInMapper;

    @Mock
    private RecitationCheckInDetailMapper recitationCheckInDetailMapper;

    @Mock
    private RoomMapper roomMapper;

    @Mock
    private RoomMemberMapper roomMemberMapper;

    @Mock
    private VoiceFileStorage voiceFileStorage;

    @Mock
    private RoomEventPublisher roomEventPublisher;

    @Mock
    private RoomCheckInReadMapper roomCheckInReadMapper;

    @Mock
    private PushNotificationService pushNotificationService;

    @InjectMocks
    private RecitationCheckInService recitationCheckInService;

    @Test
    void getTodayCheckInRejectsNullRoomId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.getTodayCheckIn(null, MEMBER_ID)
        );

        assertEquals(ErrorCode.CHECK_IN_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void getTodayCheckInRejectsNullMemberId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.getTodayCheckIn(ROOM_ID, null)
        );

        assertEquals(ErrorCode.CHECK_IN_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void getTodayCheckInRejectsInactiveRoom() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.getTodayCheckIn(ROOM_ID, MEMBER_ID)
        );

        assertEquals(ErrorCode.ROOM_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    void getTodayCheckInRejectsNonMember() {
        Room room = activeRoom();
        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.getTodayCheckIn(ROOM_ID, MEMBER_ID)
        );

        assertEquals(ErrorCode.ROOM_ACCESS_DENIED, exception.getErrorCode());
    }

    @Test
    void getTodayCheckInReturnsUncheckedWhenNoRecord() {
        Room room = activeRoom();
        RoomMember member = activeMember();
        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(member);
        when(recitationCheckInMapper.findTodayByRoomIdAndMemberId(eq(ROOM_ID), eq(MEMBER_ID), any(LocalDate.class)))
                .thenReturn(null);

        TodayCheckInResponse response = recitationCheckInService.getTodayCheckIn(ROOM_ID, MEMBER_ID);

        assertFalse(response.checkedIn());
        assertNull(response.checkInId());
        assertEquals(CheckInDateSupport.today(), response.checkInDate());
        assertEquals("N", response.status());
        assertTrue(response.details().isEmpty());
    }

    @Test
    void getTodayCheckInReturnsCheckedInWithDetails() {
        LocalDate today = CheckInDateSupport.today();
        Room room = activeRoom();
        RoomMember member = activeMember();
        RecitationCheckIn checkIn = new RecitationCheckIn();
        checkIn.setCheckInId(CHECK_IN_ID);
        checkIn.setRoomId(ROOM_ID);
        checkIn.setMemberId(MEMBER_ID);
        checkIn.setCheckInDate(today);
        checkIn.setStatus("Y");

        CheckInDetailResponse detail = new CheckInDetailResponse(
                100L,
                "COUNTER",
                null,
                30,
                LocalDateTime.of(2026, 6, 21, 2, 10, 0)
        );

        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(member);
        when(recitationCheckInMapper.findTodayByRoomIdAndMemberId(ROOM_ID, MEMBER_ID, today)).thenReturn(checkIn);
        when(recitationCheckInDetailMapper.findActiveDetailsByCheckInId(CHECK_IN_ID)).thenReturn(List.of(detail));

        TodayCheckInResponse response = recitationCheckInService.getTodayCheckIn(ROOM_ID, MEMBER_ID);

        assertTrue(response.checkedIn());
        assertEquals(CHECK_IN_ID, response.checkInId());
        assertEquals(today, response.checkInDate());
        assertEquals("Y", response.status());
        assertEquals(1, response.details().size());
        assertEquals("COUNTER", response.details().get(0).certType());
        assertEquals(30, response.details().get(0).counterCount());
    }

    @Test
    void createCounterCheckInRejectsNullRoomId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createCounterCheckIn(null, MEMBER_ID, new CounterCheckInRequest(30))
        );

        assertEquals(ErrorCode.CHECK_IN_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void createCounterCheckInRejectsNullMemberId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createCounterCheckIn(ROOM_ID, null, new CounterCheckInRequest(30))
        );

        assertEquals(ErrorCode.CHECK_IN_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void createCounterCheckInRejectsInvalidCounterCount() {
        assertEquals(
                ErrorCode.CHECK_IN_INVALID_REQUEST,
                assertThrows(BusinessException.class,
                        () -> recitationCheckInService.createCounterCheckIn(ROOM_ID, MEMBER_ID, new CounterCheckInRequest(null))
                ).getErrorCode()
        );
        assertEquals(
                ErrorCode.CHECK_IN_INVALID_REQUEST,
                assertThrows(BusinessException.class,
                        () -> recitationCheckInService.createCounterCheckIn(ROOM_ID, MEMBER_ID, new CounterCheckInRequest(0))
                ).getErrorCode()
        );
        assertEquals(
                ErrorCode.CHECK_IN_INVALID_REQUEST,
                assertThrows(BusinessException.class,
                        () -> recitationCheckInService.createCounterCheckIn(ROOM_ID, MEMBER_ID, new CounterCheckInRequest(10000))
                ).getErrorCode()
        );
    }

    @Test
    void createCounterCheckInRejectsInactiveRoom() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createCounterCheckIn(ROOM_ID, MEMBER_ID, new CounterCheckInRequest(30))
        );

        assertEquals(ErrorCode.ROOM_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    void createCounterCheckInRejectsNonMember() {
        Room room = activeRoom();
        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createCounterCheckIn(ROOM_ID, MEMBER_ID, new CounterCheckInRequest(30))
        );

        assertEquals(ErrorCode.ROOM_ACCESS_DENIED, exception.getErrorCode());
    }

    @Test
    void createCounterCheckInInsertsCheckInAndDetailWhenNoTodayRecord() {
        LocalDate today = CheckInDateSupport.today();
        LocalDateTime createdAt = LocalDateTime.of(2026, 6, 21, 3, 10, 0);
        Room room = activeRoom();
        RoomMember member = activeMember();

        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(member);
        when(recitationCheckInMapper.findTodayByRoomIdAndMemberId(ROOM_ID, MEMBER_ID, today)).thenReturn(null);
        when(recitationCheckInMapper.insert(any(RecitationCheckIn.class))).thenAnswer(invocation -> {
            RecitationCheckIn checkIn = invocation.getArgument(0);
            checkIn.setCheckInId(CHECK_IN_ID);
            return 1;
        });
        when(recitationCheckInDetailMapper.insertCounterDetail(any(RecitationCheckInDetail.class))).thenAnswer(invocation -> {
            RecitationCheckInDetail detail = invocation.getArgument(0);
            detail.setCheckInDetailId(CHECK_IN_DETAIL_ID);
            return 1;
        });
        when(recitationCheckInMapper.completeCheckIn(CHECK_IN_ID)).thenReturn(1);
        when(recitationCheckInDetailMapper.findActiveDetailsByCheckInId(CHECK_IN_ID)).thenReturn(List.of(
                new CheckInDetailResponse(CHECK_IN_DETAIL_ID, "COUNTER", null, 30, createdAt)
        ));

        CounterCheckInResponse response = recitationCheckInService.createCounterCheckIn(
                ROOM_ID,
                MEMBER_ID,
                new CounterCheckInRequest(30)
        );

        verify(recitationCheckInMapper).insert(any(RecitationCheckIn.class));
        verify(recitationCheckInDetailMapper).insertCounterDetail(any(RecitationCheckInDetail.class));
        verify(recitationCheckInMapper).completeCheckIn(CHECK_IN_ID);
        assertEquals(CHECK_IN_ID, response.checkInId());
        assertEquals(CHECK_IN_DETAIL_ID, response.checkInDetailId());
        assertEquals(30, response.counterCount());
        assertEquals("Y", response.status());
        assertEquals(AppDateTimeSupport.toDisplayDateTime(createdAt), response.createdAt());
    }

    @Test
    void createCounterCheckInReusesTodayCheckInWithoutInsert() {
        LocalDate today = CheckInDateSupport.today();
        LocalDateTime createdAt = LocalDateTime.of(2026, 6, 21, 4, 0, 0);
        Room room = activeRoom();
        RoomMember member = activeMember();
        RecitationCheckIn existingCheckIn = new RecitationCheckIn();
        existingCheckIn.setCheckInId(CHECK_IN_ID);
        existingCheckIn.setRoomId(ROOM_ID);
        existingCheckIn.setMemberId(MEMBER_ID);
        existingCheckIn.setCheckInDate(today);
        existingCheckIn.setStatus("Y");

        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(member);
        when(recitationCheckInMapper.findTodayByRoomIdAndMemberId(ROOM_ID, MEMBER_ID, today)).thenReturn(existingCheckIn);
        when(recitationCheckInDetailMapper.insertCounterDetail(any(RecitationCheckInDetail.class))).thenAnswer(invocation -> {
            RecitationCheckInDetail detail = invocation.getArgument(0);
            detail.setCheckInDetailId(CHECK_IN_DETAIL_ID);
            return 1;
        });
        when(recitationCheckInMapper.completeCheckIn(CHECK_IN_ID)).thenReturn(1);
        when(recitationCheckInDetailMapper.findActiveDetailsByCheckInId(CHECK_IN_ID)).thenReturn(List.of(
                new CheckInDetailResponse(CHECK_IN_DETAIL_ID, "COUNTER", null, 50, createdAt)
        ));

        CounterCheckInResponse response = recitationCheckInService.createCounterCheckIn(
                ROOM_ID,
                MEMBER_ID,
                new CounterCheckInRequest(50)
        );

        verify(recitationCheckInMapper, never()).insert(any(RecitationCheckIn.class));
        verify(recitationCheckInDetailMapper).insertCounterDetail(any(RecitationCheckInDetail.class));
        verify(recitationCheckInMapper).completeCheckIn(CHECK_IN_ID);
        assertEquals(CHECK_IN_ID, response.checkInId());
        assertEquals(50, response.counterCount());
    }

    @Test
    void createCounterCheckInFailsWhenDetailInsertFails() {
        LocalDate today = CheckInDateSupport.today();
        Room room = activeRoom();
        RoomMember member = activeMember();
        RecitationCheckIn existingCheckIn = new RecitationCheckIn();
        existingCheckIn.setCheckInId(CHECK_IN_ID);

        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(member);
        when(recitationCheckInMapper.findTodayByRoomIdAndMemberId(ROOM_ID, MEMBER_ID, today)).thenReturn(existingCheckIn);
        when(recitationCheckInDetailMapper.insertCounterDetail(any(RecitationCheckInDetail.class))).thenReturn(0);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createCounterCheckIn(ROOM_ID, MEMBER_ID, new CounterCheckInRequest(30))
        );

        assertEquals(ErrorCode.CHECK_IN_DETAIL_CREATE_FAILED, exception.getErrorCode());
    }

    @Test
    void createCounterCheckInFailsWhenCheckInUpdateFails() {
        LocalDate today = CheckInDateSupport.today();
        Room room = activeRoom();
        RoomMember member = activeMember();
        RecitationCheckIn existingCheckIn = new RecitationCheckIn();
        existingCheckIn.setCheckInId(CHECK_IN_ID);

        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(member);
        when(recitationCheckInMapper.findTodayByRoomIdAndMemberId(ROOM_ID, MEMBER_ID, today)).thenReturn(existingCheckIn);
        when(recitationCheckInDetailMapper.insertCounterDetail(any(RecitationCheckInDetail.class))).thenAnswer(invocation -> {
            RecitationCheckInDetail detail = invocation.getArgument(0);
            detail.setCheckInDetailId(CHECK_IN_DETAIL_ID);
            return 1;
        });
        when(recitationCheckInMapper.completeCheckIn(CHECK_IN_ID)).thenReturn(0);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createCounterCheckIn(ROOM_ID, MEMBER_ID, new CounterCheckInRequest(30))
        );

        assertEquals(ErrorCode.CHECK_IN_UPDATE_FAILED, exception.getErrorCode());
    }

    @Test
    void createVoiceCheckInRejectsNullRoomId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createVoiceCheckIn(null, MEMBER_ID, voiceFile())
        );

        assertEquals(ErrorCode.CHECK_IN_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void createVoiceCheckInRejectsNullMemberId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createVoiceCheckIn(ROOM_ID, null, voiceFile())
        );

        assertEquals(ErrorCode.CHECK_IN_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void createVoiceCheckInRejectsNullVoiceFile() {
        stubActiveRoomAndMember();
        when(recitationCheckInMapper.findTodayByRoomIdAndMemberId(eq(ROOM_ID), eq(MEMBER_ID), any(LocalDate.class)))
                .thenReturn(existingCheckIn());
        when(voiceFileStorage.store(eq(ROOM_ID), eq(MEMBER_ID), any(LocalDate.class), isNull()))
                .thenThrow(new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createVoiceCheckIn(ROOM_ID, MEMBER_ID, null)
        );

        assertEquals(ErrorCode.CHECK_IN_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void createVoiceCheckInRejectsEmptyVoiceFile() {
        stubActiveRoomAndMember();
        when(recitationCheckInMapper.findTodayByRoomIdAndMemberId(eq(ROOM_ID), eq(MEMBER_ID), any(LocalDate.class)))
                .thenReturn(existingCheckIn());
        when(voiceFileStorage.store(eq(ROOM_ID), eq(MEMBER_ID), any(LocalDate.class), any(MultipartFile.class)))
                .thenThrow(new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createVoiceCheckIn(ROOM_ID, MEMBER_ID, emptyVoiceFile())
        );

        assertEquals(ErrorCode.CHECK_IN_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void createVoiceCheckInRejectsInactiveRoom() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createVoiceCheckIn(ROOM_ID, MEMBER_ID, voiceFile())
        );

        assertEquals(ErrorCode.ROOM_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    void createVoiceCheckInRejectsNonMember() {
        Room room = activeRoom();
        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createVoiceCheckIn(ROOM_ID, MEMBER_ID, voiceFile())
        );

        assertEquals(ErrorCode.ROOM_ACCESS_DENIED, exception.getErrorCode());
    }

    @Test
    void createVoiceCheckInInsertsCheckInAndDetailWhenNoTodayRecord() {
        LocalDate today = CheckInDateSupport.today();
        LocalDateTime createdAt = LocalDateTime.of(2026, 6, 21, 3, 30, 0);
        Room room = activeRoom();
        RoomMember member = activeMember();

        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(member);
        when(recitationCheckInMapper.findTodayByRoomIdAndMemberId(ROOM_ID, MEMBER_ID, today)).thenReturn(null);
        when(recitationCheckInMapper.insert(any(RecitationCheckIn.class))).thenAnswer(invocation -> {
            RecitationCheckIn checkIn = invocation.getArgument(0);
            checkIn.setCheckInId(CHECK_IN_ID);
            return 1;
        });
        when(voiceFileStorage.store(eq(ROOM_ID), eq(MEMBER_ID), eq(today), any(MultipartFile.class))).thenReturn(VOICE_FILE_URL);
        when(recitationCheckInDetailMapper.insertVoiceDetail(any(RecitationCheckInDetail.class))).thenAnswer(invocation -> {
            RecitationCheckInDetail detail = invocation.getArgument(0);
            detail.setCheckInDetailId(CHECK_IN_DETAIL_ID);
            return 1;
        });
        when(recitationCheckInMapper.completeCheckIn(CHECK_IN_ID)).thenReturn(1);
        when(recitationCheckInDetailMapper.findActiveDetailsByCheckInId(CHECK_IN_ID)).thenReturn(List.of(
                new CheckInDetailResponse(CHECK_IN_DETAIL_ID, "VOICE", VOICE_FILE_URL, null, createdAt)
        ));

        VoiceCheckInResponse response = recitationCheckInService.createVoiceCheckIn(
                ROOM_ID,
                MEMBER_ID,
                voiceFile()
        );

        verify(recitationCheckInMapper).insert(any(RecitationCheckIn.class));
        verify(voiceFileStorage).store(eq(ROOM_ID), eq(MEMBER_ID), eq(today), any(MultipartFile.class));
        verify(recitationCheckInDetailMapper).insertVoiceDetail(any(RecitationCheckInDetail.class));
        verify(recitationCheckInMapper).completeCheckIn(CHECK_IN_ID);
        assertEquals(CHECK_IN_ID, response.checkInId());
        assertEquals(CHECK_IN_DETAIL_ID, response.checkInDetailId());
        assertEquals("VOICE", response.certType());
        assertEquals(VOICE_FILE_URL, response.voiceFileUrl());
        assertEquals("Y", response.status());
    }

    @Test
    void createVoiceCheckInReusesTodayCheckInWithoutInsert() {
        LocalDate today = CheckInDateSupport.today();
        LocalDateTime createdAt = LocalDateTime.of(2026, 6, 21, 4, 30, 0);
        Room room = activeRoom();
        RoomMember member = activeMember();
        RecitationCheckIn existingCheckIn = new RecitationCheckIn();
        existingCheckIn.setCheckInId(CHECK_IN_ID);

        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(member);
        when(recitationCheckInMapper.findTodayByRoomIdAndMemberId(ROOM_ID, MEMBER_ID, today)).thenReturn(existingCheckIn);
        when(voiceFileStorage.store(eq(ROOM_ID), eq(MEMBER_ID), eq(today), any(MultipartFile.class))).thenReturn(VOICE_FILE_URL);
        when(recitationCheckInDetailMapper.insertVoiceDetail(any(RecitationCheckInDetail.class))).thenAnswer(invocation -> {
            RecitationCheckInDetail detail = invocation.getArgument(0);
            detail.setCheckInDetailId(CHECK_IN_DETAIL_ID);
            return 1;
        });
        when(recitationCheckInMapper.completeCheckIn(CHECK_IN_ID)).thenReturn(1);
        when(recitationCheckInDetailMapper.findActiveDetailsByCheckInId(CHECK_IN_ID)).thenReturn(List.of(
                new CheckInDetailResponse(CHECK_IN_DETAIL_ID, "VOICE", VOICE_FILE_URL, null, createdAt)
        ));

        VoiceCheckInResponse response = recitationCheckInService.createVoiceCheckIn(
                ROOM_ID,
                MEMBER_ID,
                voiceFile()
        );

        verify(recitationCheckInMapper, never()).insert(any(RecitationCheckIn.class));
        verify(recitationCheckInDetailMapper).insertVoiceDetail(any(RecitationCheckInDetail.class));
        assertEquals(CHECK_IN_ID, response.checkInId());
    }

    @Test
    void createVoiceCheckInFailsWhenFileSaveFails() {
        LocalDate today = CheckInDateSupport.today();
        Room room = activeRoom();
        RoomMember member = activeMember();
        RecitationCheckIn existingCheckIn = new RecitationCheckIn();
        existingCheckIn.setCheckInId(CHECK_IN_ID);

        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(member);
        when(recitationCheckInMapper.findTodayByRoomIdAndMemberId(ROOM_ID, MEMBER_ID, today)).thenReturn(existingCheckIn);
        when(voiceFileStorage.store(eq(ROOM_ID), eq(MEMBER_ID), eq(today), any(MultipartFile.class)))
                .thenThrow(new BusinessException(ErrorCode.CHECK_IN_FILE_SAVE_FAILED));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createVoiceCheckIn(ROOM_ID, MEMBER_ID, voiceFile())
        );

        assertEquals(ErrorCode.CHECK_IN_FILE_SAVE_FAILED, exception.getErrorCode());
    }

    @Test
    void createVoiceCheckInFailsWhenDetailInsertFails() {
        LocalDate today = CheckInDateSupport.today();
        Room room = activeRoom();
        RoomMember member = activeMember();
        RecitationCheckIn existingCheckIn = new RecitationCheckIn();
        existingCheckIn.setCheckInId(CHECK_IN_ID);

        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(member);
        when(recitationCheckInMapper.findTodayByRoomIdAndMemberId(ROOM_ID, MEMBER_ID, today)).thenReturn(existingCheckIn);
        when(voiceFileStorage.store(eq(ROOM_ID), eq(MEMBER_ID), eq(today), any(MultipartFile.class))).thenReturn(VOICE_FILE_URL);
        when(recitationCheckInDetailMapper.insertVoiceDetail(any(RecitationCheckInDetail.class))).thenReturn(0);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createVoiceCheckIn(ROOM_ID, MEMBER_ID, voiceFile())
        );

        assertEquals(ErrorCode.CHECK_IN_DETAIL_CREATE_FAILED, exception.getErrorCode());
    }

    @Test
    void createVoiceCheckInFailsWhenCheckInUpdateFails() {
        LocalDate today = CheckInDateSupport.today();
        Room room = activeRoom();
        RoomMember member = activeMember();
        RecitationCheckIn existingCheckIn = new RecitationCheckIn();
        existingCheckIn.setCheckInId(CHECK_IN_ID);

        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(member);
        when(recitationCheckInMapper.findTodayByRoomIdAndMemberId(ROOM_ID, MEMBER_ID, today)).thenReturn(existingCheckIn);
        when(voiceFileStorage.store(eq(ROOM_ID), eq(MEMBER_ID), eq(today), any(MultipartFile.class))).thenReturn(VOICE_FILE_URL);
        when(recitationCheckInDetailMapper.insertVoiceDetail(any(RecitationCheckInDetail.class))).thenAnswer(invocation -> {
            RecitationCheckInDetail detail = invocation.getArgument(0);
            detail.setCheckInDetailId(CHECK_IN_DETAIL_ID);
            return 1;
        });
        when(recitationCheckInMapper.completeCheckIn(CHECK_IN_ID)).thenReturn(0);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.createVoiceCheckIn(ROOM_ID, MEMBER_ID, voiceFile())
        );

        assertEquals(ErrorCode.CHECK_IN_UPDATE_FAILED, exception.getErrorCode());
    }

    @Test
    void getCheckInFeedRejectsNullRoomId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.getCheckInFeed(null, MEMBER_ID, CheckInDateSupport.today())
        );

        assertEquals(ErrorCode.CHECK_IN_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void getCheckInFeedRejectsNullMemberId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.getCheckInFeed(ROOM_ID, null, CheckInDateSupport.today())
        );

        assertEquals(ErrorCode.CHECK_IN_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void getCheckInFeedRejectsInactiveRoom() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.getCheckInFeed(ROOM_ID, MEMBER_ID, CheckInDateSupport.today())
        );

        assertEquals(ErrorCode.ROOM_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    void getCheckInFeedRejectsNonMember() {
        Room room = activeRoom();
        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationCheckInService.getCheckInFeed(ROOM_ID, MEMBER_ID, CheckInDateSupport.today())
        );

        assertEquals(ErrorCode.ROOM_ACCESS_DENIED, exception.getErrorCode());
    }

    @Test
    void getCheckInFeedReturnsEmptyListWhenNoFeed() {
        LocalDate today = CheckInDateSupport.today();
        stubActiveRoomAndMember();
        when(recitationCheckInMapper.findFeedByRoomIdAndDate(ROOM_ID, MEMBER_ID, today)).thenReturn(List.of());

        List<CheckInFeedResponse> feed = recitationCheckInService.getCheckInFeed(ROOM_ID, MEMBER_ID, null);

        assertTrue(feed.isEmpty());
    }

    @Test
    void getCheckInFeedReturnsFeedWithDetails() {
        LocalDate feedDate = LocalDate.of(2026, 6, 21);
        LocalDateTime createdAt = LocalDateTime.of(2026, 6, 21, 2, 14, 25);
        CheckInFeedCardRow feedCard = new CheckInFeedCardRow(
                CHECK_IN_ID,
                ROOM_ID,
                2L,
                "김윤기",
                "https://example.com/profile.png",
                feedDate,
                "Y",
                0,
                false,
                createdAt
        );
        CheckInDetailResponse counterDetail = new CheckInDetailResponse(
                1L, "COUNTER", null, 30, createdAt
        );
        CheckInDetailResponse voiceDetail = new CheckInDetailResponse(
                2L, "VOICE", VOICE_FILE_URL, null, LocalDateTime.of(2026, 6, 21, 2, 28, 23)
        );

        stubActiveRoomAndMember();
        when(recitationCheckInMapper.findFeedByRoomIdAndDate(ROOM_ID, MEMBER_ID, feedDate)).thenReturn(List.of(feedCard));
        when(recitationCheckInDetailMapper.findActiveDetailsByCheckInId(CHECK_IN_ID))
                .thenReturn(List.of(counterDetail, voiceDetail));

        List<CheckInFeedResponse> feed = recitationCheckInService.getCheckInFeed(ROOM_ID, MEMBER_ID, feedDate);

        assertEquals(1, feed.size());
        assertEquals(CHECK_IN_ID, feed.get(0).checkInId());
        assertEquals("김윤기", feed.get(0).memberName());
        assertEquals(2, feed.get(0).details().size());
        assertEquals("COUNTER", feed.get(0).details().get(0).certType());
        assertEquals(VOICE_FILE_URL, feed.get(0).details().get(1).voiceFileUrl());
        assertEquals(0, feed.get(0).amenCount());
        assertFalse(feed.get(0).amenedByMe());
    }

    @Test
    void getCheckInFeedUsesTodayWhenDateIsNull() {
        LocalDate today = CheckInDateSupport.today();
        stubActiveRoomAndMember();
        when(recitationCheckInMapper.findFeedByRoomIdAndDate(ROOM_ID, MEMBER_ID, today)).thenReturn(null);

        List<CheckInFeedResponse> feed = recitationCheckInService.getCheckInFeed(ROOM_ID, MEMBER_ID, null);

        assertTrue(feed.isEmpty());
        verify(recitationCheckInMapper).findFeedByRoomIdAndDate(ROOM_ID, MEMBER_ID, today);
    }

    private RecitationCheckIn existingCheckIn() {
        RecitationCheckIn existingCheckIn = new RecitationCheckIn();
        existingCheckIn.setCheckInId(CHECK_IN_ID);
        return existingCheckIn;
    }

    private void stubActiveRoomAndMember() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(activeRoom());
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(activeMember());
    }

    private MockMultipartFile voiceFile() {
        return new MockMultipartFile("voiceFile", "test.webm", "audio/webm", new byte[]{1, 2, 3});
    }

    private MockMultipartFile emptyVoiceFile() {
        return new MockMultipartFile("voiceFile", "test.webm", "audio/webm", new byte[0]);
    }

    private Room activeRoom() {
        Room room = new Room();
        room.setRoomId(ROOM_ID);
        room.setStatus("Y");
        return room;
    }

    private RoomMember activeMember() {
        RoomMember member = new RoomMember();
        member.setRoomId(ROOM_ID);
        member.setMemberId(MEMBER_ID);
        member.setStatus("Y");
        return member;
    }
}
