package com.maldongmu.api.global.session;

public final class SessionConstants {

    /**
     * Session attribute key for the logged-in member primary key.
     * Populated after successful Kakao OAuth login.
     */
    public static final String LOGIN_MEMBER_ID = "LOGIN_MEMBER_ID";

    /**
     * HttpOnly session cookie name ({@code server.servlet.session.cookie.name}).
     */
    public static final String SESSION_COOKIE_NAME = "MALDONGMU_SESSION";

    private SessionConstants() {
    }
}
