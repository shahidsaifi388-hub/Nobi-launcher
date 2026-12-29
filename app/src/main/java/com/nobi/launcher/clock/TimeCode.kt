package com.nobi.launcher.clock

import com.nobi.launcher.data.ClockSettings
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ClockText(val time: String, val suffix: String, val date: String)

object TimeCode {
    fun format(now: ZonedDateTime, s: ClockSettings, locale: Locale): ClockText {
        // Digits stay 0-9 so the geometric glyphs can draw them.
        val pattern = (if (s.use24h) "HH:mm" else "hh:mm") + if (s.showSeconds) ":ss" else ""
        val time = DateTimeFormatter.ofPattern(pattern, Locale.ROOT).format(now)
        val suffix = if (s.use24h) "" else DateTimeFormatter.ofPattern("a", locale).format(now).uppercase(locale)
        val parts = listOfNotNull(
            if (s.showWeekday) DateTimeFormatter.ofPattern("EEEE", locale).format(now) else null,
            if (s.showDate) DateTimeFormatter.ofPattern(s.dateFormat.pattern, locale).format(now) else null,
        )
        return ClockText(time, suffix, parts.joinToString("  ·  ").uppercase(locale))
    }

    /** Sleep until the next second or minute boundary. */
    fun millisToNextTick(nowMillis: Long, seconds: Boolean): Long {
        val step = if (seconds) 1000L else 60_000L
        return step - Math.floorMod(nowMillis, step)
    }
}
