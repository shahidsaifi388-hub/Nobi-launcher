package com.nobi.launcher.gestures

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/** Detector for the test box. It keeps the scrolling page from taking the touch. */
fun Modifier.launcherGesturesConsuming(settings: GestureSettings, show: (String) -> Unit): Modifier =
    this
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(pass = PointerEventPass.Main)
                do {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
        .launcherGestures(
            settings,
            onGesture = { show("${it.label} → ${settings.actionFor(it).label}") },
            onRescue = { show("3 second hold → settings") },
        )
