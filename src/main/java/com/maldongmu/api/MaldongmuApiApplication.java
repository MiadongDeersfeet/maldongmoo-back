package com.maldongmu.api;

import com.maldongmu.api.global.config.CorsProperties;
import com.maldongmu.api.global.config.DevTestLoginProperties;
import com.maldongmu.api.global.config.FrontendProperties;
import com.maldongmu.api.global.config.VoiceUploadProperties;
import com.maldongmu.api.push.config.PushProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({CorsProperties.class, FrontendProperties.class, VoiceUploadProperties.class, DevTestLoginProperties.class, PushProperties.class})
public class MaldongmuApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(MaldongmuApiApplication.class, args);
    }
}
