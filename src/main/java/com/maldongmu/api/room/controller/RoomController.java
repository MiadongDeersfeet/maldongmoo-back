package com.maldongmu.api.room.controller;

import com.maldongmu.api.auth.oauth.CustomOAuth2User;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.global.response.ApiResponse;
import com.maldongmu.api.global.session.SessionConstants;
import com.maldongmu.api.room.dto.CreateRoomCommand;
import com.maldongmu.api.room.dto.CreateRoomRequest;
import com.maldongmu.api.room.dto.CreateRoomResponse;
import com.maldongmu.api.room.dto.CreateRoomResult;
import com.maldongmu.api.room.dto.EncourageRoomMemberResponse;
import com.maldongmu.api.room.dto.JoinRoomRequest;
import com.maldongmu.api.room.dto.JoinRoomResponse;
import com.maldongmu.api.room.dto.KickRoomMemberResponse;
import com.maldongmu.api.room.dto.LeaveRoomResponse;
import com.maldongmu.api.room.dto.MyRoomResponse;
import com.maldongmu.api.room.dto.RoomDetailResponse;
import com.maldongmu.api.room.dto.RoomMemberResponse;
import com.maldongmu.api.room.service.RoomService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    @GetMapping
    public ApiResponse<List<MyRoomResponse>> getMyRooms(Authentication authentication, HttpSession session) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        List<MyRoomResponse> rooms = roomService.getMyRooms(memberId);
        return ApiResponse.success("참여 중인 암송방 목록을 조회했습니다.", rooms);
    }

    @GetMapping("/{roomId}")
    public ApiResponse<RoomDetailResponse> getRoomDetail(
            @PathVariable Long roomId,
            Authentication authentication,
            HttpSession session
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        RoomDetailResponse roomDetail = roomService.getRoomDetail(roomId, memberId);
        return ApiResponse.success("암송방 상세 정보를 조회했습니다.", roomDetail);
    }

    @GetMapping("/{roomId}/members")
    public ApiResponse<List<RoomMemberResponse>> getRoomMembers(
            @PathVariable Long roomId,
            Authentication authentication,
            HttpSession session
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        List<RoomMemberResponse> members = roomService.getRoomMembers(roomId, memberId);
        return ApiResponse.success("암송방 멤버 목록을 조회했습니다.", members);
    }

    @PostMapping
    public ApiResponse<CreateRoomResponse> createRoom(
            Authentication authentication,
            HttpSession session,
            @RequestBody CreateRoomRequest request
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);

        CreateRoomCommand command = new CreateRoomCommand(
                memberId,
                request.roomName(),
                request.memberLimit()
        );

        CreateRoomResult result = roomService.createRoom(command);
        return ApiResponse.success("암송방이 생성되었습니다.", CreateRoomResponse.from(result));
    }

    @PostMapping("/join")
    public ApiResponse<JoinRoomResponse> joinRoom(
            Authentication authentication,
            HttpSession session,
            @RequestBody JoinRoomRequest request
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        JoinRoomResponse result = roomService.joinRoom(memberId, request.inviteCode());
        return ApiResponse.success("암송방에 입장했습니다.", result);
    }

    @PostMapping("/{roomId}/leave")
    public ApiResponse<LeaveRoomResponse> leaveRoom(
            @PathVariable Long roomId,
            Authentication authentication,
            HttpSession session
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        LeaveRoomResponse result = roomService.leaveRoom(roomId, memberId);
        return ApiResponse.success("암송방에서 나갔습니다.", result);
    }

    @PostMapping("/{roomId}/members/{memberId}/kick")
    public ApiResponse<KickRoomMemberResponse> kickRoomMember(
            @PathVariable Long roomId,
            @PathVariable Long memberId,
            Authentication authentication,
            HttpSession session
    ) {
        Long actorMemberId = resolveLoggedInMemberId(authentication, session);
        KickRoomMemberResponse result = roomService.kickRoomMember(roomId, actorMemberId, memberId);
        return ApiResponse.success("멤버를 내보냈습니다.", result);
    }

    @PostMapping("/{roomId}/members/{memberId}/encourage")
    public ApiResponse<EncourageRoomMemberResponse> encourageRoomMember(
            @PathVariable Long roomId,
            @PathVariable Long memberId,
            Authentication authentication,
            HttpSession session
    ) {
        Long actorMemberId = resolveLoggedInMemberId(authentication, session);
        EncourageRoomMemberResponse result = roomService.encourageRoomMember(roomId, actorMemberId, memberId);
        return ApiResponse.success("격려 알림을 보냈습니다.", result);
    }

    private Long resolveLoggedInMemberId(Authentication authentication, HttpSession session) {
        if (!(authentication != null && authentication.getPrincipal() instanceof CustomOAuth2User user)) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
        }

        Object sessionMemberId = session.getAttribute(SessionConstants.LOGIN_MEMBER_ID);
        if (!(sessionMemberId instanceof Long memberId) || !memberId.equals(user.getMemberId())) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
        }

        return memberId;
    }
}
