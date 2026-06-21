package com.maldongmu.api.chat.websocket;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ChatStompDestinationSupportTest {

    @Test
    void parseRoomIdFromTopicDestination() {
        assertEquals(33L, ChatStompDestinationSupport.parseRoomIdFromTopicDestination("/topic/rooms/33/chat"));
        assertEquals(33L, ChatStompDestinationSupport.parseRoomIdFromTopicDestination("/topic/rooms/33/events"));
        assertNull(ChatStompDestinationSupport.parseRoomIdFromTopicDestination("/topic/rooms/abc/chat"));
        assertNull(ChatStompDestinationSupport.parseRoomIdFromTopicDestination("/topic/other"));
    }

    @Test
    void parseRoomIdFromAppDestination() {
        assertEquals(12L, ChatStompDestinationSupport.parseRoomIdFromAppDestination("/app/rooms/12/chat"));
        assertNull(ChatStompDestinationSupport.parseRoomIdFromAppDestination("/app/rooms/12/other"));
    }

    @Test
    void topicDestination() {
        assertEquals("/topic/rooms/5/chat", ChatStompDestinationSupport.topicDestination(5L));
    }
}
