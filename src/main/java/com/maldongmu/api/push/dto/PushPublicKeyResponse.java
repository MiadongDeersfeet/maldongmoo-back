package com.maldongmu.api.push.dto;

public record PushPublicKeyResponse(
        boolean enabled,
        String publicKey
) {
}
