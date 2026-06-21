package com.maldongmu.api.chat.websocket;

import com.maldongmu.api.global.session.SessionConstants;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * Copies HTTP session authentication attributes into the WebSocket handshake attributes
 * so STOMP CONNECT can validate the logged-in member.
 */
public class ChatHttpSessionHandshakeInterceptor implements HandshakeInterceptor {

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes
    ) {
        if (!(request instanceof ServletServerHttpRequest servletRequest)) {
            return false;
        }

        HttpSession httpSession = servletRequest.getServletRequest().getSession(false);
        if (httpSession == null) {
            return false;
        }

        Object memberId = httpSession.getAttribute(SessionConstants.LOGIN_MEMBER_ID);
        if (!(memberId instanceof Long)) {
            return false;
        }

        attributes.put(SessionConstants.LOGIN_MEMBER_ID, memberId);
        SecurityContext securityContext = (SecurityContext) httpSession.getAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY
        );
        if (securityContext != null) {
            attributes.put(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, securityContext);
        }

        return true;
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception
    ) {
        // no-op
    }
}
