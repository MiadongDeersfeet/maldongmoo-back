package com.maldongmu.api.auth.oauth;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

public class MemberInactiveAuthenticationException extends OAuth2AuthenticationException {

    private static final OAuth2Error ERROR = new OAuth2Error("member_inactive");

    public MemberInactiveAuthenticationException() {
        super(ERROR);
    }
}
