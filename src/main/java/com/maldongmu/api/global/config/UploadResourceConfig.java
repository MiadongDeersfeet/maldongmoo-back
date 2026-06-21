package com.maldongmu.api.global.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Maps {@code voiceUrlPrefix} (e.g. {@code /uploads/voice/**}) to the configured physical
 * {@code voiceDir} for MVP voice playback.
 * <p><strong>MVP limitation:</strong> static serving — anyone who knows {@code voiceFileUrl}
 * can access the file directly without authentication. E-15 feed gates URL exposure;
 * secure streaming API is deferred.
 */
@Configuration
@RequiredArgsConstructor
public class UploadResourceConfig implements WebMvcConfigurer {

    private final VoiceUploadProperties voiceUploadProperties;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path voiceDir = Paths.get(voiceUploadProperties.getVoiceDir())
                .toAbsolutePath()
                .normalize();

        String resourceLocation = voiceDir.toUri().toString();
        if (!resourceLocation.endsWith("/")) {
            resourceLocation = resourceLocation + "/";
        }

        String urlPrefix = normalizeUrlPrefix(voiceUploadProperties.getVoiceUrlPrefix());
        registry.addResourceHandler(urlPrefix + "/**")
                .addResourceLocations(resourceLocation);
    }

    private String normalizeUrlPrefix(String urlPrefix) {
        if (urlPrefix.endsWith("/")) {
            return urlPrefix.substring(0, urlPrefix.length() - 1);
        }
        return urlPrefix;
    }
}
