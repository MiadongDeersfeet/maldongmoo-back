package com.maldongmu.api.room.websocket;

public final class RoomEventDestinationSupport {

    private RoomEventDestinationSupport() {
    }

    public static String eventsTopicDestination(Long roomId) {
        return "/topic/rooms/" + roomId + "/events";
    }
}
