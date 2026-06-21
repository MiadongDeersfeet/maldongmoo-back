package com.maldongmu.api.auth.oauth;

import com.maldongmu.api.global.config.FrontendProperties;
import com.maldongmu.api.global.session.SessionConstants;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Profile("!test")
public class OAuth2LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    public OAuth2LoginSuccessHandler(FrontendProperties frontendProperties) {
        setAlwaysUseDefaultTargetUrl(true);
        setDefaultTargetUrl(frontendProperties.getSuccessRedirectUrl());
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {
        if (authentication.getPrincipal() instanceof CustomOAuth2User user) {
            request.getSession(true).setAttribute(SessionConstants.LOGIN_MEMBER_ID, user.getMemberId());
        }
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
