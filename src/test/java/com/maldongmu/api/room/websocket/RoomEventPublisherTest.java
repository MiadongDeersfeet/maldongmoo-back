package com.maldongmu.api.room.websocket;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RoomEventPublisherTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private RoomEventPublisher roomEventPublisher;

    @Test
    void publishSectionUpdatedUsesEventsDestination() {
        roomEventPublisher.publishSectionUpdated(7L, 3L, 1L);

        ArgumentCaptor<String> destinationCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<RoomEventMessage> messageCaptor = ArgumentCaptor.forClass(RoomEventMessage.class);
        verify(messagingTemplate).convertAndSend(destinationCaptor.capture(), messageCaptor.capture());

        assertEquals("/topic/rooms/7/events", destinationCaptor.getValue());
        assertEquals(RoomEventType.SECTION_UPDATED, messageCaptor.getValue().type());
        assertEquals(7L, messageCaptor.getValue().roomId());
        assertEquals(3L, messageCaptor.getValue().sectionId());
        assertEquals(1L, messageCaptor.getValue().memberId());
    }
}
