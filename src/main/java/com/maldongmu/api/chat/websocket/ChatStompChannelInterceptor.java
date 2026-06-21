package com.maldongmu.api.chat.websocket;

import com.maldongmu.api.auth.oauth.CustomOAuth2User;
import com.maldongmu.api.chat.service.ChatService;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

/**
 * STOMP inbound channel interceptor for session authentication and room-scoped authorization.
 * TODO: add reconnect/session-expiry audit logging and stricter subscribe denial handling if needed.
 */
@Component
@RequiredArgsConstructor
public class ChatStompChannelInterceptor implements ChannelInterceptor {

    private final ChatService chatService;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();
        if (StompCommand.CONNECT.equals(command)) {
            handleConnect(accessor);
            return message;
        }

        if (StompCommand.SUBSCRIBE.equals(command)) {
            handleSubscribe(accessor);
            return message;
        }

        if (StompCommand.SEND.equals(command)) {
            handleSend(accessor);
        }

        return message;
    }

    private void handleConnect(StompHeaderAccessor accessor) {
        CustomOAuth2User user = ChatStompMemberResolver.resolveAuthenticatedUser(accessor);
        accessor.setUser(user);
    }

    private void handleSubscribe(StompHeaderAccessor accessor) {
        CustomOAuth2User user = requireAuthenticatedUser(accessor);
        Long roomId = ChatStompDestinationSupport.parseRoomIdFromTopicDestination(accessor.getDestination());
        if (roomId == null) {
            return;
        }
        chatService.assertRoomMemberAccess(roomId, user.getMemberId());
    }

    private void handleSend(StompHeaderAccessor accessor) {
        CustomOAuth2User user = requireAuthenticatedUser(accessor);
        Long roomId = ChatStompDestinationSupport.parseRoomIdFromAppDestination(accessor.getDestination());
        if (roomId == null) {
            return;
        }
        chatService.assertRoomMemberAccess(roomId, user.getMemberId());
    }

    private CustomOAuth2User requireAuthenticatedUser(StompHeaderAccessor accessor) {
        if (accessor.getUser() instanceof CustomOAuth2User authenticatedUser) {
            return authenticatedUser;
        }
        throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
    }
}
