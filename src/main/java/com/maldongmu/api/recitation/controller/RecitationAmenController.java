package com.maldongmu.api.recitation.controller;

import com.maldongmu.api.auth.oauth.CustomOAuth2User;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.global.response.ApiResponse;
import com.maldongmu.api.global.session.SessionConstants;
import com.maldongmu.api.recitation.dto.AmenResponse;
import com.maldongmu.api.recitation.service.RecitationAmenService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/check-ins/{checkInId}/amen")
@RequiredArgsConstructor
public class RecitationAmenController {

    private final RecitationAmenService recitationAmenService;

    @PostMapping
    public ApiResponse<AmenResponse> addAmen(
            @PathVariable Long checkInId,
            Authentication authentication,
            HttpSession session
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        AmenResponse response = recitationAmenService.addAmen(checkInId, memberId);
        return ApiResponse.success("아멘을 추가했습니다.", response);
    }

    @DeleteMapping
    public ApiResponse<AmenResponse> cancelAmen(
            @PathVariable Long checkInId,
            Authentication authentication,
            HttpSession session
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        AmenResponse response = recitationAmenService.cancelAmen(checkInId, memberId);
        return ApiResponse.success("아멘을 취소했습니다.", response);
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
