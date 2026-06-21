package com.maldongmu.api.global.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.frontend")
public class FrontendProperties {

    /**
     * Browser redirect after successful Kakao OAuth login (e.g. {@code http://localhost:5173/home}).
     */
    private String successRedirectUrl;

    /**
     * Browser redirect after failed Kakao OAuth login (e.g. {@code http://localhost:5173/login}).
     */
    private String failureRedirectUrl;
}
