package com.maldongmu.api.recitation.support;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Check-in "today" uses Korea Standard Time so feed queries match user-facing dates.
 */
public final class CheckInDateSupport {

    public static final ZoneId CHECK_IN_ZONE = ZoneId.of("Asia/Seoul");

    private CheckInDateSupport() {
    }

    public static LocalDate today() {
        return LocalDate.now(CHECK_IN_ZONE);
    }
}
