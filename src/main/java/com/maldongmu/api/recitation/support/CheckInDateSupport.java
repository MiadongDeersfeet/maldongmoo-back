package com.maldongmu.api.recitation.support;

import com.maldongmu.api.global.support.AppDateTimeSupport;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Check-in "today" uses Korea Standard Time so feed queries match user-facing dates.
 */
public final class CheckInDateSupport {

    public static final ZoneId CHECK_IN_ZONE = AppDateTimeSupport.DISPLAY_ZONE;

    private CheckInDateSupport() {
    }

    public static LocalDate today() {
        return AppDateTimeSupport.todayInDisplayZone();
    }
}
