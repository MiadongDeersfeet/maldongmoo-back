package com.maldongmu.api.global.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/**
 * Voice upload path and URL settings for MVP local storage.
 * <p>{@code voiceUrlPrefix} maps to {@link UploadResourceConfig}; URLs are not auth-protected in E-14.
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.upload")
public class VoiceUploadProperties {

    private String voiceDir = "./uploads/voices";
    private String voiceUrlPrefix = "/uploads/voice";
    private DataSize maxVoiceFileSize = DataSize.ofMegabytes(20);
}
