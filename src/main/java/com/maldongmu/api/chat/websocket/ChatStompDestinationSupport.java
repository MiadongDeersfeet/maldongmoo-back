package com.maldongmu.api.chat.websocket;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses room-scoped STOMP destinations for chat.
 */
public final class ChatStompDestinationSupport {

    private static final Pattern TOPIC_ROOM_CHANNEL =
            Pattern.compile("^/topic/rooms/(\\d+)/(chat|chat-reactions|events)$");

    private static final Pattern APP_ROOM_CHAT =
            Pattern.compile("^/app/rooms/(\\d+)/chat$");

    private ChatStompDestinationSupport() {
    }

    public static Long parseRoomIdFromTopicDestination(String destination) {
        if (destination == null) {
            return null;
        }
        Matcher matcher = TOPIC_ROOM_CHANNEL.matcher(destination);
        if (!matcher.matches()) {
            return null;
        }
        return Long.valueOf(matcher.group(1));
    }

    public static Long parseRoomIdFromAppDestination(String destination) {
        if (destination == null) {
            return null;
        }
        Matcher matcher = APP_ROOM_CHAT.matcher(destination);
        if (!matcher.matches()) {
            return null;
        }
        return Long.valueOf(matcher.group(1));
    }

    public static String topicDestination(Long roomId) {
        return "/topic/rooms/" + roomId + "/chat";
    }

    public static String reactionsTopicDestination(Long roomId) {
        return "/topic/rooms/" + roomId + "/chat-reactions";
    }
}
