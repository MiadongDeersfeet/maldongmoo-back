package com.maldongmu.api.health;

import com.maldongmu.api.global.response.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    @GetMapping("/api/health")
    public ApiResponse<HealthData> health() {
        return ApiResponse.success(
                "말동무 API가 정상 동작 중입니다.",
                new HealthData("UP")
        );
    }

    public record HealthData(String status) {
    }
}
