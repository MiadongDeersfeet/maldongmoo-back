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
import com.maldongmu.api.recitation.dto.RecitationSectionResponse;
import com.maldongmu.api.recitation.service.RecitationSectionService;
import com.maldongmu.api.room.websocket.RoomEventPublisher;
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
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RecitationSectionController.class)
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        GlobalExceptionHandler.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class
})
@EnableConfigurationProperties(CorsProperties.class)
@ActiveProfiles("test")
class RecitationSectionControllerTest {

    private static final Long ROOM_ID = 33L;
    private static final Long MEMBER_ID = 1L;
    private static final Long SECTION_ID = 501L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecitationSectionService recitationSectionService;

    @MockitoBean
    private RoomEventPublisher roomEventPublisher;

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
    void getSectionsRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/rooms/{roomId}/sections", ROOM_ID))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    void getSectionsReturnsSuccess() throws Exception {
        LocalDateTime createdAt = LocalDateTime.of(2026, 6, 13, 10, 0, 0);
        RecitationSectionResponse sectionResponse = new RecitationSectionResponse(
                SECTION_ID,
                ROOM_ID,
                "요한복음 1장",
                "1:1-18",
                "태초에 말씀이 계시니라",
                1,
                "Y",
                MEMBER_ID,
                null,
                createdAt,
                createdAt
        );
        when(recitationSectionService.getSections(ROOM_ID, MEMBER_ID)).thenReturn(List.of(sectionResponse));

        mockMvc.perform(get("/api/rooms/{roomId}/sections", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("암송 본문 목록을 조회했습니다."))
                .andExpect(jsonPath("$.data[0].sectionId").value(SECTION_ID))
                .andExpect(jsonPath("$.data[0].sectionTitle").value("요한복음 1장"));

        verify(recitationSectionService).getSections(ROOM_ID, MEMBER_ID);
    }

    @Test
    void createSectionRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/rooms/{roomId}/sections", ROOM_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sectionTitle":"요한복음 1장",
                                  "sectionRange":"1:1-18",
                                  "sectionContent":"태초에 말씀이 계시니라"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    @WithMockUser
    void createSectionWithoutCsrfReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/rooms/{roomId}/sections", ROOM_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sectionTitle":"요한복음 1장",
                                  "sectionRange":"1:1-18",
                                  "sectionContent":"태초에 말씀이 계시니라"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_CSRF_INVALID"));
    }

    @Test
    void createSectionReturnsSuccess() throws Exception {
        LocalDateTime createdAt = LocalDateTime.of(2026, 6, 13, 10, 0, 0);
        RecitationSectionResponse sectionResponse = new RecitationSectionResponse(
                SECTION_ID,
                ROOM_ID,
                "요한복음 1장",
                "1:1-18",
                "태초에 말씀이 계시니라",
                1,
                "Y",
                MEMBER_ID,
                null,
                createdAt,
                createdAt
        );
        when(recitationSectionService.createSection(eq(ROOM_ID), eq(MEMBER_ID), any()))
                .thenReturn(sectionResponse);

        mockMvc.perform(post("/api/rooms/{roomId}/sections", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sectionTitle":"요한복음 1장",
                                  "sectionRange":"1:1-18",
                                  "sectionContent":"태초에 말씀이 계시니라"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("암송 본문을 등록했습니다."))
                .andExpect(jsonPath("$.data.sectionId").value(SECTION_ID));

        verify(recitationSectionService).createSection(eq(ROOM_ID), eq(MEMBER_ID), any());
    }

    @Test
    void createSectionReturnsForbiddenWhenPermissionDenied() throws Exception {
        when(recitationSectionService.createSection(eq(ROOM_ID), eq(MEMBER_ID), any()))
                .thenThrow(new BusinessException(ErrorCode.ROOM_PERMISSION_DENIED));

        mockMvc.perform(post("/api/rooms/{roomId}/sections", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sectionTitle":"요한복음 1장",
                                  "sectionRange":"1:1-18",
                                  "sectionContent":"태초에 말씀이 계시니라"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("ROOM_PERMISSION_DENIED"));
    }
}
