package com.maldongmu.api.chat.controller;

import com.maldongmu.api.chat.dto.ChatMessageResponse;
import com.maldongmu.api.chat.dto.SendChatMessageRequest;
import com.maldongmu.api.chat.service.ChatService;
import com.maldongmu.api.chat.websocket.ChatStompDestinationSupport;
import com.maldongmu.api.chat.websocket.ChatStompMemberResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class ChatStompController {

    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/rooms/{roomId}/chat")
    public void sendRoomChatMessage(
            @DestinationVariable Long roomId,
            @Payload SendChatMessageRequest request,
            Principal principal
    ) {
        Long memberId = ChatStompMemberResolver.resolveLoggedInMemberId(principal);
        ChatMessageResponse response = chatService.sendChatMessage(roomId, memberId, request);
        messagingTemplate.convertAndSend(ChatStompDestinationSupport.topicDestination(roomId), response);
    }
}
