package com.maldongmu.api.push.controller;

import com.maldongmu.api.auth.oauth.CustomOAuth2User;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.global.response.ApiResponse;
import com.maldongmu.api.global.session.SessionConstants;
import com.maldongmu.api.push.config.PushProperties;
import com.maldongmu.api.push.dto.PushPublicKeyResponse;
import com.maldongmu.api.push.dto.PushSubscribeRequest;
import com.maldongmu.api.push.dto.PushUnsubscribeRequest;
import com.maldongmu.api.push.service.PushNotificationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/push")
@RequiredArgsConstructor
public class PushSubscriptionController {

    private final PushProperties pushProperties;
    private final PushNotificationService pushNotificationService;

    @GetMapping("/vapid-public-key")
    public ApiResponse<PushPublicKeyResponse> getVapidPublicKey() {
        return ApiResponse.success(
                "VAPID 공개키를 조회했습니다.",
                new PushPublicKeyResponse(
                        pushProperties.isReady(),
                        pushProperties.isReady() ? pushProperties.getVapidPublicKey().trim() : null
                )
        );
    }

    @PutMapping("/subscriptions")
    public ApiResponse<Void> upsertSubscription(
            Authentication authentication,
            HttpSession session,
            HttpServletRequest request,
            @Valid @RequestBody PushSubscribeRequest body
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        String userAgent = request.getHeader("User-Agent");
        pushNotificationService.upsertSubscription(memberId, body, userAgent);
        return ApiResponse.success("푸시 구독을 저장했습니다.", null);
    }

    @DeleteMapping("/subscriptions")
    public ApiResponse<Void> removeSubscription(
            Authentication authentication,
            HttpSession session,
            @Valid @RequestBody PushUnsubscribeRequest body
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        pushNotificationService.removeSubscription(memberId, body.endpoint());
        return ApiResponse.success("푸시 구독을 해제했습니다.", null);
    }

    private static Long resolveLoggedInMemberId(Authentication authentication, HttpSession session) {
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
