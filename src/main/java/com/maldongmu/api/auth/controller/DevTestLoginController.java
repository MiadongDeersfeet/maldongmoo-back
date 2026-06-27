package com.maldongmu.api.auth.controller;

import com.maldongmu.api.auth.dto.MeResponse;
import com.maldongmu.api.auth.service.DevTestLoginService;
import com.maldongmu.api.global.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Local-only test login bypassing Kakao OAuth.
 * Requires {@code app.dev-test-login.enabled=true} and {@code local} profile.
 */
@RestController
@Profile("local")
@ConditionalOnProperty(prefix = "app.dev-test-login", name = "enabled", havingValue = "true")
@RequiredArgsConstructor
public class DevTestLoginController {

    private final DevTestLoginService devTestLoginService;

    @PostMapping("/api/dev/test-login/{accountKey}")
    public ApiResponse<MeResponse> login(
            @PathVariable String accountKey,
            HttpServletRequest request
    ) {
        MeResponse me = devTestLoginService.login(request, accountKey);
        return ApiResponse.success("테스트 계정으로 로그인했습니다.", me);
    }
}
