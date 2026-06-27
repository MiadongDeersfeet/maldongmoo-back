package com.maldongmu.api.push.mapper;

import com.maldongmu.api.push.domain.PushSubscription;

import java.util.List;

public interface PushSubscriptionMapper {

    List<PushSubscription> findByMemberId(Long memberId);

    int upsert(PushSubscription subscription);

    int deleteByMemberIdAndEndpoint(Long memberId, String endpoint);

    int deleteById(Long pushSubscriptionId);
}
