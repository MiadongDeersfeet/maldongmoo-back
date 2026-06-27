package com.maldongmu.api.room.service;

import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.push.service.PushNotificationService;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.domain.RoomInvite;
import com.maldongmu.api.room.domain.RoomMember;
import com.maldongmu.api.room.dto.CreateRoomCommand;
import com.maldongmu.api.room.dto.CreateRoomResult;
import com.maldongmu.api.room.dto.EncourageRoomMemberResponse;
import com.maldongmu.api.room.dto.JoinRoomResponse;
import com.maldongmu.api.room.dto.KickRoomMemberResponse;
import com.maldongmu.api.room.dto.LeaveRoomResponse;
import com.maldongmu.api.room.dto.MyRoomResponse;
import com.maldongmu.api.room.dto.RoomDetailResponse;
import com.maldongmu.api.room.dto.RoomMemberResponse;

import java.util.Collections;
import java.util.List;
import com.maldongmu.api.room.mapper.RoomInviteMapper;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import com.maldongmu.api.room.support.InviteCodeGenerator;
import com.maldongmu.api.room.websocket.RoomEventPublisher;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RoomService {

    private static final Logger log = LoggerFactory.getLogger(RoomService.class);
    private static final String LEADER_ROLE = "LEADER";
    private static final String MEMBER_ROLE = "MEMBER";
    private static final int DEFAULT_MEMBER_LIMIT = 10;
    private static final int MAX_ROOM_NAME_LENGTH = 100;
    private static final int MAX_INVITE_CODE_LENGTH = 8;
    private static final int MAX_INVITE_CODE_ATTEMPTS = 5;

    private final RoomMapper roomMapper;
    private final RoomMemberMapper roomMemberMapper;
    private final RoomInviteMapper roomInviteMapper;
    private final InviteCodeGenerator inviteCodeGenerator;
    private final RoomEventPublisher roomEventPublisher;
    private final RoomUnreadService roomUnreadService;
    private final PushNotificationService pushNotificationService;

    public List<MyRoomResponse> getMyRooms(Long memberId) {
        if (memberId == null) {
            throw new BusinessException(ErrorCode.ROOM_LIST_INVALID_REQUEST);
        }

        List<MyRoomResponse> rooms = roomMapper.findMyActiveRooms(memberId);
        if (rooms == null || rooms.isEmpty()) {
            return Collections.emptyList();
        }
        return roomUnreadService.enrichMyRooms(rooms, memberId);
    }

    public RoomDetailResponse getRoomDetail(Long roomId, Long memberId) {
        if (roomId == null || memberId == null) {
            throw new BusinessException(ErrorCode.ROOM_DETAIL_INVALID_REQUEST);
        }

        RoomDetailResponse roomDetail = roomMapper.findActiveRoomDetailForMember(roomId, memberId);
        if (roomDetail == null) {
            throw new BusinessException(ErrorCode.ROOM_ACCESS_DENIED);
        }

        return roomDetail;
    }

    public List<RoomMemberResponse> getRoomMembers(Long roomId, Long memberId) {
        if (roomId == null || memberId == null) {
            throw new BusinessException(ErrorCode.ROOM_MEMBER_LIST_INVALID_REQUEST);
        }

        if (roomMemberMapper.findActiveByRoomIdAndMemberId(roomId, memberId) == null) {
            throw new BusinessException(ErrorCode.ROOM_ACCESS_DENIED);
        }

        Room room = roomMapper.findById(roomId);
        if (room == null || !"Y".equals(room.getStatus()) || room.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.ROOM_NOT_FOUND);
        }

        List<RoomMemberResponse> members = roomMemberMapper.findActiveMembersByRoomId(roomId);
        if (members == null || members.isEmpty()) {
            return Collections.emptyList();
        }
        return members;
    }

    @Transactional
    public LeaveRoomResponse leaveRoom(Long roomId, Long memberId) {
        if (roomId == null || memberId == null) {
            throw new BusinessException(ErrorCode.ROOM_LEAVE_INVALID_REQUEST);
        }

        Room room = roomMapper.findById(roomId);
        if (room == null || !"Y".equals(room.getStatus()) || room.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.ROOM_NOT_FOUND);
        }

        RoomMember roomMember = roomMemberMapper.findActiveByRoomIdAndMemberId(roomId, memberId);
        if (roomMember == null) {
            throw new BusinessException(ErrorCode.ROOM_ACCESS_DENIED);
        }

        int activeMemberCount = roomMemberMapper.countActiveMembersByRoomId(roomId);

        if (LEADER_ROLE.equals(roomMember.getRoomRole()) && activeMemberCount > 1) {
            throw new BusinessException(ErrorCode.ROOM_LEADER_CANNOT_LEAVE);
        }

        int affectedRows = roomMemberMapper.leaveRoomMember(roomId, memberId);
        if (affectedRows != 1) {
            throw new BusinessException(ErrorCode.ROOM_LEAVE_FAILED);
        }

        boolean roomClosed = LEADER_ROLE.equals(roomMember.getRoomRole()) && activeMemberCount == 1;
        deactivateRoomIfLastLeaderLeaves(roomId, roomMember, activeMemberCount);

        if (roomClosed) {
            roomEventPublisher.publishRoomClosed(roomId, memberId);
        } else {
            roomEventPublisher.publishRoomMemberLeft(roomId, memberId);
        }

        return new LeaveRoomResponse(roomId, memberId, true);
    }

    @Transactional
    public KickRoomMemberResponse kickRoomMember(Long roomId, Long actorMemberId, Long targetMemberId) {
        if (roomId == null || actorMemberId == null || targetMemberId == null) {
            throw new BusinessException(ErrorCode.ROOM_KICK_INVALID_REQUEST);
        }
        if (actorMemberId.equals(targetMemberId)) {
            throw new BusinessException(ErrorCode.ROOM_KICK_CANNOT_TARGET_SELF);
        }

        Room room = roomMapper.findById(roomId);
        if (room == null || !"Y".equals(room.getStatus()) || room.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.ROOM_NOT_FOUND);
        }

        RoomMember actor = roomMemberMapper.findActiveByRoomIdAndMemberId(roomId, actorMemberId);
        if (actor == null) {
            throw new BusinessException(ErrorCode.ROOM_ACCESS_DENIED);
        }
        if (!LEADER_ROLE.equals(actor.getRoomRole())) {
            throw new BusinessException(ErrorCode.ROOM_KICK_PERMISSION_DENIED);
        }

        RoomMember target = roomMemberMapper.findActiveByRoomIdAndMemberId(roomId, targetMemberId);
        if (target == null) {
            throw new BusinessException(ErrorCode.ROOM_KICK_TARGET_NOT_FOUND);
        }
        if (LEADER_ROLE.equals(target.getRoomRole())) {
            throw new BusinessException(ErrorCode.ROOM_KICK_CANNOT_TARGET_LEADER);
        }

        int affectedRows = roomMemberMapper.leaveRoomMember(roomId, targetMemberId);
        if (affectedRows != 1) {
            throw new BusinessException(ErrorCode.ROOM_KICK_FAILED);
        }

        roomEventPublisher.publishRoomMemberLeft(roomId, targetMemberId);
        return new KickRoomMemberResponse(roomId, targetMemberId, true);
    }

    public EncourageRoomMemberResponse encourageRoomMember(Long roomId, Long actorMemberId, Long targetMemberId) {
        if (roomId == null || actorMemberId == null || targetMemberId == null) {
            throw new BusinessException(ErrorCode.ROOM_ENCOURAGE_INVALID_REQUEST);
        }
        if (actorMemberId.equals(targetMemberId)) {
            throw new BusinessException(ErrorCode.ROOM_ENCOURAGE_CANNOT_TARGET_SELF);
        }

        Room room = roomMapper.findById(roomId);
        if (room == null || !"Y".equals(room.getStatus()) || room.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.ROOM_NOT_FOUND);
        }

        if (roomMemberMapper.findActiveByRoomIdAndMemberId(roomId, actorMemberId) == null) {
            throw new BusinessException(ErrorCode.ROOM_ACCESS_DENIED);
        }

        RoomMember target = roomMemberMapper.findActiveByRoomIdAndMemberId(roomId, targetMemberId);
        if (target == null) {
            throw new BusinessException(ErrorCode.ROOM_ENCOURAGE_TARGET_NOT_FOUND);
        }

        pushNotificationService.sendEncouragePush(roomId, actorMemberId, targetMemberId);

        return new EncourageRoomMemberResponse(roomId, targetMemberId, true);
    }

    private void deactivateRoomIfLastLeaderLeaves(Long roomId, RoomMember roomMember, int activeMemberCount) {
        if (!LEADER_ROLE.equals(roomMember.getRoomRole()) || activeMemberCount != 1) {
            return;
        }

        int deactivatedRows = roomMapper.deactivateRoom(roomId);
        if (deactivatedRows != 1) {
            throw new BusinessException(ErrorCode.ROOM_LEAVE_FAILED);
        }
    }

    @Transactional
    public JoinRoomResponse joinRoom(Long memberId, String inviteCode) {
        if (memberId == null) {
            throw new BusinessException(ErrorCode.ROOM_JOIN_INVALID_REQUEST);
        }
        if (inviteCode == null || inviteCode.isBlank()) {
            throw new BusinessException(ErrorCode.ROOM_JOIN_INVALID_REQUEST);
        }

        String normalizedInviteCode = inviteCode.trim();
        if (normalizedInviteCode.length() > MAX_INVITE_CODE_LENGTH) {
            throw new BusinessException(ErrorCode.ROOM_JOIN_INVALID_REQUEST);
        }

        RoomInvite roomInvite = roomInviteMapper.findActiveByInviteCode(normalizedInviteCode);
        if (roomInvite == null) {
            throw new BusinessException(ErrorCode.ROOM_INVITE_CODE_NOT_FOUND);
        }

        Room room = roomMapper.findById(roomInvite.getRoomId());
        if (room == null || !"Y".equals(room.getStatus()) || room.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.ROOM_NOT_FOUND);
        }

        if (roomMemberMapper.findActiveByRoomIdAndMemberId(room.getRoomId(), memberId) != null) {
            throw new BusinessException(ErrorCode.ROOM_ALREADY_JOINED);
        }

        int memberCount = roomMemberMapper.countActiveMembersByRoomId(room.getRoomId());
        if (memberCount >= room.getMemberLimit()) {
            throw new BusinessException(ErrorCode.ROOM_MEMBER_LIMIT_EXCEEDED);
        }

        RoomMember existingMembership = roomMemberMapper.findByRoomIdAndMemberId(room.getRoomId(), memberId);
        if (existingMembership != null) {
            int reactivatedRows = roomMemberMapper.reactivateRoomMember(
                    room.getRoomId(),
                    memberId,
                    MEMBER_ROLE
            );
            if (reactivatedRows != 1) {
                throw new BusinessException(ErrorCode.ROOM_JOIN_FAILED);
            }
        } else {
            RoomMember roomMember = new RoomMember();
            roomMember.setRoomId(room.getRoomId());
            roomMember.setMemberId(memberId);
            roomMember.setRoomRole(MEMBER_ROLE);

            int roomMemberAffectedRows = roomMemberMapper.insert(roomMember);
            if (roomMemberAffectedRows != 1 || roomMember.getRoomMemberId() == null) {
                throw new BusinessException(ErrorCode.ROOM_JOIN_FAILED);
            }
        }

        int inviteAffectedRows = roomInviteMapper.increaseUseCount(roomInvite.getInviteId());
        if (inviteAffectedRows != 1) {
            throw new BusinessException(ErrorCode.ROOM_JOIN_FAILED);
        }

        return new JoinRoomResponse(
                room.getRoomId(),
                room.getRoomName(),
                MEMBER_ROLE,
                memberCount + 1
        );
    }

    @Transactional
    public CreateRoomResult createRoom(CreateRoomCommand command) {
        Long leaderId = command.leaderId();
        String roomName = command.roomName();
        int memberLimit = resolveMemberLimit(command.memberLimit());

        validateCommand(leaderId, roomName, memberLimit);

        Room room = new Room();
        room.setRoomName(roomName.trim());
        room.setLeaderId(leaderId);
        room.setMemberLimit(memberLimit);

        int roomAffectedRows = roomMapper.insert(room);
        if (roomAffectedRows != 1 || room.getRoomId() == null) {
            throw new BusinessException(ErrorCode.ROOM_CREATE_FAILED);
        }

        RoomMember roomMember = new RoomMember();
        roomMember.setRoomId(room.getRoomId());
        roomMember.setMemberId(leaderId);
        roomMember.setRoomRole(LEADER_ROLE);

        int roomMemberAffectedRows = roomMemberMapper.insert(roomMember);
        if (roomMemberAffectedRows != 1 || roomMember.getRoomMemberId() == null) {
            throw new BusinessException(ErrorCode.ROOM_CREATE_FAILED);
        }

        String inviteCode = insertUniqueInvite(room.getRoomId(), leaderId);

        return new CreateRoomResult(
                room.getRoomId(),
                room.getRoomName(),
                leaderId,
                memberLimit,
                inviteCode
        );
    }

    private void validateCommand(Long leaderId, String roomName, int memberLimit) {
        if (leaderId == null) {
            throw new BusinessException(ErrorCode.ROOM_CREATE_INVALID_REQUEST);
        }
        if (roomName == null || roomName.isBlank()) {
            throw new BusinessException(ErrorCode.ROOM_CREATE_INVALID_REQUEST);
        }
        if (roomName.trim().length() > MAX_ROOM_NAME_LENGTH) {
            throw new BusinessException(ErrorCode.ROOM_CREATE_INVALID_REQUEST);
        }
        if (memberLimit < 1) {
            throw new BusinessException(ErrorCode.ROOM_CREATE_INVALID_REQUEST);
        }
    }

    private int resolveMemberLimit(Integer memberLimit) {
        if (memberLimit == null) {
            return DEFAULT_MEMBER_LIMIT;
        }
        return memberLimit;
    }

    private String insertUniqueInvite(Long roomId, Long createdBy) {
        for (int attempt = 0; attempt < MAX_INVITE_CODE_ATTEMPTS; attempt++) {
            String inviteCode = inviteCodeGenerator.generate();
            if (roomInviteMapper.findActiveByInviteCode(inviteCode) != null) {
                continue;
            }

            RoomInvite roomInvite = new RoomInvite();
            roomInvite.setRoomId(roomId);
            roomInvite.setInviteCode(inviteCode);
            roomInvite.setCreatedBy(createdBy);

            try {
                int affectedRows = roomInviteMapper.insert(roomInvite);
                if (affectedRows == 1 && roomInvite.getInviteId() != null) {
                    return inviteCode;
                }
            } catch (DuplicateKeyException exception) {
                // UK_TB_ROOM_INVITE_CODE race: retry with a new code.
            }
        }

        throw new BusinessException(ErrorCode.INVITE_CODE_GENERATION_FAILED);
    }
}
