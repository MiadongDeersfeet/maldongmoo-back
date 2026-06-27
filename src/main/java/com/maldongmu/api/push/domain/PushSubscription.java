package com.maldongmu.api.push.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class PushSubscription {

    private Long pushSubscriptionId;
    private Long memberId;
    private String endpoint;
    private String p256dhKey;
    private String authKey;
    private String userAgent;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
