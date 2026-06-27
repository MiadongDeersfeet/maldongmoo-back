package com.maldongmu.api.chat.controller;

import com.maldongmu.api.auth.oauth.CustomOAuth2User;
import com.maldongmu.api.chat.dto.ChatMessageResponse;
import com.maldongmu.api.chat.dto.SendChatMessageRequest;
import com.maldongmu.api.chat.service.ChatReactionService;
import com.maldongmu.api.chat.service.ChatService;
import com.maldongmu.api.global.config.CorsConfig;
import com.maldongmu.api.global.config.CorsProperties;
import com.maldongmu.api.global.config.SecurityConfig;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.global.exception.GlobalExceptionHandler;
import com.maldongmu.api.global.security.CustomAccessDeniedHandler;
import com.maldongmu.api.global.security.CustomAuthenticationEntryPoint;
import com.maldongmu.api.global.session.SessionConstants;
import com.maldongmu.api.member.domain.Member;
import com.maldongmu.api.room.dto.UnreadCountResponse;
import com.maldongmu.api.room.service.RoomUnreadService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        GlobalExceptionHandler.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class
})
@EnableConfigurationProperties(CorsProperties.class)
@ActiveProfiles("test")
class ChatControllerTest {

    private static final Long ROOM_ID = 33L;
    private static final Long MEMBER_ID = 1L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChatService chatService;

    @MockitoBean
    private ChatReactionService chatReactionService;

    @MockitoBean
    private RoomUnreadService roomUnreadService;

    private CustomOAuth2User authenticatedUser;

    @BeforeEach
    void setUp() {
        Member member = new Member();
        member.setMemberId(MEMBER_ID);
        member.setKakaoId("kakao-test-user");
        member.setMemberName("테스트 사용자");
        member.setRole("MEMBER");
        authenticatedUser = CustomOAuth2User.from(member);
    }

    @Test
    void getChatMessagesRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/rooms/{roomId}/chats", ROOM_ID))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    void getChatMessagesReturnsSuccess() throws Exception {
        ChatMessageResponse message = new ChatMessageResponse(
                10L,
                ROOM_ID,
                MEMBER_ID,
                "테스트 사용자",
                null,
                "안녕하세요",
                LocalDateTime.of(2026, 6, 13, 8, 45, 0),
                "N",
                0,
                Collections.emptyList(),
                null
        );
        when(chatService.getChatMessages(ROOM_ID, MEMBER_ID)).thenReturn(List.of(message));

        mockMvc.perform(get("/api/rooms/{roomId}/chats", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("채팅 메시지 목록을 조회했습니다."))
                .andExpect(jsonPath("$.data[0].messageId").value(10))
                .andExpect(jsonPath("$.data[0].messageText").value("안녕하세요"))
                .andExpect(jsonPath("$.data[0].isDeleted").value("N"))
                .andExpect(jsonPath("$.data[0].unreadCount").value(0));

        verify(chatService).getChatMessages(ROOM_ID, MEMBER_ID);
    }

    @Test
    void getChatMessagesReturnsForbiddenWhenAccessDenied() throws Exception {
        when(chatService.getChatMessages(ROOM_ID, MEMBER_ID))
                .thenThrow(new BusinessException(ErrorCode.ROOM_ACCESS_DENIED));

        mockMvc.perform(get("/api/rooms/{roomId}/chats", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("ROOM_ACCESS_DENIED"));
    }

    @Test
    void sendChatMessageRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/rooms/{roomId}/chats", ROOM_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"messageText":"hello"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    @WithMockUser
    void sendChatMessageWithoutCsrfReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/rooms/{roomId}/chats", ROOM_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"messageText":"hello"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_CSRF_INVALID"));
    }

    @Test
    void sendChatMessageReturnsSuccess() throws Exception {
        ChatMessageResponse saved = new ChatMessageResponse(
                11L,
                ROOM_ID,
                MEMBER_ID,
                "테스트 사용자",
                null,
                "새 메시지",
                LocalDateTime.of(2026, 6, 13, 9, 0, 0),
                "N",
                0,
                Collections.emptyList(),
                null
        );
        when(chatService.sendChatMessage(eq(ROOM_ID), eq(MEMBER_ID), any(SendChatMessageRequest.class)))
                .thenReturn(saved);

        mockMvc.perform(post("/api/rooms/{roomId}/chats", ROOM_ID)
                        .with(csrf())
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"messageText":"새 메시지"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("채팅 메시지를 저장했습니다."))
                .andExpect(jsonPath("$.data.messageId").value(11))
                .andExpect(jsonPath("$.data.messageText").value("새 메시지"));

        verify(chatService).sendChatMessage(eq(ROOM_ID), eq(MEMBER_ID), any(SendChatMessageRequest.class));
    }

    @Test
    void sendChatMessageReturnsBadRequestWhenInvalid() throws Exception {
        when(chatService.sendChatMessage(eq(ROOM_ID), eq(MEMBER_ID), any(SendChatMessageRequest.class)))
                .thenThrow(new BusinessException(ErrorCode.CHAT_INVALID_REQUEST));

        mockMvc.perform(post("/api/rooms/{roomId}/chats", ROOM_ID)
                        .with(csrf())
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"messageText":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("CHAT_INVALID_REQUEST"));
    }

    @Test
    void getChatMessagesReturnsEmptyList() throws Exception {
        when(chatService.getChatMessages(ROOM_ID, MEMBER_ID)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/rooms/{roomId}/chats", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void markChatAsReadReturnsSuccess() throws Exception {
        mockMvc.perform(put("/api/rooms/{roomId}/chats/read", ROOM_ID)
                        .with(csrf())
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"lastReadChatId":10}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("채팅 읽음 상태를 저장했습니다."));

        verify(chatService).markChatAsRead(eq(ROOM_ID), eq(MEMBER_ID), any());
    }

    @Test
    void getUnreadChatCountReturnsSuccess() throws Exception {
        when(roomUnreadService.getUnreadChatCount(ROOM_ID, MEMBER_ID)).thenReturn(3);

        mockMvc.perform(get("/api/rooms/{roomId}/chats/unread-count", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.unreadCount").value(3));

        verify(roomUnreadService).getUnreadChatCount(ROOM_ID, MEMBER_ID);
    }
}
