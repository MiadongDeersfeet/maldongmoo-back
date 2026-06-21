package com.maldongmu.api.auth.controller;

import com.maldongmu.api.auth.dto.CsrfTokenResponse;
import com.maldongmu.api.auth.dto.MeResponse;
import com.maldongmu.api.auth.oauth.CustomOAuth2User;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.global.response.ApiResponse;
import com.maldongmu.api.global.session.SessionConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {

    @Value("${server.servlet.session.cookie.path:/}")
    private String sessionCookiePath;

    @Value("${server.servlet.session.cookie.secure:false}")
    private boolean sessionCookieSecure;

    @GetMapping("/api/csrf")
    public ApiResponse<CsrfTokenResponse> issueCsrfToken(CsrfToken csrfToken) {
        // Reading CsrfToken triggers CookieCsrfTokenRepository to issue the XSRF-TOKEN cookie.
        String token = csrfToken.getToken();
        return ApiResponse.success(
                "CSRF 토큰이 발급되었습니다.",
                new CsrfTokenResponse(
                        csrfToken.getHeaderName(),
                        csrfToken.getParameterName(),
                        token
                )
        );
    }

    @GetMapping("/api/me")
    public ApiResponse<MeResponse> me(Authentication authentication, HttpSession session) {
        if (!(authentication != null && authentication.getPrincipal() instanceof CustomOAuth2User user)) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
        }

        Object sessionMemberId = session.getAttribute(SessionConstants.LOGIN_MEMBER_ID);
        if (!(sessionMemberId instanceof Long memberId) || !memberId.equals(user.getMemberId())) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
        }

        return ApiResponse.success(
                "현재 로그인 정보를 조회했습니다.",
                new MeResponse(
                        true,
                        user.getMemberId(),
                        user.getMemberName(),
                        user.getProfileImageUrl(),
                        user.getRole()
                )
        );
    }

    @PostMapping("/api/auth/logout")
    public ApiResponse<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();

        ResponseCookie expiredCookie = ResponseCookie.from(SessionConstants.SESSION_COOKIE_NAME, "")
                .path(sessionCookiePath)
                .httpOnly(true)
                .secure(sessionCookieSecure)
                .sameSite("Lax")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, expiredCookie.toString());

        return ApiResponse.success("로그아웃되었습니다.", null);
    }
}
