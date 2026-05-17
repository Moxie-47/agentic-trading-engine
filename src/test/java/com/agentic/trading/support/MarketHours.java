package com.agentic.trading.support;

import org.junit.jupiter.api.Assumptions;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** Skips test when outside NSE/BSE trading session (IST Mon-Fri 09:15-15:30). */
public final class MarketHours {

    private MarketHours() {}

    public static void assumeOpen() {
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("Asia/Kolkata"));
        DayOfWeek dow = now.getDayOfWeek();
        Assumptions.assumeTrue(
            dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY,
            "weekend — market closed");
        LocalTime t = now.toLocalTime();
        Assumptions.assumeTrue(
            !t.isBefore(LocalTime.of(9, 15)) && !t.isAfter(LocalTime.of(15, 30)),
            "outside session: " + t);
    }
}
