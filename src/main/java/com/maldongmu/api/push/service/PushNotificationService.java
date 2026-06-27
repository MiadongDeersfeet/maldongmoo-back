package com.maldongmu.api.push.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.maldongmu.api.member.domain.Member;
import com.maldongmu.api.member.mapper.MemberMapper;
import com.maldongmu.api.push.config.PushProperties;
import com.maldongmu.api.push.domain.PushSubscription;
import com.maldongmu.api.push.dto.PushSubscribeRequest;
import com.maldongmu.api.push.mapper.PushSubscriptionMapper;
import com.maldongmu.api.room.domain.Room;
import com.maldongmu.api.room.dto.RoomMemberResponse;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import nl.martijndwars.webpush.Subscription;
import org.apache.http.HttpResponse;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.stereotype.Service;

import java.security.GeneralSecurityException;
import java.security.Security;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class PushNotificationService {

    private static final String CERT_TYPE_VOICE = "VOICE";
    private static final String CERT_TYPE_COUNTER = "COUNTER";

    private final PushProperties pushProperties;
    private final PushSubscriptionMapper pushSubscriptionMapper;
    private final RoomMemberMapper roomMemberMapper;
    private final RoomMapper roomMapper;
    private final MemberMapper memberMapper;
    private final ObjectMapper objectMapper;

    private volatile PushService pushService;

    public void upsertSubscription(Long memberId, PushSubscribeRequest request, String userAgent) {
        PushSubscription subscription = new PushSubscription();
        subscription.setMemberId(memberId);
        subscription.setEndpoint(request.endpoint().trim());
        subscription.setP256dhKey(request.p256dhKey().trim());
        subscription.setAuthKey(request.authKey().trim());
        subscription.setUserAgent(userAgent);
        pushSubscriptionMapper.upsert(subscription);
    }

    public void removeSubscription(Long memberId, String endpoint) {
        if (endpoint == null || endpoint.isBlank()) {
            return;
        }
        pushSubscriptionMapper.deleteByMemberIdAndEndpoint(memberId, endpoint.trim());
    }

    public void sendEncouragePush(Long roomId, Long actorMemberId, Long targetMemberId) {
        if (!pushProperties.isReady() || targetMemberId == null || actorMemberId == null) {
            return;
        }

        String actorName = resolveMemberName(actorMemberId);
        String roomName = resolveRoomName(roomId);
        Map<String, Object> payload = basePayload(
                "ENCOURAGE",
                roomName,
                actorName + "님이 함께 암송하고 싶어해요",
                "encourage-" + roomId + "-" + targetMemberId,
                "/rooms/" + roomId
        );
        payload.put("roomId", roomId);

        sendToMember(targetMemberId, payload);
    }

    public void sendCheckInCreatedPush(Long roomId, Long actorMemberId, String certType) {
        if (!pushProperties.isReady() || roomId == null || actorMemberId == null) {
            return;
        }

        String actorName = resolveMemberName(actorMemberId);
        String roomName = resolveRoomName(roomId);
        String certLabel = CERT_TYPE_COUNTER.equals(certType) ? "계수기 인증" : "녹음 인증";
        Map<String, Object> payload = basePayload(
                "CHECK_IN_CREATED",
                roomName,
                actorName + "님이 " + certLabel + "을 완료했어요",
                "check-in-" + roomId + "-" + actorMemberId,
                "/rooms/" + roomId + "?tab=cert"
        );
        payload.put("roomId", roomId);
        payload.put("tab", "cert");

        sendToRoomMembersExcept(roomId, actorMemberId, payload);
    }

    public void sendAmenPush(Long roomId, Long checkInOwnerMemberId, Long actorMemberId) {
        if (!pushProperties.isReady()
                || roomId == null
                || checkInOwnerMemberId == null
                || actorMemberId == null
                || checkInOwnerMemberId.equals(actorMemberId)) {
            return;
        }

        String actorName = resolveMemberName(actorMemberId);
        String roomName = resolveRoomName(roomId);
        Map<String, Object> payload = basePayload(
                "AMEN",
                roomName,
                actorName + "님이 아멘으로 화답했어요",
                "amen-" + roomId + "-" + checkInOwnerMemberId + "-" + System.currentTimeMillis(),
                "/rooms/" + roomId + "?tab=cert"
        );
        payload.put("roomId", roomId);
        payload.put("tab", "cert");

        sendToMember(checkInOwnerMemberId, payload);
    }

    public void sendChatPush(
            Long roomId,
            Long senderMemberId,
            String senderName,
            String messagePreview
    ) {
        if (!pushProperties.isReady() || roomId == null || senderMemberId == null) {
            return;
        }

        String roomName = resolveRoomName(roomId);
        String preview = truncate(messagePreview, 120);
        Map<String, Object> payload = basePayload(
                "CHAT",
                roomName,
                senderName + ": " + preview,
                "room-" + roomId,
                "/rooms/" + roomId + "?tab=chat"
        );
        payload.put("roomId", roomId);
        payload.put("tab", "chat");
        payload.put("senderName", senderName);
        payload.put("preview", preview);

        sendToRoomMembersExcept(roomId, senderMemberId, payload);
    }

    private void sendToRoomMembersExcept(Long roomId, Long excludeMemberId, Map<String, Object> payload) {
        List<RoomMemberResponse> members = roomMemberMapper.findActiveMembersByRoomId(roomId);
        if (members == null || members.isEmpty()) {
            return;
        }

        for (RoomMemberResponse member : members) {
            if (member.memberId() == null || Objects.equals(member.memberId(), excludeMemberId)) {
                continue;
            }
            sendToMember(member.memberId(), payload);
        }
    }

    private void sendToMember(Long memberId, Map<String, Object> payload) {
        List<PushSubscription> subscriptions = pushSubscriptionMapper.findByMemberId(memberId);
        if (subscriptions == null || subscriptions.isEmpty()) {
            return;
        }

        String bodyJson;
        try {
            bodyJson = objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            log.warn("Failed to serialize push payload for memberId={}", memberId, exception);
            return;
        }

        PushService service = getPushService();
        if (service == null) {
            return;
        }

        for (PushSubscription stored : subscriptions) {
            deliverToSubscription(service, stored, bodyJson);
        }
    }

    private void deliverToSubscription(PushService service, PushSubscription stored, String bodyJson) {
        try {
            Subscription subscription = new Subscription(
                    stored.getEndpoint(),
                    new Subscription.Keys(stored.getP256dhKey(), stored.getAuthKey())
            );
            Notification notification = new Notification(subscription, bodyJson);
            HttpResponse response = service.send(notification);
            int statusCode = response.getStatusLine().getStatusCode();
            if (statusCode == 404 || statusCode == 410) {
                pushSubscriptionMapper.deleteById(stored.getPushSubscriptionId());
            } else if (statusCode >= 400) {
                log.warn(
                        "Push delivery failed. subscriptionId={}, status={}",
                        stored.getPushSubscriptionId(),
                        statusCode
                );
            }
        } catch (Exception exception) {
            log.warn("Push delivery error. subscriptionId={}", stored.getPushSubscriptionId(), exception);
        }
    }

    private PushService getPushService() {
        if (!pushProperties.isReady()) {
            return null;
        }

        PushService cached = pushService;
        if (cached != null) {
            return cached;
        }

        synchronized (this) {
            if (pushService != null) {
                return pushService;
            }

            try {
                if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
                    Security.addProvider(new BouncyCastleProvider());
                }

                PushService service = new PushService(
                        pushProperties.getVapidPublicKey().trim(),
                        pushProperties.getVapidPrivateKey().trim(),
                        pushProperties.getSubject().trim()
                );
                pushService = service;
                return service;
            } catch (GeneralSecurityException exception) {
                log.error("Failed to initialize Web Push service", exception);
                return null;
            }
        }
    }

    private Map<String, Object> basePayload(
            String type,
            String title,
            String body,
            String tag,
            String url
    ) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", type);
        payload.put("title", title == null || title.isBlank() ? "말동무" : title);
        payload.put("body", body);
        payload.put("tag", tag);
        payload.put("url", url);
        return payload;
    }

    private String resolveMemberName(Long memberId) {
        Member member = memberMapper.findById(memberId);
        if (member == null || member.getMemberName() == null || member.getMemberName().isBlank()) {
            return "말동무";
        }
        return member.getMemberName().trim();
    }

    private String resolveRoomName(Long roomId) {
        Room room = roomMapper.findById(roomId);
        if (room == null || room.getRoomName() == null || room.getRoomName().isBlank()) {
            return "말동무";
        }
        return room.getRoomName().trim();
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.length() <= maxLength) {
            return trimmed;
        }
        return trimmed.substring(0, Math.max(0, maxLength - 1)) + "…";
    }
}
