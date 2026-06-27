package com.maldongmu.api.global.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.unit.DataSize;

import static org.assertj.core.api.Assertions.assertThat;

class UploadConfigApplicationYmlTest {

    private static final String AUTOCONFIGURE_EXCLUDES =
            "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
                    + "org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration,"
                    + "org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientAutoConfiguration,"
                    + "org.springframework.boot.autoconfigure.session.SessionAutoConfiguration";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(UploadConfigTestConfiguration.class)
            .withPropertyValues("spring.autoconfigure.exclude=" + AUTOCONFIGURE_EXCLUDES);

    @Test
    void loadsCommonUploadLimitsWithoutProfile() {
        contextRunner.run(context -> {
            assertThat(context.getEnvironment().getProperty("spring.servlet.multipart.max-file-size"))
                    .isEqualTo("30MB");
            assertThat(context.getEnvironment().getProperty("spring.servlet.multipart.max-request-size"))
                    .isEqualTo("30MB");

            VoiceUploadProperties upload = context.getBean(VoiceUploadProperties.class);
            assertThat(upload.getMaxVoiceFileSize()).isEqualTo(DataSize.ofMegabytes(25));
        });
    }

    @Test
    void loadsSameUploadLimitsWithLocalProfile() {
        contextRunner
                .withPropertyValues(
                        "spring.profiles.active=local",
                        "DB_URL=jdbc:oracle:thin:@localhost:1521/xe",
                        "DB_USERNAME=test",
                        "DB_PASSWORD=test",
                        "KAKAO_REST_API_KEY=test",
                        "KAKAO_CLIENT_SECRET=test")
                .run(context -> {
                    assertThat(context.getEnvironment().getProperty("spring.servlet.multipart.max-file-size"))
                            .isEqualTo("30MB");
                    assertThat(context.getEnvironment().getProperty("spring.servlet.multipart.max-request-size"))
                            .isEqualTo("30MB");

                    VoiceUploadProperties upload = context.getBean(VoiceUploadProperties.class);
                    assertThat(upload.getMaxVoiceFileSize()).isEqualTo(DataSize.ofMegabytes(25));
                });
    }

    @Configuration
    @EnableAutoConfiguration
    @EnableConfigurationProperties(VoiceUploadProperties.class)
    static class UploadConfigTestConfiguration {
    }
}
