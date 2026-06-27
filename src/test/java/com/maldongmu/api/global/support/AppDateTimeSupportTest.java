package com.maldongmu.api.global.support;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppDateTimeSupportTest {

    @Test
    void toDisplayDateTimeConvertsUtcToKst() {
        LocalDateTime storedUtc = LocalDateTime.of(2026, 6, 13, 14, 30, 0);

        LocalDateTime display = AppDateTimeSupport.toDisplayDateTime(storedUtc);

        assertEquals(LocalDateTime.of(2026, 6, 13, 23, 30, 0), display);
    }

    @Test
    void toDisplayDateTimeReturnsNullForNullInput() {
        assertEquals(null, AppDateTimeSupport.toDisplayDateTime(null));
    }
}
