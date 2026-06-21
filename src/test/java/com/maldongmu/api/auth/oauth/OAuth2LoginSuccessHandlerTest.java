package com.maldongmu.api.auth.oauth;

import com.maldongmu.api.global.config.FrontendProperties;
import com.maldongmu.api.global.session.SessionConstants;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OAuth2LoginSuccessHandlerTest {

    @Test
    void redirectsToConfiguredFrontendHomeAndStoresMemberIdInSession() throws Exception {
        FrontendProperties properties = new FrontendProperties();
        properties.setSuccessRedirectUrl("http://localhost:5173/home");

        OAuth2LoginSuccessHandler handler = new OAuth2LoginSuccessHandler(properties);

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        CustomOAuth2User user = mock(CustomOAuth2User.class);
        when(user.getMemberId()).thenReturn(42L);

        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(user);

        handler.onAuthenticationSuccess(request, response, authentication);

        assertEquals("http://localhost:5173/home", response.getRedirectedUrl());
        assertEquals(42L, request.getSession().getAttribute(SessionConstants.LOGIN_MEMBER_ID));
    }
}
