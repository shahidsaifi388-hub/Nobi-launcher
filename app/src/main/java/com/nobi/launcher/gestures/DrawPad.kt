package com.nobi.launcher.gestures

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/** Full screen where one stroke is drawn. */
@Composable
fun DrawPad(message: String, onShape: (List<Pt>) -> Unit, onClose: () -> Unit) {
    val points = remember { mutableStateListOf<Pt>() }
    val done by rememberUpdatedState(onShape)
    BackHandler(onBack = onClose)
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f))) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { points.clear(); points.add(Pt(it.x, it.y)) },
                    onDragEnd = { if (Shapes.length(points) > 40.dp.toPx()) done(points.toList()); points.clear() },
                    onDragCancel = { points.clear() },
                    onDrag = { change, _ -> change.consume(); points.add(Pt(change.position.x, change.position.y)) },
                )
            },
        ) {
            for (i in 1 until points.size) {
                drawLine(
                    Color.White,
                    androidx.compose.ui.geometry.Offset(points[i - 1].x, points[i - 1].y),
                    androidx.compose.ui.geometry.Offset(points[i].x, points[i].y),
                    4.dp.toPx(), StrokeCap.Round,
                )
            }
        }
        Text(message, Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(24.dp))
        TextButton(onClose, Modifier.align(Alignment.BottomCenter).safeDrawingPadding()) { Text("Close") }
    }
}
