package com.maldongmu.api.push.dto;

import jakarta.validation.constraints.NotBlank;

public record PushSubscribeRequest(
        @NotBlank String endpoint,
        @NotBlank String p256dhKey,
        @NotBlank String authKey
) {
}
