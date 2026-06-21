package com.maldongmu.api.auth.oauth;

import com.maldongmu.api.global.config.FrontendProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OAuth2LoginFailureHandlerTest {

    @Test
    void redirectsToLoginWithOauthErrorQueryParam() throws Exception {
        FrontendProperties properties = new FrontendProperties();
        properties.setFailureRedirectUrl("http://localhost:5173/login");

        OAuth2LoginFailureHandler handler = new OAuth2LoginFailureHandler(properties);

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(
                request,
                response,
                new OAuth2AuthenticationException("login failed")
        );

        assertEquals("http://localhost:5173/login?error=oauth", response.getRedirectedUrl());
    }

    @Test
    void redirectsToLoginWithInactiveErrorQueryParam() throws Exception {
        FrontendProperties properties = new FrontendProperties();
        properties.setFailureRedirectUrl("http://localhost:5173/login");

        OAuth2LoginFailureHandler handler = new OAuth2LoginFailureHandler(properties);

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(
                request,
                response,
                new MemberInactiveAuthenticationException()
        );

        assertEquals("http://localhost:5173/login?error=inactive", response.getRedirectedUrl());
    }
}
