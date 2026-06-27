package com.maldongmu.api.chat.controller;

import com.maldongmu.api.auth.oauth.CustomOAuth2User;
import com.maldongmu.api.chat.dto.ChatMessageResponse;
import com.maldongmu.api.chat.dto.ChatReactionUpdateResponse;
import com.maldongmu.api.chat.dto.MarkChatReadRequest;
import com.maldongmu.api.chat.dto.SendChatMessageRequest;
import com.maldongmu.api.chat.dto.UpsertChatReactionRequest;
import com.maldongmu.api.chat.service.ChatReactionService;
import com.maldongmu.api.chat.service.ChatService;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.global.response.ApiResponse;
import com.maldongmu.api.room.dto.UnreadCountResponse;
import com.maldongmu.api.room.service.RoomUnreadService;
import com.maldongmu.api.global.session.SessionConstants;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/rooms/{roomId}/chats")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final ChatReactionService chatReactionService;
    private final RoomUnreadService roomUnreadService;

    @GetMapping
    public ApiResponse<List<ChatMessageResponse>> getChatMessages(
            @PathVariable Long roomId,
            Authentication authentication,
            HttpSession session
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        List<ChatMessageResponse> messages = chatService.getChatMessages(roomId, memberId);
        return ApiResponse.success("채팅 메시지 목록을 조회했습니다.", messages);
    }

    @PostMapping
    public ApiResponse<ChatMessageResponse> sendChatMessage(
            @PathVariable Long roomId,
            Authentication authentication,
            HttpSession session,
            @RequestBody SendChatMessageRequest request
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        ChatMessageResponse response = chatService.sendChatMessage(roomId, memberId, request);
        return ApiResponse.success("채팅 메시지를 저장했습니다.", response);
    }

    @PutMapping("/{chatId}/reactions")
    public ApiResponse<ChatReactionUpdateResponse> upsertChatReaction(
            @PathVariable Long roomId,
            @PathVariable Long chatId,
            Authentication authentication,
            HttpSession session,
            @Valid @RequestBody UpsertChatReactionRequest request
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        ChatReactionUpdateResponse response = chatReactionService.upsertReaction(
                roomId,
                chatId,
                memberId,
                request.reactionType()
        );
        return ApiResponse.success("채팅 리액션을 저장했습니다.", response);
    }

    @PutMapping("/read")
    public ApiResponse<Void> markChatAsRead(
            @PathVariable Long roomId,
            Authentication authentication,
            HttpSession session,
            @RequestBody MarkChatReadRequest request
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        chatService.markChatAsRead(roomId, memberId, request);
        return ApiResponse.success("채팅 읽음 상태를 저장했습니다.", null);
    }

    @GetMapping("/unread-count")
    public ApiResponse<UnreadCountResponse> getUnreadChatCount(
            @PathVariable Long roomId,
            Authentication authentication,
            HttpSession session
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        int unreadCount = roomUnreadService.getUnreadChatCount(roomId, memberId);
        return ApiResponse.success("채팅 미읽음 개수를 조회했습니다.", new UnreadCountResponse(unreadCount));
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
