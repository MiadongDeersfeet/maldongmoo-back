package com.maldongmu.api.global.config;

import com.maldongmu.api.global.session.SessionConstants;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

/**
 * Cross-origin session cookies for production (Vercel front + API subdomain).
 * Spring Session JDBC does not always honor {@code server.servlet.session.cookie.*} alone.
 */
@Configuration
public class SessionCookieConfig {

    @Bean
    @Profile("prod")
    public CookieSerializer cookieSerializer() {
        DefaultCookieSerializer serializer = new DefaultCookieSerializer();
        serializer.setCookieName(SessionConstants.SESSION_COOKIE_NAME);
        serializer.setCookiePath("/");
        serializer.setUseSecureCookie(true);
        serializer.setSameSite("None");
        return serializer;
    }

    @Bean
    public CookieCsrfTokenRepository csrfTokenRepository(
            @Value("${server.servlet.session.cookie.secure:false}") boolean secure,
            @Value("${server.servlet.session.cookie.same-site:lax}") String sameSite
    ) {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setHeaderName("X-XSRF-TOKEN");
        repository.setCookieCustomizer(cookie -> {
            if (secure) {
                cookie.secure(true);
            }
            if ("none".equalsIgnoreCase(sameSite)) {
                cookie.sameSite("None");
            }
        });
        return repository;
    }
}
