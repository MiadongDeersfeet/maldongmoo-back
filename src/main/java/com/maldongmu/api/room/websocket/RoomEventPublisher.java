package com.maldongmu.api.room.websocket;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/**
 * Broadcasts room-scoped events to {@code /topic/rooms/{roomId}/events}.
 * TODO: consider publishing after transaction commit via TransactionSynchronizationManager.
 */
@Component
@RequiredArgsConstructor
public class RoomEventPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public void publishSectionUpdated(Long roomId, Long sectionId, Long memberId) {
        publish(RoomEventMessage.of(RoomEventType.SECTION_UPDATED, roomId, sectionId, null, memberId));
    }

    public void publishCheckInCreated(Long roomId, Long checkInId, Long memberId) {
        publish(RoomEventMessage.of(RoomEventType.CHECK_IN_CREATED, roomId, null, checkInId, memberId));
    }

    public void publishCheckInUpdated(Long roomId, Long checkInId, Long memberId) {
        publish(RoomEventMessage.of(RoomEventType.CHECK_IN_UPDATED, roomId, null, checkInId, memberId));
    }

    public void publishAmenUpdated(Long roomId, Long checkInId, Long memberId) {
        publish(RoomEventMessage.of(RoomEventType.AMEN_UPDATED, roomId, null, checkInId, memberId));
    }

    public void publishChatReadUpdated(Long roomId, Long memberId) {
        publish(RoomEventMessage.of(RoomEventType.CHAT_READ_UPDATED, roomId, null, null, memberId));
    }

    public void publishRoomMemberLeft(Long roomId, Long memberId) {
        publish(RoomEventMessage.of(RoomEventType.ROOM_MEMBER_LEFT, roomId, null, null, memberId));
    }

    public void publishRoomClosed(Long roomId, Long memberId) {
        publish(RoomEventMessage.of(RoomEventType.ROOM_CLOSED, roomId, null, null, memberId));
    }

    private void publish(RoomEventMessage message) {
        if (message.roomId() == null) {
            return;
        }
        messagingTemplate.convertAndSend(RoomEventDestinationSupport.eventsTopicDestination(message.roomId()), message);
    }
}
