package com.maldongmu.api.recitation.controller;

import com.maldongmu.api.auth.oauth.CustomOAuth2User;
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
import com.maldongmu.api.recitation.dto.CheckInDetailResponse;
import com.maldongmu.api.recitation.dto.CheckInFeedResponse;
import com.maldongmu.api.recitation.dto.CounterCheckInRequest;
import com.maldongmu.api.recitation.dto.CounterCheckInResponse;
import com.maldongmu.api.recitation.dto.TodayCheckInResponse;
import com.maldongmu.api.recitation.dto.VoiceCheckInResponse;
import com.maldongmu.api.recitation.service.RecitationCheckInService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RecitationCheckInController.class)
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        GlobalExceptionHandler.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class
})
@EnableConfigurationProperties(CorsProperties.class)
@ActiveProfiles("test")
class RecitationCheckInControllerTest {

    private static final Long ROOM_ID = 33L;
    private static final Long MEMBER_ID = 1L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecitationCheckInService recitationCheckInService;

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
    void getTodayCheckInRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/rooms/{roomId}/check-ins/today", ROOM_ID))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    void getTodayCheckInReturnsSuccess() throws Exception {
        LocalDate today = LocalDate.of(2026, 6, 21);
        TodayCheckInResponse response = new TodayCheckInResponse(
                false,
                null,
                today,
                "N",
                Collections.emptyList()
        );
        when(recitationCheckInService.getTodayCheckIn(ROOM_ID, MEMBER_ID)).thenReturn(response);

        mockMvc.perform(get("/api/rooms/{roomId}/check-ins/today", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("오늘 인증 상태를 조회했습니다."))
                .andExpect(jsonPath("$.data.checkedIn").value(false))
                .andExpect(jsonPath("$.data.checkInDate").value("2026-06-21"))
                .andExpect(jsonPath("$.data.status").value("N"))
                .andExpect(jsonPath("$.data.details").isArray());

        verify(recitationCheckInService).getTodayCheckIn(ROOM_ID, MEMBER_ID);
    }

