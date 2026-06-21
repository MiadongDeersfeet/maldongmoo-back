package com.maldongmu.api.chat.websocket;

import com.maldongmu.api.auth.oauth.CustomOAuth2User;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.global.session.SessionConstants;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import java.security.Principal;
import java.util.Map;

/**
 * Resolves logged-in member id for STOMP handlers using the same session rules as REST controllers.
 */
public final class ChatStompMemberResolver {

    private ChatStompMemberResolver() {
    }

    public static Long resolveLoggedInMemberId(Principal principal, StompHeaderAccessor accessor) {
        if (!(principal instanceof CustomOAuth2User user)) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
        }

        Object sessionMemberId = resolveSessionMemberId(accessor);
        if (!(sessionMemberId instanceof Long memberId) || !memberId.equals(user.getMemberId())) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
        }

        return memberId;
    }

    public static Long resolveLoggedInMemberId(Principal principal) {
        if (!(principal instanceof CustomOAuth2User user)) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
        }
        return user.getMemberId();
    }

    public static CustomOAuth2User resolveAuthenticatedUser(StompHeaderAccessor accessor) {
        Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
        if (sessionAttributes == null) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
        }

        Object memberIdObject = sessionAttributes.get(SessionConstants.LOGIN_MEMBER_ID);
        if (!(memberIdObject instanceof Long memberId)) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
        }

        Object securityContextObject = sessionAttributes.get(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY
        );
        if (!(securityContextObject instanceof SecurityContext securityContext)) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
        }

        if (!(securityContext.getAuthentication() != null
                && securityContext.getAuthentication().getPrincipal() instanceof CustomOAuth2User user)) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
        }

        if (!memberId.equals(user.getMemberId())) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
        }

        return user;
    }

    private static Object resolveSessionMemberId(StompHeaderAccessor accessor) {
        Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
        if (sessionAttributes == null) {
            return null;
        }
        return sessionAttributes.get(SessionConstants.LOGIN_MEMBER_ID);
    }
}
