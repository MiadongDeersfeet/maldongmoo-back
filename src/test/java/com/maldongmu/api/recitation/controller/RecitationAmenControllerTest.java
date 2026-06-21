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
import com.maldongmu.api.recitation.dto.AmenResponse;
import com.maldongmu.api.recitation.service.RecitationAmenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RecitationAmenController.class)
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        GlobalExceptionHandler.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class
})
@EnableConfigurationProperties(CorsProperties.class)
@ActiveProfiles("test")
class RecitationAmenControllerTest {

    private static final Long CHECK_IN_ID = 10L;
    private static final Long MEMBER_ID = 1L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecitationAmenService recitationAmenService;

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
    void addAmenRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/check-ins/{checkInId}/amen", CHECK_IN_ID).with(csrf()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    void addAmenReturnsSuccess() throws Exception {
        AmenResponse response = new AmenResponse(CHECK_IN_ID, 1, true);
        when(recitationAmenService.addAmen(CHECK_IN_ID, MEMBER_ID)).thenReturn(response);

        mockMvc.perform(post("/api/check-ins/{checkInId}/amen", CHECK_IN_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("아멘을 추가했습니다."))
                .andExpect(jsonPath("$.data.checkInId").value(CHECK_IN_ID))
                .andExpect(jsonPath("$.data.amenCount").value(1))
                .andExpect(jsonPath("$.data.amenedByMe").value(true));

        verify(recitationAmenService).addAmen(CHECK_IN_ID, MEMBER_ID);
    }

    @Test
    void cancelAmenReturnsSuccess() throws Exception {
        AmenResponse response = new AmenResponse(CHECK_IN_ID, 0, false);
        when(recitationAmenService.cancelAmen(CHECK_IN_ID, MEMBER_ID)).thenReturn(response);

        mockMvc.perform(delete("/api/check-ins/{checkInId}/amen", CHECK_IN_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("아멘을 취소했습니다."))
                .andExpect(jsonPath("$.data.amenCount").value(0))
                .andExpect(jsonPath("$.data.amenedByMe").value(false));

        verify(recitationAmenService).cancelAmen(CHECK_IN_ID, MEMBER_ID);
    }

    @Test
    void addAmenReturnsForbiddenWhenAccessDenied() throws Exception {
        when(recitationAmenService.addAmen(CHECK_IN_ID, MEMBER_ID))
                .thenThrow(new BusinessException(ErrorCode.ROOM_ACCESS_DENIED));

        mockMvc.perform(post("/api/check-ins/{checkInId}/amen", CHECK_IN_ID)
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
}
