package com.mrbastim.standbymode.ui.standby

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

internal data class WorldClockTimes(
    val local: ZonedDateTime,
    val remote: ZonedDateTime,
    val offsetHours: String,
)

/** Both clocks and their difference refer to the same instant, even in a DST overlap. */
internal fun worldClockTimes(instant: Instant, localZone: ZoneId, remoteZone: ZoneId): WorldClockTimes {
    val local = instant.atZone(localZone)
    val remote = instant.atZone(remoteZone)
    val seconds = remote.offset.totalSeconds - local.offset.totalSeconds
    val magnitude = abs(seconds)
    val difference = buildString {
        append(when { seconds > 0 -> "+"; seconds < 0 -> "−"; else -> "" })
        append(magnitude / 3600)
        if (magnitude % 3600 != 0) {
            append(String.format(Locale.ROOT, ":%02d", magnitude / 60 % 60))
        }
    }
    return WorldClockTimes(local, remote, difference)
}

internal fun formatWorldDate(time: ZonedDateTime, pattern: String, locale: Locale): String =
    time.format(DateTimeFormatter.ofPattern(pattern, locale))
