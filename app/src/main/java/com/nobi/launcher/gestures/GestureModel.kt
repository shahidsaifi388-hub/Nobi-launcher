package com.nobi.launcher.gestures

import kotlin.math.abs
import kotlin.math.hypot

enum class Gesture(val label: String) {
    SWIPE_DOWN("Swipe down"),
    SWIPE_UP("Swipe up"),
    DOUBLE_TAP("Double tap"),
    LONG_PRESS("Long press"),
    TWO_FINGER_TAP("Two-finger tap"),
}

enum class GestureAction(val label: String) {
    SEARCH("Open app search"),
    LIBRARY("Open app library"),
    CLOCK_STUDIO("Open Clock Studio"),
    GESTURE_STUDIO("Open Gesture Studio"),
    SETTINGS("Open Nobi settings"),
    ANDROID_SETTINGS("Open Android Settings"),
    FAVORITES("Show favorites"),
    DRAW("Draw a shape to open an app"),
    NONE("No action"),
}

data class Binding(val action: GestureAction, val enabled: Boolean = true)

data class GestureSettings(
    val bindings: Map<Gesture, Binding> = DEFAULTS,
    val sensitivity: Float = 0.5f,
) {
    fun binding(g: Gesture): Binding = bindings[g] ?: DEFAULTS.getValue(g)

    fun actionFor(g: Gesture): GestureAction =
        binding(g).let { if (it.enabled) it.action else GestureAction.NONE }

    fun with(g: Gesture, b: Binding) = copy(bindings = bindings + (g to b))

    /** Minimum swipe distance in dp: higher sensitivity means a shorter swipe. */
    fun swipeDistanceDp(): Float = 140f - 100f * sensitivity.coerceIn(0f, 1f)

    fun warnings(): List<String> {
        val out = mutableListOf<String>()
        val active = Gesture.entries.map { it to actionFor(it) }.filter { it.second != GestureAction.NONE }
        active.groupBy({ it.second }, { it.first.label }).forEach { (action, gestures) ->
            if (gestures.size > 1) out += "${gestures.joinToString()} all do: ${action.label}"
        }
        val opensSettings = setOf(GestureAction.SETTINGS, GestureAction.CLOCK_STUDIO, GestureAction.GESTURE_STUDIO)
        if (active.none { it.second in opensSettings }) {
            out += "No gesture opens settings. Hold the home screen for 3 seconds to get back."
        }
        return out
    }

    companion object {
        val DEFAULTS: Map<Gesture, Binding> = mapOf(
            Gesture.SWIPE_DOWN to Binding(GestureAction.SEARCH),
            Gesture.SWIPE_UP to Binding(GestureAction.LIBRARY),
            Gesture.DOUBLE_TAP to Binding(GestureAction.SEARCH),
            Gesture.LONG_PRESS to Binding(GestureAction.CLOCK_STUDIO),
            Gesture.TWO_FINGER_TAP to Binding(GestureAction.NONE, enabled = false),
        )
    }
}

/** Decides what a finished touch was. Distances are in pixels. */
object GestureClassifier {
    sealed interface Result {
        data class Found(val gesture: Gesture) : Result
        data object Tap : Result
        data object Nothing : Result
    }

    fun classify(
        dx: Float, dy: Float, maxTravel: Float, durationMs: Long, pointers: Int,
        swipeDistance: Float, slop: Float,
    ): Result = when {
        pointers == 2 -> if (maxTravel <= slop * 2 && durationMs < 350) Result.Found(Gesture.TWO_FINGER_TAP) else Result.Nothing
        pointers > 2 -> Result.Nothing
        abs(dy) >= swipeDistance && abs(dy) > abs(dx) * 1.5f ->
            Result.Found(if (dy > 0) Gesture.SWIPE_DOWN else Gesture.SWIPE_UP)
        maxTravel <= slop && hypot(dx, dy) <= slop && durationMs < 300 -> Result.Tap
        else -> Result.Nothing
    }
}
