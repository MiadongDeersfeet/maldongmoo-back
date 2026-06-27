package com.maldongmu.api.room.service;

import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.member.domain.Member;
import com.maldongmu.api.member.mapper.MemberMapper;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.domain.RoomInvite;
import com.maldongmu.api.room.domain.RoomMember;
import com.maldongmu.api.room.dto.CreateRoomCommand;
import com.maldongmu.api.room.dto.CreateRoomResult;
import com.maldongmu.api.room.dto.JoinRoomResponse;
import com.maldongmu.api.room.dto.LeaveRoomResponse;
import com.maldongmu.api.room.dto.MyRoomResponse;
import com.maldongmu.api.room.dto.RoomDetailResponse;
import com.maldongmu.api.room.dto.RoomMemberResponse;
import com.maldongmu.api.room.mapper.RoomInviteMapper;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import com.maldongmu.api.room.support.InviteCodeGenerator;
import com.maldongmu.api.room.websocket.RoomEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    private static final Long LEADER_ID = 1L;
    private static final Long JOINER_ID = 2L;
    private static final Long ROOM_ID = 100L;
    private static final Long INVITE_ID = 300L;
    private static final String ROOM_NAME = "요한복음 암송방";
    private static final String INVITE_CODE = "A7K9Q2MX";

    @Mock
    private RoomMapper roomMapper;

    @Mock
    private RoomMemberMapper roomMemberMapper;

    @Mock
    private RoomInviteMapper roomInviteMapper;

    @Mock
    private InviteCodeGenerator inviteCodeGenerator;

    @Mock
    private RoomEventPublisher roomEventPublisher;

    @Mock
    private RoomUnreadService roomUnreadService;

    @InjectMocks
    private RoomService roomService;

    @Test
    void createRoomInsertsRoomMemberAndInvite() {
        stubSuccessfulInserts();

        CreateRoomResult result = roomService.createRoom(new CreateRoomCommand(LEADER_ID, ROOM_NAME, 10));

        assertEquals(100L, result.roomId());
        assertEquals(ROOM_NAME, result.roomName());
        assertEquals(LEADER_ID, result.leaderId());
        assertEquals(10, result.memberLimit());
        assertEquals(INVITE_CODE, result.inviteCode());

        verify(roomMapper).insert(any(Room.class));
        verify(roomMemberMapper).insert(any(RoomMember.class));
        verify(roomInviteMapper).insert(any(RoomInvite.class));

        ArgumentCaptor<RoomMember> roomMemberCaptor = ArgumentCaptor.forClass(RoomMember.class);
        verify(roomMemberMapper).insert(roomMemberCaptor.capture());
        assertEquals("LEADER", roomMemberCaptor.getValue().getRoomRole());
        assertEquals(LEADER_ID, roomMemberCaptor.getValue().getMemberId());
        assertEquals(100L, roomMemberCaptor.getValue().getRoomId());
    }

    @Test
    void createRoomUsesDefaultMemberLimitWhenNull() {
        stubSuccessfulInserts();

        CreateRoomResult result = roomService.createRoom(new CreateRoomCommand(LEADER_ID, ROOM_NAME, null));

        assertEquals(10, result.memberLimit());

        ArgumentCaptor<Room> roomCaptor = ArgumentCaptor.forClass(Room.class);
        verify(roomMapper).insert(roomCaptor.capture());
        assertEquals(10, roomCaptor.getValue().getMemberLimit());
    }

    @Test
    void createRoomRejectsNullLeaderId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.createRoom(new CreateRoomCommand(null, ROOM_NAME, 10))
        );

        assertEquals(ErrorCode.ROOM_CREATE_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void getMyRoomsRejectsNullMemberId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.getMyRooms(null)
        );

        assertEquals(ErrorCode.ROOM_LIST_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void getMyRoomsReturnsEmptyListWhenNoRooms() {
        when(roomMapper.findMyActiveRooms(LEADER_ID)).thenReturn(Collections.emptyList());

        List<MyRoomResponse> rooms = roomService.getMyRooms(LEADER_ID);

        assertTrue(rooms.isEmpty());
    }

    @Test
    void getMyRoomsReturnsMapperResults() {
        LocalDateTime joinedAt = LocalDateTime.of(2026, 6, 21, 1, 0, 0);
        MyRoomResponse room = new MyRoomResponse(
                33L, ROOM_NAME, LEADER_ID, 10, 1, "LEADER", joinedAt, INVITE_CODE, 0, 0, false
        );
        when(roomMapper.findMyActiveRooms(LEADER_ID)).thenReturn(List.of(room));
        when(roomUnreadService.enrichMyRooms(List.of(room), LEADER_ID)).thenReturn(List.of(room));

        List<MyRoomResponse> rooms = roomService.getMyRooms(LEADER_ID);

        assertEquals(1, rooms.size());
        assertEquals(INVITE_CODE, rooms.getFirst().inviteCode());
    }

    @Test
    void getRoomDetailRejectsNullRoomId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.getRoomDetail(null, LEADER_ID)
        );

        assertEquals(ErrorCode.ROOM_DETAIL_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void getRoomDetailRejectsNullMemberId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.getRoomDetail(33L, null)
        );

        assertEquals(ErrorCode.ROOM_DETAIL_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void getRoomDetailRejectsWhenRoomIsInaccessible() {
        when(roomMapper.findActiveRoomDetailForMember(33L, LEADER_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.getRoomDetail(33L, LEADER_ID)
        );

        assertEquals(ErrorCode.ROOM_ACCESS_DENIED, exception.getErrorCode());
    }

    @Test
    void getRoomDetailReturnsMapperResult() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 6, 21, 1, 0, 0);
        RoomDetailResponse roomDetail = new RoomDetailResponse(
                33L, ROOM_NAME, LEADER_ID, 10, 1, "LEADER", INVITE_CODE, createdAt
        );
        when(roomMapper.findActiveRoomDetailForMember(33L, LEADER_ID)).thenReturn(roomDetail);

        RoomDetailResponse result = roomService.getRoomDetail(33L, LEADER_ID);

        assertEquals(INVITE_CODE, result.inviteCode());
        assertEquals(ROOM_NAME, result.roomName());
    }

    @Test
    void getRoomMembersRejectsNullRoomId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.getRoomMembers(null, LEADER_ID)
        );

        assertEquals(ErrorCode.ROOM_MEMBER_LIST_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void getRoomMembersRejectsNullMemberId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.getRoomMembers(ROOM_ID, null)
        );

        assertEquals(ErrorCode.ROOM_MEMBER_LIST_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void getRoomMembersRejectsWhenCallerIsNotActiveMember() {
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, JOINER_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.getRoomMembers(ROOM_ID, JOINER_ID)
        );

        assertEquals(ErrorCode.ROOM_ACCESS_DENIED, exception.getErrorCode());
    }

    @Test
    void getRoomMembersRejectsInactiveRoom() {
        RoomMember activeMembership = new RoomMember();
        Room inactiveRoom = stubActiveRoom();
        inactiveRoom.setStatus("N");

        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, LEADER_ID)).thenReturn(activeMembership);
        when(roomMapper.findById(ROOM_ID)).thenReturn(inactiveRoom);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.getRoomMembers(ROOM_ID, LEADER_ID)
        );

        assertEquals(ErrorCode.ROOM_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    void getRoomMembersReturnsMemberList() {
        RoomMember activeMembership = new RoomMember();
        LocalDateTime joinedAt = LocalDateTime.of(2026, 6, 21, 1, 21, 0);
        RoomMemberResponse memberResponse = new RoomMemberResponse(
                LEADER_ID, "카카오 닉네임", null, "LEADER", joinedAt
        );

        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, LEADER_ID)).thenReturn(activeMembership);
        when(roomMapper.findById(ROOM_ID)).thenReturn(stubActiveRoom());
        when(roomMemberMapper.findActiveMembersByRoomId(ROOM_ID)).thenReturn(List.of(memberResponse));

        List<RoomMemberResponse> members = roomService.getRoomMembers(ROOM_ID, LEADER_ID);

        assertEquals(1, members.size());
        assertEquals("LEADER", members.getFirst().roomRole());
        assertEquals("카카오 닉네임", members.getFirst().memberName());
    }

    @Test
    void createRoomRejectsBlankRoomName() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.createRoom(new CreateRoomCommand(LEADER_ID, "   ", 10))
        );

        assertEquals(ErrorCode.ROOM_CREATE_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void createRoomRejectsMemberLimitBelowOne() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.createRoom(new CreateRoomCommand(LEADER_ID, ROOM_NAME, 0))
        );

        assertEquals(ErrorCode.ROOM_CREATE_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void createRoomRetriesWhenInviteCodeAlreadyExists() {
        when(inviteCodeGenerator.generate()).thenReturn("DUPLICATE1", INVITE_CODE);
        when(roomInviteMapper.findActiveByInviteCode("DUPLICATE1")).thenReturn(new RoomInvite());
        when(roomInviteMapper.findActiveByInviteCode(INVITE_CODE)).thenReturn(null);
        stubRoomAndMemberInserts();
        when(roomInviteMapper.insert(any(RoomInvite.class))).thenAnswer(invocation -> {
            RoomInvite roomInvite = invocation.getArgument(0);
            roomInvite.setInviteId(300L);
            return 1;
        });

        CreateRoomResult result = roomService.createRoom(new CreateRoomCommand(LEADER_ID, ROOM_NAME, 10));

        assertEquals(INVITE_CODE, result.inviteCode());
        verify(inviteCodeGenerator, times(2)).generate();
    }

    @Test
    void createRoomFailsWhenInviteCodeCannotBeGenerated() {
        when(inviteCodeGenerator.generate()).thenReturn("DUPLICATE1");
        when(roomInviteMapper.findActiveByInviteCode("DUPLICATE1")).thenReturn(new RoomInvite());
        stubRoomAndMemberInserts();

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.createRoom(new CreateRoomCommand(LEADER_ID, ROOM_NAME, 10))
        );

        assertEquals(ErrorCode.INVITE_CODE_GENERATION_FAILED, exception.getErrorCode());
        verify(inviteCodeGenerator, times(5)).generate();
    }

    @Test
    void joinRoomRejectsNullMemberId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.joinRoom(null, INVITE_CODE)
        );

        assertEquals(ErrorCode.ROOM_JOIN_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void joinRoomRejectsBlankInviteCode() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.joinRoom(JOINER_ID, "   ")
        );

        assertEquals(ErrorCode.ROOM_JOIN_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void joinRoomRejectsInviteCodeNotFound() {
        when(roomInviteMapper.findActiveByInviteCode(INVITE_CODE)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.joinRoom(JOINER_ID, INVITE_CODE)
        );

        assertEquals(ErrorCode.ROOM_INVITE_CODE_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    void joinRoomRejectsInactiveRoom() {
        RoomInvite roomInvite = stubActiveInvite();
        Room inactiveRoom = stubActiveRoom();
        inactiveRoom.setStatus("N");

        when(roomInviteMapper.findActiveByInviteCode(INVITE_CODE)).thenReturn(roomInvite);
        when(roomMapper.findById(ROOM_ID)).thenReturn(inactiveRoom);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.joinRoom(JOINER_ID, INVITE_CODE)
        );

        assertEquals(ErrorCode.ROOM_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    void joinRoomRejectsAlreadyJoinedMember() {
        RoomInvite roomInvite = stubActiveInvite();
        Room room = stubActiveRoom();
        RoomMember existingMember = new RoomMember();

        when(roomInviteMapper.findActiveByInviteCode(INVITE_CODE)).thenReturn(roomInvite);
        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, LEADER_ID)).thenReturn(existingMember);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.joinRoom(LEADER_ID, INVITE_CODE)
        );

        assertEquals(ErrorCode.ROOM_ALREADY_JOINED, exception.getErrorCode());
    }

    @Test
    void joinRoomRejectsWhenMemberLimitExceeded() {
        RoomInvite roomInvite = stubActiveInvite();
        Room room = stubActiveRoom();
        room.setMemberLimit(1);

        when(roomInviteMapper.findActiveByInviteCode(INVITE_CODE)).thenReturn(roomInvite);
        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, JOINER_ID)).thenReturn(null);
        when(roomMemberMapper.countActiveMembersByRoomId(ROOM_ID)).thenReturn(1);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.joinRoom(JOINER_ID, INVITE_CODE)
        );

        assertEquals(ErrorCode.ROOM_MEMBER_LIMIT_EXCEEDED, exception.getErrorCode());
    }

    @Test
    void joinRoomInsertsMemberAndIncreasesInviteUseCount() {
        RoomInvite roomInvite = stubActiveInvite();
        Room room = stubActiveRoom();

        when(roomInviteMapper.findActiveByInviteCode(INVITE_CODE)).thenReturn(roomInvite);
        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, JOINER_ID)).thenReturn(null);
        when(roomMemberMapper.countActiveMembersByRoomId(ROOM_ID)).thenReturn(1);
        when(roomMemberMapper.insert(any(RoomMember.class))).thenAnswer(invocation -> {
            RoomMember roomMember = invocation.getArgument(0);
            roomMember.setRoomMemberId(400L);
            return 1;
        });
        when(roomInviteMapper.increaseUseCount(INVITE_ID)).thenReturn(1);

        JoinRoomResponse response = roomService.joinRoom(JOINER_ID, INVITE_CODE);

        assertEquals(ROOM_ID, response.roomId());
        assertEquals(ROOM_NAME, response.roomName());
        assertEquals("MEMBER", response.myRole());
        assertEquals(2, response.memberCount());

        ArgumentCaptor<RoomMember> roomMemberCaptor = ArgumentCaptor.forClass(RoomMember.class);
        verify(roomMemberMapper).insert(roomMemberCaptor.capture());
        assertEquals("MEMBER", roomMemberCaptor.getValue().getRoomRole());
        assertEquals(JOINER_ID, roomMemberCaptor.getValue().getMemberId());
        verify(roomInviteMapper).increaseUseCount(INVITE_ID);
    }

    @Test
    void joinRoomReactivatesInactiveMemberInsteadOfInserting() {
        RoomInvite roomInvite = stubActiveInvite();
        Room room = stubActiveRoom();
        RoomMember inactiveMember = new RoomMember();
        inactiveMember.setRoomMemberId(500L);
        inactiveMember.setRoomId(ROOM_ID);
        inactiveMember.setMemberId(JOINER_ID);
        inactiveMember.setRoomRole("MEMBER");
        inactiveMember.setStatus("N");

        when(roomInviteMapper.findActiveByInviteCode(INVITE_CODE)).thenReturn(roomInvite);
        when(roomMapper.findById(ROOM_ID)).thenReturn(room);
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, JOINER_ID)).thenReturn(null);
        when(roomMemberMapper.countActiveMembersByRoomId(ROOM_ID)).thenReturn(1);
        when(roomMemberMapper.findByRoomIdAndMemberId(ROOM_ID, JOINER_ID)).thenReturn(inactiveMember);
        when(roomMemberMapper.reactivateRoomMember(ROOM_ID, JOINER_ID, "MEMBER")).thenReturn(1);
        when(roomInviteMapper.increaseUseCount(INVITE_ID)).thenReturn(1);

        JoinRoomResponse response = roomService.joinRoom(JOINER_ID, INVITE_CODE);

        assertEquals(ROOM_ID, response.roomId());
        assertEquals("MEMBER", response.myRole());
        assertEquals(2, response.memberCount());

        verify(roomMemberMapper).reactivateRoomMember(ROOM_ID, JOINER_ID, "MEMBER");
        verify(roomMemberMapper, never()).insert(any(RoomMember.class));
        verify(roomInviteMapper).increaseUseCount(INVITE_ID);
    }

    @Test
    void leaveRoomRejectsNullRoomId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.leaveRoom(null, JOINER_ID)
        );

        assertEquals(ErrorCode.ROOM_LEAVE_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void leaveRoomRejectsNullMemberId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.leaveRoom(ROOM_ID, null)
        );

        assertEquals(ErrorCode.ROOM_LEAVE_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void leaveRoomRejectsInactiveRoom() {
        Room inactiveRoom = stubActiveRoom();
        inactiveRoom.setStatus("N");

        when(roomMapper.findById(ROOM_ID)).thenReturn(inactiveRoom);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.leaveRoom(ROOM_ID, JOINER_ID)
        );

        assertEquals(ErrorCode.ROOM_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    void leaveRoomRejectsWhenCallerIsNotActiveMember() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(stubActiveRoom());
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, JOINER_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.leaveRoom(ROOM_ID, JOINER_ID)
        );

        assertEquals(ErrorCode.ROOM_ACCESS_DENIED, exception.getErrorCode());
    }

    @Test
    void leaveRoomRejectsLeaderWhenOtherMembersExist() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(stubActiveRoom());
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, LEADER_ID))
                .thenReturn(stubActiveRoomMember(LEADER_ID, "LEADER"));
        when(roomMemberMapper.countActiveMembersByRoomId(ROOM_ID)).thenReturn(2);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.leaveRoom(ROOM_ID, LEADER_ID)
        );

        assertEquals(ErrorCode.ROOM_LEADER_CANNOT_LEAVE, exception.getErrorCode());
        verify(roomMemberMapper, never()).leaveRoomMember(eq(ROOM_ID), eq(LEADER_ID));
        verify(roomMapper, never()).deactivateRoom(ROOM_ID);
    }

    @Test
    void leaveRoomAllowsLeaderWhenAlone() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(stubActiveRoom());
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, LEADER_ID))
                .thenReturn(stubActiveRoomMember(LEADER_ID, "LEADER"));
        when(roomMemberMapper.countActiveMembersByRoomId(ROOM_ID)).thenReturn(1);
        when(roomMemberMapper.leaveRoomMember(ROOM_ID, LEADER_ID)).thenReturn(1);
        when(roomMapper.deactivateRoom(ROOM_ID)).thenReturn(1);

        LeaveRoomResponse response = roomService.leaveRoom(ROOM_ID, LEADER_ID);

        assertEquals(true, response.left());
        verify(roomMemberMapper).leaveRoomMember(ROOM_ID, LEADER_ID);
        verify(roomMapper).deactivateRoom(ROOM_ID);
    }

    @Test
    void leaveRoomFailsWhenRoomDeactivationFailsForSoloLeader() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(stubActiveRoom());
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, LEADER_ID))
                .thenReturn(stubActiveRoomMember(LEADER_ID, "LEADER"));
        when(roomMemberMapper.countActiveMembersByRoomId(ROOM_ID)).thenReturn(1);
        when(roomMemberMapper.leaveRoomMember(ROOM_ID, LEADER_ID)).thenReturn(1);
        when(roomMapper.deactivateRoom(ROOM_ID)).thenReturn(0);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.leaveRoom(ROOM_ID, LEADER_ID)
        );

        assertEquals(ErrorCode.ROOM_LEAVE_FAILED, exception.getErrorCode());
    }

    @Test
    void leaveRoomLeavesMemberSuccessfully() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(stubActiveRoom());
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, JOINER_ID))
                .thenReturn(stubActiveRoomMember(JOINER_ID, "MEMBER"));
        when(roomMemberMapper.countActiveMembersByRoomId(ROOM_ID)).thenReturn(2);
        when(roomMemberMapper.leaveRoomMember(ROOM_ID, JOINER_ID)).thenReturn(1);

        LeaveRoomResponse response = roomService.leaveRoom(ROOM_ID, JOINER_ID);

        assertEquals(ROOM_ID, response.roomId());
        assertEquals(JOINER_ID, response.memberId());
        assertEquals(true, response.left());
        verify(roomMemberMapper).leaveRoomMember(ROOM_ID, JOINER_ID);
        verify(roomMapper, never()).deactivateRoom(ROOM_ID);
    }

    @Test
    void leaveRoomLeavesSubLeaderSuccessfully() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(stubActiveRoom());
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, JOINER_ID))
                .thenReturn(stubActiveRoomMember(JOINER_ID, "SUB_LEADER"));
        when(roomMemberMapper.countActiveMembersByRoomId(ROOM_ID)).thenReturn(2);
        when(roomMemberMapper.leaveRoomMember(ROOM_ID, JOINER_ID)).thenReturn(1);

        LeaveRoomResponse response = roomService.leaveRoom(ROOM_ID, JOINER_ID);

        assertEquals(true, response.left());
        verify(roomMemberMapper).leaveRoomMember(ROOM_ID, JOINER_ID);
        verify(roomMapper, never()).deactivateRoom(ROOM_ID);
    }

    @Test
    void leaveRoomFailsWhenUpdateReturnsZero() {
        when(roomMapper.findById(ROOM_ID)).thenReturn(stubActiveRoom());
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, JOINER_ID))
                .thenReturn(stubActiveRoomMember(JOINER_ID, "MEMBER"));
        when(roomMemberMapper.countActiveMembersByRoomId(ROOM_ID)).thenReturn(2);
        when(roomMemberMapper.leaveRoomMember(ROOM_ID, JOINER_ID)).thenReturn(0);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> roomService.leaveRoom(ROOM_ID, JOINER_ID)
        );

        assertEquals(ErrorCode.ROOM_LEAVE_FAILED, exception.getErrorCode());
        verify(roomMapper, never()).deactivateRoom(ROOM_ID);
    }

    private RoomMember stubActiveRoomMember(Long memberId, String roomRole) {
        RoomMember roomMember = new RoomMember();
        roomMember.setRoomId(ROOM_ID);
        roomMember.setMemberId(memberId);
        roomMember.setRoomRole(roomRole);
        roomMember.setStatus("Y");
        return roomMember;
    }

    private Room stubActiveRoom() {
        Room room = new Room();
        room.setRoomId(ROOM_ID);
        room.setRoomName(ROOM_NAME);
        room.setLeaderId(LEADER_ID);
        room.setMemberLimit(10);
        room.setStatus("Y");
        room.setDeletedAt(null);
        return room;
    }

    private RoomInvite stubActiveInvite() {
        RoomInvite roomInvite = new RoomInvite();
        roomInvite.setInviteId(INVITE_ID);
        roomInvite.setRoomId(ROOM_ID);
        roomInvite.setInviteCode(INVITE_CODE);
        roomInvite.setStatus("Y");
        return roomInvite;
    }

    private void stubSuccessfulInserts() {
        when(inviteCodeGenerator.generate()).thenReturn(INVITE_CODE);
        when(roomInviteMapper.findActiveByInviteCode(INVITE_CODE)).thenReturn(null);
        stubRoomAndMemberInserts();
        when(roomInviteMapper.insert(any(RoomInvite.class))).thenAnswer(invocation -> {
            RoomInvite roomInvite = invocation.getArgument(0);
            roomInvite.setInviteId(300L);
            return 1;
        });
    }

    private void stubRoomAndMemberInserts() {
        when(roomMapper.insert(any(Room.class))).thenAnswer(invocation -> {
            Room room = invocation.getArgument(0);
            room.setRoomId(100L);
            return 1;
        });
        when(roomMemberMapper.insert(any(RoomMember.class))).thenAnswer(invocation -> {
            RoomMember roomMember = invocation.getArgument(0);
            roomMember.setRoomMemberId(200L);
            return 1;
        });
    }
}
