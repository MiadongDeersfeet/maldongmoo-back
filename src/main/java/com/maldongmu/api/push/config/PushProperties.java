package com.maldongmu.api.push.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.push")
public class PushProperties {

    private boolean enabled = true;
    private String vapidPublicKey = "";
    private String vapidPrivateKey = "";
    private String subject = "mailto:dev@maldongmoo.local";

    public boolean isReady() {
        return enabled
                && vapidPublicKey != null && !vapidPublicKey.isBlank()
                && vapidPrivateKey != null && !vapidPrivateKey.isBlank()
                && subject != null && !subject.isBlank();
    }
}
