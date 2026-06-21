package com.maldongmu.api.recitation.service;

import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.recitation.domain.RecitationAmen;
import com.maldongmu.api.recitation.dto.AmenResponse;
import com.maldongmu.api.recitation.dto.CheckInTarget;
import com.maldongmu.api.recitation.mapper.RecitationAmenMapper;
import com.maldongmu.api.recitation.mapper.RecitationCheckInMapper;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.domain.RoomMember;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import com.maldongmu.api.room.websocket.RoomEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecitationAmenServiceTest {

    private static final Long CHECK_IN_ID = 10L;
    private static final Long ROOM_ID = 100L;
    private static final Long AUTHOR_ID = 2L;
    private static final Long LOGIN_MEMBER_ID = 1L;

    @Mock
    private RecitationCheckInMapper recitationCheckInMapper;

    @Mock
    private RecitationAmenMapper recitationAmenMapper;

    @Mock
    private RoomMapper roomMapper;

    @Mock
    private RoomMemberMapper roomMemberMapper;

    @Mock
    private RoomEventPublisher roomEventPublisher;

    @InjectMocks
    private RecitationAmenService recitationAmenService;

    @Test
    void addAmenRejectsNullCheckInId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationAmenService.addAmen(null, LOGIN_MEMBER_ID)
        );

        assertEquals(ErrorCode.AMEN_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void addAmenRejectsWhenCheckInNotFound() {
        when(recitationCheckInMapper.findTargetByCheckInId(CHECK_IN_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationAmenService.addAmen(CHECK_IN_ID, LOGIN_MEMBER_ID)
        );

        assertEquals(ErrorCode.CHECK_IN_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    void addAmenRejectsNonMember() {
        stubCheckInTarget();
        when(roomMapper.findById(ROOM_ID)).thenReturn(activeRoom());
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, LOGIN_MEMBER_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationAmenService.addAmen(CHECK_IN_ID, LOGIN_MEMBER_ID)
        );

        assertEquals(ErrorCode.ROOM_ACCESS_DENIED, exception.getErrorCode());
    }

    @Test
    void addAmenAllowsSelfCheckInWhenActiveMember() {
        stubActiveRoomMember();
        when(recitationCheckInMapper.findTargetByCheckInId(CHECK_IN_ID))
                .thenReturn(new CheckInTarget(CHECK_IN_ID, ROOM_ID, LOGIN_MEMBER_ID, "Y"));
        when(recitationAmenMapper.findByCheckInIdAndMemberId(CHECK_IN_ID, LOGIN_MEMBER_ID)).thenReturn(null);
        when(recitationAmenMapper.countActiveByCheckInId(CHECK_IN_ID)).thenReturn(1);
        when(recitationAmenMapper.existsActiveByCheckInIdAndMemberId(CHECK_IN_ID, LOGIN_MEMBER_ID)).thenReturn(true);

        AmenResponse response = recitationAmenService.addAmen(CHECK_IN_ID, LOGIN_MEMBER_ID);

        verify(recitationAmenMapper).insert(CHECK_IN_ID, LOGIN_MEMBER_ID);
        assertTrue(response.amenedByMe());
    }

    @Test
    void addAmenInsertsWhenNoExistingRow() {
        stubActiveRoomMember();
        stubCheckInTarget();
        when(recitationAmenMapper.findByCheckInIdAndMemberId(CHECK_IN_ID, LOGIN_MEMBER_ID)).thenReturn(null);
        when(recitationAmenMapper.countActiveByCheckInId(CHECK_IN_ID)).thenReturn(1);
        when(recitationAmenMapper.existsActiveByCheckInIdAndMemberId(CHECK_IN_ID, LOGIN_MEMBER_ID)).thenReturn(true);

        AmenResponse response = recitationAmenService.addAmen(CHECK_IN_ID, LOGIN_MEMBER_ID);

        verify(recitationAmenMapper).insert(CHECK_IN_ID, LOGIN_MEMBER_ID);
        assertEquals(CHECK_IN_ID, response.checkInId());
        assertEquals(1, response.amenCount());
        assertTrue(response.amenedByMe());
    }

    @Test
    void addAmenActivatesWhenExistingInactiveRow() {
        stubActiveRoomMember();
        stubCheckInTarget();
        RecitationAmen inactiveAmen = new RecitationAmen();
        inactiveAmen.setStatus("N");
        when(recitationAmenMapper.findByCheckInIdAndMemberId(CHECK_IN_ID, LOGIN_MEMBER_ID)).thenReturn(inactiveAmen);
        when(recitationAmenMapper.countActiveByCheckInId(CHECK_IN_ID)).thenReturn(1);
        when(recitationAmenMapper.existsActiveByCheckInIdAndMemberId(CHECK_IN_ID, LOGIN_MEMBER_ID)).thenReturn(true);

        AmenResponse response = recitationAmenService.addAmen(CHECK_IN_ID, LOGIN_MEMBER_ID);

        verify(recitationAmenMapper).activate(CHECK_IN_ID, LOGIN_MEMBER_ID);
        verify(recitationAmenMapper, never()).insert(CHECK_IN_ID, LOGIN_MEMBER_ID);
        assertTrue(response.amenedByMe());
    }

    @Test
    void addAmenIsIdempotentWhenAlreadyActive() {
        stubActiveRoomMember();
        stubCheckInTarget();
        RecitationAmen activeAmen = new RecitationAmen();
        activeAmen.setStatus("Y");
        when(recitationAmenMapper.findByCheckInIdAndMemberId(CHECK_IN_ID, LOGIN_MEMBER_ID)).thenReturn(activeAmen);
        when(recitationAmenMapper.countActiveByCheckInId(CHECK_IN_ID)).thenReturn(1);
        when(recitationAmenMapper.existsActiveByCheckInIdAndMemberId(CHECK_IN_ID, LOGIN_MEMBER_ID)).thenReturn(true);

        AmenResponse response = recitationAmenService.addAmen(CHECK_IN_ID, LOGIN_MEMBER_ID);

        verify(recitationAmenMapper, never()).insert(CHECK_IN_ID, LOGIN_MEMBER_ID);
        verify(recitationAmenMapper, never()).activate(CHECK_IN_ID, LOGIN_MEMBER_ID);
        assertTrue(response.amenedByMe());
    }

    @Test
    void cancelAmenDeactivatesWhenActiveRowExists() {
        stubActiveRoomMember();
        stubCheckInTarget();
        when(recitationAmenMapper.existsActiveByCheckInIdAndMemberId(CHECK_IN_ID, LOGIN_MEMBER_ID))
                .thenReturn(true, false);
        when(recitationAmenMapper.countActiveByCheckInId(CHECK_IN_ID)).thenReturn(0);

        AmenResponse response = recitationAmenService.cancelAmen(CHECK_IN_ID, LOGIN_MEMBER_ID);

        verify(recitationAmenMapper).deactivate(CHECK_IN_ID, LOGIN_MEMBER_ID);
        assertEquals(0, response.amenCount());
        assertFalse(response.amenedByMe());
    }

    @Test
    void cancelAmenIsIdempotentWhenNoActiveRow() {
        stubActiveRoomMember();
        stubCheckInTarget();
        when(recitationAmenMapper.existsActiveByCheckInIdAndMemberId(CHECK_IN_ID, LOGIN_MEMBER_ID)).thenReturn(false);
        when(recitationAmenMapper.countActiveByCheckInId(CHECK_IN_ID)).thenReturn(0);

        AmenResponse response = recitationAmenService.cancelAmen(CHECK_IN_ID, LOGIN_MEMBER_ID);

        verify(recitationAmenMapper, never()).deactivate(CHECK_IN_ID, LOGIN_MEMBER_ID);
        assertFalse(response.amenedByMe());
    }

    private void stubCheckInTarget() {
        when(recitationCheckInMapper.findTargetByCheckInId(CHECK_IN_ID))
                .thenReturn(new CheckInTarget(CHECK_IN_ID, ROOM_ID, AUTHOR_ID, "Y"));
    }

    private void stubActiveRoomMember() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(activeRoom());
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, LOGIN_MEMBER_ID)).thenReturn(activeMember());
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
        member.setMemberId(LOGIN_MEMBER_ID);
        member.setStatus("Y");
        return member;
    }
}
