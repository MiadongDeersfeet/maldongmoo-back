package com.maldongmu.api.global.support;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * Datetime policy for Maldongmu:
 * <ul>
 *   <li>Oracle {@code SYSDATE} / {@code DATE} columns store UTC wall-clock ({@link #STORAGE_ZONE}).</li>
 *   <li>REST API returns KST wall-clock {@link LocalDateTime} strings for user-facing fields.</li>
 * </ul>
 */
public final class AppDateTimeSupport {

    public static final ZoneId STORAGE_ZONE = ZoneOffset.UTC;
    public static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Seoul");

    private AppDateTimeSupport() {
    }

    public static LocalDate todayInDisplayZone() {
        return LocalDate.now(DISPLAY_ZONE);
    }

    public static LocalDateTime toDisplayDateTime(LocalDateTime storedUtc) {
        if (storedUtc == null) {
            return null;
        }
        return storedUtc
                .atZone(STORAGE_ZONE)
                .withZoneSameInstant(DISPLAY_ZONE)
                .toLocalDateTime();
    }
}
