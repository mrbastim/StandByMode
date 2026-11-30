package com.mrbastim.standbymode.ui.standby

import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class WorldClockPresentationTest {
    private fun clocks(instant: String, local: String, remote: String) = worldClockTimes(
        Instant.parse(instant), ZoneId.of(local), ZoneId.of(remote),
    )

    @Test fun tokyoCrossesMidnightFromMoscow() {
        val times = clocks("2026-11-30T19:11:00Z", "Europe/Moscow", "Asia/Tokyo")
        assertEquals("22:11", times.local.toLocalTime().toString())
        assertEquals("2026-12-01T04:11+09:00[Asia/Tokyo]", times.remote.toString())
        assertEquals("+6", times.offsetHours)
        assertEquals("30 ноября, пн", formatWorldDate(times.local, "d MMMM, EEE", Locale.forLanguageTag("ru")))
    }

    @Test fun differenceUsesOffsetsAtInstantIncludingDst() {
        assertEquals("−5", clocks("2026-01-15T12:00:00Z", "UTC", "America/New_York").offsetHours)
        assertEquals("−4", clocks("2026-07-15T12:00:00Z", "UTC", "America/New_York").offsetHours)
        // The two occurrences of 01:30 must not collapse into the earlier offset.
        val before = clocks("2026-11-01T05:30:00Z", "America/New_York", "UTC")
        val after = clocks("2026-11-01T06:30:00Z", "America/New_York", "UTC")
        assertEquals(before.local.toLocalTime(), after.local.toLocalTime())
        assertEquals("+4", before.offsetHours)
        assertEquals("+5", after.offsetHours)
        assertEquals(Instant.parse("2026-11-01T06:30:00Z"), after.remote.toInstant())
    }

    @Test fun fractionalOffsetsKeepMinutesAndSign() {
        assertEquals("+5:30", clocks("2026-11-30T12:00:00Z", "UTC", "Asia/Kolkata").offsetHours)
        assertEquals("+5:45", clocks("2026-11-30T12:00:00Z", "UTC", "Asia/Kathmandu").offsetHours)
        assertEquals("−0:15", clocks("2026-11-30T12:00:00Z", "Asia/Kathmandu", "Asia/Kolkata").offsetHours)
        assertEquals("0", clocks("2026-11-30T12:00:00Z", "Europe/Moscow", "Europe/Istanbul").offsetHours)
    }
}
