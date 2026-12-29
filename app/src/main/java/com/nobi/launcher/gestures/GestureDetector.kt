package com.nobi.launcher.gestures

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.max

private const val LONG_PRESS_MS = 500L
private const val RESCUE_PRESS_MS = 3000L
private const val DOUBLE_TAP_MS = 300L

/**
 * One detector for all home gestures. A three second hold always calls [onRescue],
 * so a bad gesture mapping can never lock the user out.
 */
fun Modifier.launcherGestures(
    settings: GestureSettings,
    onGesture: (Gesture) -> Unit,
    onRescue: () -> Unit,
): Modifier = composed {
    val current by rememberUpdatedState(settings)
    val gesture by rememberUpdatedState(onGesture)
    val rescue by rememberUpdatedState(onRescue)
    pointerInput(Unit) {
        var lastTap = 0L
        awaitEachGesture {
            val down = awaitFirstDown()
            val slop = viewConfiguration.touchSlop
            var last = down.position
            val path = mutableListOf(Pt(down.position.x, down.position.y))
            var travel = 0f
            var pointers = 1
            var endTime = down.uptimeMillis
            var held = 0 // 0 = not held, 1 = long press reached, 2 = rescue done
            var cancelled = false
            var elapsed = 0L
            while (true) {
                val still = travel <= slop && pointers == 1 && held < 2
                // Time left until the next hold stage. Finger jitter must not restart it.
                val target = if (held == 0) LONG_PRESS_MS else RESCUE_PRESS_MS
                val event = try {
                    if (still) withTimeout((target - elapsed).coerceAtLeast(1L)) { awaitPointerEvent() } else awaitPointerEvent()
                } catch (e: PointerEventTimeoutCancellationException) {
                    held++
                    elapsed = target
                    if (held == 2) rescue()
                    continue
                }
                if (event.changes.any { it.isConsumed }) cancelled = true
                pointers = max(pointers, event.changes.count { it.pressed })
                event.changes.firstOrNull { it.id == down.id }?.let {
                    last = it.position
                    path.add(Pt(it.position.x, it.position.y))
                    travel = max(travel, (it.position - down.position).getDistance())
                    endTime = it.uptimeMillis
                    elapsed = max(elapsed, endTime - down.uptimeMillis)
                }
                if (event.changes.none { it.pressed }) break
            }
            if (cancelled || held == 2) return@awaitEachGesture
            if (held == 1) {
                gesture(Gesture.LONG_PRESS)
                return@awaitEachGesture
            }
            if (pointers == 1 && GestureClassifier.isCircle(path, 56.dp.toPx())) {
                gesture(Gesture.CIRCLE)
                return@awaitEachGesture
            }
            val d = last - down.position
            when (val r = GestureClassifier.classify(
                d.x, d.y, travel, endTime - down.uptimeMillis, pointers,
                current.swipeDistanceDp().dp.toPx(), slop,
            )) {
                is GestureClassifier.Result.Found -> gesture(r.gesture)
                GestureClassifier.Result.Tap ->
                    if (down.uptimeMillis - lastTap <= DOUBLE_TAP_MS) {
                        lastTap = 0L
                        gesture(Gesture.DOUBLE_TAP)
                    } else lastTap = endTime
                GestureClassifier.Result.Nothing -> Unit
            }
        }
    }
}
