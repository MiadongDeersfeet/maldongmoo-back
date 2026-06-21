package com.maldongmu.api.auth.oauth;

import com.maldongmu.api.global.config.FrontendProperties;
import com.maldongmu.api.global.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;

@Component
@Profile("!test")
@RequiredArgsConstructor
public class OAuth2LoginFailureHandler implements AuthenticationFailureHandler {

    private final FrontendProperties frontendProperties;

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {
        ErrorCode errorCode = resolveErrorCode(exception);
        String errorParam = errorCode == ErrorCode.MEMBER_INACTIVE ? "inactive" : "oauth";

        URI redirectUri = UriComponentsBuilder.fromUriString(frontendProperties.getFailureRedirectUrl())
                .queryParam("error", errorParam)
                .build(true)
                .toUri();

        response.sendRedirect(redirectUri.toString());
    }

    private ErrorCode resolveErrorCode(AuthenticationException exception) {
        if (exception instanceof MemberInactiveAuthenticationException) {
            return ErrorCode.MEMBER_INACTIVE;
        }
        Throwable cause = exception.getCause();
        if (cause instanceof MemberInactiveAuthenticationException) {
            return ErrorCode.MEMBER_INACTIVE;
        }
        return ErrorCode.AUTH_OAUTH_LOGIN_FAILED;
    }
}
