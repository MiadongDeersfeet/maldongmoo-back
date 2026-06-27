package com.maldongmu.api.global.config;

import com.maldongmu.api.auth.oauth.CustomOAuth2UserService;
import com.maldongmu.api.auth.oauth.OAuth2LoginFailureHandler;
import com.maldongmu.api.auth.oauth.OAuth2LoginSuccessHandler;
import com.maldongmu.api.global.security.CustomAccessDeniedHandler;
import com.maldongmu.api.global.security.CustomAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
@Import(SessionCookieConfig.class)
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomAuthenticationEntryPoint authenticationEntryPoint;
    private final CustomAccessDeniedHandler accessDeniedHandler;
    private final CorsConfigurationSource corsConfigurationSource;
    private final ObjectProvider<ClientRegistrationRepository> clientRegistrationRepositoryProvider;
    private final ObjectProvider<CustomOAuth2UserService> customOAuth2UserServiceProvider;
    private final ObjectProvider<OAuth2LoginSuccessHandler> oauth2LoginSuccessHandlerProvider;
    private final ObjectProvider<OAuth2LoginFailureHandler> oauth2LoginFailureHandlerProvider;
    private final CookieCsrfTokenRepository csrfTokenRepository;

    @Value("${app.dev-test-login.enabled:false}")
    private boolean devTestLoginEnabled;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        CsrfTokenRequestAttributeHandler csrfRequestHandler = new CsrfTokenRequestAttributeHandler();
        csrfRequestHandler.setCsrfRequestAttributeName("_csrf");

        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(csrfRequestHandler)
                )
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .sessionFixation(sessionFixation -> sessionFixation.changeSessionId())
                )
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .authorizeHttpRequests(auth -> {
                    if (devTestLoginEnabled) {
                        auth.requestMatchers(HttpMethod.POST, "/api/dev/test-login/**").permitAll();
                    }
                    auth.requestMatchers(HttpMethod.GET, "/api/health").permitAll()
                            .requestMatchers(HttpMethod.GET, "/api/csrf").permitAll()
                            .requestMatchers("/oauth2/**", "/login/**", "/error").permitAll()
                            .requestMatchers(HttpMethod.GET, "/api/me").authenticated()
                            .requestMatchers("/api/**").authenticated()
                            .anyRequest().permitAll();
                });

        if (clientRegistrationRepositoryProvider.getIfAvailable() != null) {
            CustomOAuth2UserService userService = customOAuth2UserServiceProvider.getIfAvailable();
            OAuth2LoginSuccessHandler successHandler = oauth2LoginSuccessHandlerProvider.getIfAvailable();
            OAuth2LoginFailureHandler failureHandler = oauth2LoginFailureHandlerProvider.getIfAvailable();

            if (userService != null && successHandler != null && failureHandler != null) {
                http.oauth2Login(oauth2 -> oauth2
                        .userInfoEndpoint(userInfo -> userInfo.userService(userService))
                        .successHandler(successHandler)
                        .failureHandler(failureHandler)
                );
            }
        }

        return http.build();
    }
}