    @Test
    void getTodayCheckInReturnsForbiddenWhenAccessDenied() throws Exception {
        when(recitationCheckInService.getTodayCheckIn(ROOM_ID, MEMBER_ID))
                .thenThrow(new BusinessException(ErrorCode.ROOM_ACCESS_DENIED));

        mockMvc.perform(get("/api/rooms/{roomId}/check-ins/today", ROOM_ID)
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
    void createCounterCheckInRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/rooms/{roomId}/check-ins/counter", ROOM_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"counterCount":30}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    @WithMockUser
    void createCounterCheckInWithoutCsrfReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/rooms/{roomId}/check-ins/counter", ROOM_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"counterCount":30}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_CSRF_INVALID"));
    }

    @Test
    void createCounterCheckInReturnsSuccess() throws Exception {
        LocalDate today = LocalDate.of(2026, 6, 21);
        LocalDateTime createdAt = LocalDateTime.of(2026, 6, 21, 3, 10, 0);
        CounterCheckInResponse response = new CounterCheckInResponse(
                1L,
                10L,
                ROOM_ID,
                MEMBER_ID,
                today,
                "COUNTER",
                30,
                "Y",
                createdAt
        );
        when(recitationCheckInService.createCounterCheckIn(eq(ROOM_ID), eq(MEMBER_ID), any(CounterCheckInRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/rooms/{roomId}/check-ins/counter", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"counterCount":30}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("계수기 인증을 완료했습니다."))
                .andExpect(jsonPath("$.data.checkInId").value(1))
                .andExpect(jsonPath("$.data.checkInDetailId").value(10))
                .andExpect(jsonPath("$.data.counterCount").value(30))
                .andExpect(jsonPath("$.data.certType").value("COUNTER"))
                .andExpect(jsonPath("$.data.status").value("Y"));

        verify(recitationCheckInService).createCounterCheckIn(eq(ROOM_ID), eq(MEMBER_ID), any(CounterCheckInRequest.class));
    }

    @Test
    void createCounterCheckInReturnsForbiddenWhenAccessDenied() throws Exception {
        when(recitationCheckInService.createCounterCheckIn(eq(ROOM_ID), eq(MEMBER_ID), any(CounterCheckInRequest.class)))
                .thenThrow(new BusinessException(ErrorCode.ROOM_ACCESS_DENIED));

        mockMvc.perform(post("/api/rooms/{roomId}/check-ins/counter", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"counterCount":30}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("ROOM_ACCESS_DENIED"));
    }

    @Test
    void createCounterCheckInReturnsBadRequestWhenInvalidCounterCount() throws Exception {
        when(recitationCheckInService.createCounterCheckIn(eq(ROOM_ID), eq(MEMBER_ID), any(CounterCheckInRequest.class)))
                .thenThrow(new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST));

        mockMvc.perform(post("/api/rooms/{roomId}/check-ins/counter", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"counterCount":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("CHECK_IN_INVALID_REQUEST"));
    }

    @Test
    void createVoiceCheckInRequiresAuthentication() throws Exception {
        mockMvc.perform(multipart("/api/rooms/{roomId}/check-ins/voice", ROOM_ID)
                        .file(new MockMultipartFile("voiceFile", "test.webm", "audio/webm", new byte[]{1, 2, 3}))
                        .with(csrf()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    @WithMockUser
    void createVoiceCheckInWithoutCsrfReturnsForbidden() throws Exception {
        mockMvc.perform(multipart("/api/rooms/{roomId}/check-ins/voice", ROOM_ID)
                        .file(new MockMultipartFile("voiceFile", "test.webm", "audio/webm", new byte[]{1, 2, 3})))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_CSRF_INVALID"));
    }

    @Test
    void createVoiceCheckInReturnsSuccess() throws Exception {
        LocalDate today = LocalDate.of(2026, 6, 21);
        LocalDateTime createdAt = LocalDateTime.of(2026, 6, 21, 3, 30, 0);
        String voiceFileUrl = "/uploads/voice/33/1/20260621/uuid.webm";
        VoiceCheckInResponse response = new VoiceCheckInResponse(
                1L,
                11L,
                ROOM_ID,
                MEMBER_ID,
                today,
                "VOICE",
                voiceFileUrl,
                "Y",
                createdAt
        );
        when(recitationCheckInService.createVoiceCheckIn(eq(ROOM_ID), eq(MEMBER_ID), any()))
                .thenReturn(response);

        mockMvc.perform(multipart("/api/rooms/{roomId}/check-ins/voice", ROOM_ID)
                        .file(new MockMultipartFile("voiceFile", "test.webm", "audio/webm", new byte[]{1, 2, 3}))
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("음성 인증을 완료했습니다."))
                .andExpect(jsonPath("$.data.checkInDetailId").value(11))
                .andExpect(jsonPath("$.data.certType").value("VOICE"))
                .andExpect(jsonPath("$.data.voiceFileUrl").value(voiceFileUrl));

        verify(recitationCheckInService).createVoiceCheckIn(eq(ROOM_ID), eq(MEMBER_ID), any());
    }

    @Test
    void createVoiceCheckInReturnsForbiddenWhenAccessDenied() throws Exception {
        when(recitationCheckInService.createVoiceCheckIn(eq(ROOM_ID), eq(MEMBER_ID), any()))
                .thenThrow(new BusinessException(ErrorCode.ROOM_ACCESS_DENIED));

        mockMvc.perform(multipart("/api/rooms/{roomId}/check-ins/voice", ROOM_ID)
                        .file(new MockMultipartFile("voiceFile", "test.webm", "audio/webm", new byte[]{1, 2, 3}))
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("ROOM_ACCESS_DENIED"));
    }

    @Test
    void createVoiceCheckInReturnsBadRequestWhenVoiceFileMissing() throws Exception {
        mockMvc.perform(multipart("/api/rooms/{roomId}/check-ins/voice", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("CHECK_IN_INVALID_REQUEST"));
    }

    @Test
    void getCheckInFeedRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/rooms/{roomId}/check-ins", ROOM_ID))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    void getCheckInFeedReturnsSuccess() throws Exception {
        LocalDate feedDate = LocalDate.of(2026, 6, 21);
        LocalDateTime createdAt = LocalDateTime.of(2026, 6, 21, 2, 14, 25);
        CheckInFeedResponse feedItem = new CheckInFeedResponse(
                1L,
                ROOM_ID,
                2L,
                "김윤기",
                null,
                feedDate,
                "Y",
                List.of(new CheckInDetailResponse(1L, "COUNTER", null, 30, createdAt)),
                0,
                false,
                createdAt
        );
        when(recitationCheckInService.getCheckInFeed(ROOM_ID, MEMBER_ID, null)).thenReturn(List.of(feedItem));

        mockMvc.perform(get("/api/rooms/{roomId}/check-ins", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("인증 피드를 조회했습니다."))
                .andExpect(jsonPath("$.data[0].checkInId").value(1))
                .andExpect(jsonPath("$.data[0].memberName").value("김윤기"))
                .andExpect(jsonPath("$.data[0].details[0].certType").value("COUNTER"));

        verify(recitationCheckInService).getCheckInFeed(ROOM_ID, MEMBER_ID, null);
    }

    @Test
    void getCheckInFeedReturnsForbiddenWhenAccessDenied() throws Exception {
        when(recitationCheckInService.getCheckInFeed(ROOM_ID, MEMBER_ID, null))
                .thenThrow(new BusinessException(ErrorCode.ROOM_ACCESS_DENIED));

        mockMvc.perform(get("/api/rooms/{roomId}/check-ins", ROOM_ID)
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
    void getCheckInFeedPassesDateParameterToService() throws Exception {
        LocalDate feedDate = LocalDate.of(2026, 6, 20);
        when(recitationCheckInService.getCheckInFeed(ROOM_ID, MEMBER_ID, feedDate)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/rooms/{roomId}/check-ins", ROOM_ID)
                        .param("date", "2026-06-20")
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());

        verify(recitationCheckInService).getCheckInFeed(ROOM_ID, MEMBER_ID, feedDate);
    }
}
