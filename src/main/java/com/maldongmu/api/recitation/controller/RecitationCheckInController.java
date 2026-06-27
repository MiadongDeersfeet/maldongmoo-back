package com.maldongmu.api.recitation.controller;

import com.maldongmu.api.auth.oauth.CustomOAuth2User;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.global.response.ApiResponse;
import com.maldongmu.api.global.session.SessionConstants;
import com.maldongmu.api.recitation.dto.CheckInFeedResponse;
import com.maldongmu.api.recitation.dto.CounterCheckInRequest;
import com.maldongmu.api.recitation.dto.CounterCheckInResponse;
import com.maldongmu.api.recitation.dto.MarkCheckInReadRequest;
import com.maldongmu.api.recitation.dto.TodayCheckInResponse;
import com.maldongmu.api.recitation.dto.VoiceCheckInResponse;
import com.maldongmu.api.recitation.service.RecitationCheckInService;
import com.maldongmu.api.room.dto.UnreadCountResponse;
import com.maldongmu.api.room.service.RoomUnreadService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/rooms/{roomId}/check-ins")
@RequiredArgsConstructor
public class RecitationCheckInController {

    private final RecitationCheckInService recitationCheckInService;
    private final RoomUnreadService roomUnreadService;

    @GetMapping
    public ApiResponse<List<CheckInFeedResponse>> getCheckInFeed(
            @PathVariable Long roomId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Authentication authentication,
            HttpSession session
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        List<CheckInFeedResponse> feed = recitationCheckInService.getCheckInFeed(roomId, memberId, date);
        return ApiResponse.success("인증 피드를 조회했습니다.", feed);
    }

    @GetMapping("/today")
    public ApiResponse<TodayCheckInResponse> getTodayCheckIn(
            @PathVariable Long roomId,
            Authentication authentication,
            HttpSession session
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        TodayCheckInResponse response = recitationCheckInService.getTodayCheckIn(roomId, memberId);
        return ApiResponse.success("오늘 인증 상태를 조회했습니다.", response);
    }

    @PostMapping("/counter")
    public ApiResponse<CounterCheckInResponse> createCounterCheckIn(
            @PathVariable Long roomId,
            Authentication authentication,
            HttpSession session,
            @RequestBody CounterCheckInRequest request
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        CounterCheckInResponse response = recitationCheckInService.createCounterCheckIn(roomId, memberId, request);
        return ApiResponse.success("계수기 인증을 완료했습니다.", response);
    }

    @PostMapping(value = "/voice", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<VoiceCheckInResponse> createVoiceCheckIn(
            @PathVariable Long roomId,
            Authentication authentication,
            HttpSession session,
            @RequestParam("voiceFile") MultipartFile voiceFile
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        VoiceCheckInResponse response = recitationCheckInService.createVoiceCheckIn(roomId, memberId, voiceFile);
        return ApiResponse.success("음성 인증을 완료했습니다.", response);
    }

    @GetMapping("/unread-count")
    public ApiResponse<UnreadCountResponse> getUnreadCheckInCount(
            @PathVariable Long roomId,
            Authentication authentication,
            HttpSession session
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        int unreadCount = roomUnreadService.getUnreadCheckInCount(roomId, memberId);
        return ApiResponse.success("인증 미읽음 개수를 조회했습니다.", new UnreadCountResponse(unreadCount));
    }

    @PutMapping("/read")
    public ApiResponse<Void> markCheckInAsRead(
            @PathVariable Long roomId,
            Authentication authentication,
            HttpSession session,
            @RequestBody MarkCheckInReadRequest request
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        recitationCheckInService.markCheckInAsRead(roomId, memberId, request);
        return ApiResponse.success("인증 읽음 상태를 저장했습니다.", null);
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
