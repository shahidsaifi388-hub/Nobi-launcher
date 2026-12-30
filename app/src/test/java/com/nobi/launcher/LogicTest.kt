package com.nobi.launcher

import com.nobi.launcher.apps.AppEntry
import com.nobi.launcher.apps.ShapeLink
import com.nobi.launcher.clock.TimeCode
import com.nobi.launcher.data.*
import com.nobi.launcher.gestures.*
import com.nobi.launcher.phone.Contact
import com.nobi.launcher.phone.T9
import com.nobi.launcher.search.AppSearch
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class LogicTest {
    private val now = ZonedDateTime.of(2026, 12, 29, 16, 5, 9, 0, ZoneId.of("Asia/Kolkata"))

    @Test fun time24h() {
        assertEquals("16:05", TimeCode.format(now, ClockSettings(), Locale.US).time)
    }

    @Test fun time12hWithSeconds() {
        val t = TimeCode.format(now, ClockSettings(use24h = false, showSeconds = true), Locale.US)
        assertEquals("04:05:09", t.time)
        assertEquals("PM", t.suffix)
        assertEquals("TUESDAY  ·  29 DEC", t.date)
    }

    @Test fun ticksAlignToBoundaries() {
        assertEquals(750, TimeCode.millisToNextTick(10_250, true))
        assertEquals(49_750, TimeCode.millisToNextTick(10_250, false))
    }

    @Test fun boundsAreClamped() {
        val c = ClockSettings(x = 5f, y = -1f, opacity = 0f, scale = Float.NaN).sanitized()
        assertEquals(1f, c.x, 0f); assertEquals(0f, c.y, 0f)
        assertEquals(0.15f, c.opacity, 0f); assertEquals(0.7f, c.scale, 0f)
    }

    @Test fun settingsSurviveARoundTrip() {
        val s = AppSettings(
            clock = ClockSettings(style = ClockStyle.GRID, x = 0.1f, use24h = false),
            gestures = GestureSettings().with(Gesture.SWIPE_UP, Binding(GestureAction.FAVORITES)),
            wallpaper = WallpaperSettings(file = "wallpaper_1", zoom = 2f),
            favorites = setOf("a/b"), shapes = listOf(ShapeLink("a/b", "1,2;3,4")),
            latOpens = mapOf("2026-12-29|a/b" to 2),
        )
        assertEquals(s, SettingsCodec.decode(SettingsCodec.encode(s)))
    }

    @Test fun badValuesFallBackToDefaults() {
        val s = SettingsCodec.decode(mapOf("c.style" to "NOPE", "c.x" to "abc", "g.SWIPE_UP" to "??"))
        assertEquals(AppSettings().clock, s.clock)
        assertEquals(GestureAction.LIBRARY, s.gestures.actionFor(Gesture.SWIPE_UP))
    }

    @Test fun defaultGestures() {
        val g = GestureSettings()
        assertEquals(GestureAction.SEARCH, g.actionFor(Gesture.SWIPE_DOWN))
        assertEquals(GestureAction.CLOCK_STUDIO, g.actionFor(Gesture.LONG_PRESS))
        assertEquals(GestureAction.NONE, g.actionFor(Gesture.TWO_FINGER_TAP))
    }

    @Test fun warnsWhenSettingsUnreachable() {
        val g = GestureSettings().with(Gesture.LONG_PRESS, Binding(GestureAction.NONE))
        assertTrue(g.warnings().any { "3 seconds" in it })
    }

    @Test fun classifiesTouches() {
        fun c(dx: Float, dy: Float, travel: Float, ms: Long, n: Int) =
            GestureClassifier.classify(dx, dy, travel, ms, n, 100f, 10f)
        assertEquals(GestureClassifier.Result.Found(Gesture.SWIPE_UP), c(5f, -150f, 150f, 200, 1))
        assertEquals(GestureClassifier.Result.Tap, c(1f, 1f, 2f, 80, 1))
        assertEquals(GestureClassifier.Result.Found(Gesture.TWO_FINGER_TAP), c(0f, 0f, 2f, 80, 2))
        assertEquals(GestureClassifier.Result.Nothing, c(150f, 20f, 150f, 200, 1))
    }

    @Test fun circleOpensLibraryButSwipeDoesNot() {
        val circle = (0..30).map {
            val a = it / 30.0 * 2 * Math.PI
            Pt(200 + 100 * Math.cos(a).toFloat(), 200 + 100 * Math.sin(a).toFloat())
        }
        assertTrue(GestureClassifier.isCircle(circle, 50f))
        assertTrue(GestureClassifier.isCircle(circle.reversed(), 50f))
        assertFalse(GestureClassifier.isCircle(circle.take(15), 50f))
        assertFalse(GestureClassifier.isCircle((0..20).map { Pt(100f, 500f - it * 20) }, 50f))
        assertEquals(GestureAction.LIBRARY, GestureSettings().actionFor(Gesture.CIRCLE))
    }

    @Test fun dialpadFindsNamesAndNumbers() {
        val list = listOf(Contact(1, "a", "Rahul Sharma", "+91 98765 43210", false), Contact(2, "b", "Mom", "12345", true))
        assertEquals("Rahul Sharma", T9.matches(list, "7427").single().name) // SHAR
        assertEquals("Mom", T9.matches(list, "666").single().name)
        assertEquals("Rahul Sharma", T9.matches(list, "98765").single().name)
        assertTrue(T9.matches(list, "").isEmpty())
        assertEquals("01:05", T9.duration(65))
        assertEquals("1:00:00", T9.duration(3600))
    }

    private val apps = listOf(AppEntry("Camera", "c", "c"), AppEntry("WhatsCal", "w", "w"), AppEntry("calendar", "k", "k"))

    @Test fun searchIgnoresCaseAndRanksPrefix() {
        assertEquals(listOf("calendar", "WhatsCal"), AppSearch.filter(apps, "CAL").map { it.label })
        assertEquals(3, AppSearch.filter(apps, " ").size)
        assertTrue(AppSearch.filter(apps, "zzz").isEmpty())
    }

    @Test fun shapesMatch() {
        val v = Shapes.decode("15,20;50,80;85,20")
        assertTrue(Shapes.score(v, Shapes.decode("150,210;500,805;850,190")) < Shapes.MATCH)
        assertTrue(Shapes.score(v, Shapes.lat(0)) > Shapes.MATCH)
    }
}
