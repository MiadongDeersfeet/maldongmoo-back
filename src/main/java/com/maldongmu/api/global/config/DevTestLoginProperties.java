package com.maldongmu.api.global.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.dev-test-login")
public class DevTestLoginProperties {

    /**
     * When true, POST /api/dev/test-login/{accountKey} is available (local profile only).
     */
    private boolean enabled = false;

    private String accountAKakaoId = "local-test-a";

    private String accountBKakaoId = "local-test-b";
}
