package com.nobi.launcher.gallery

import android.graphics.Bitmap
import android.text.format.Formatter
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

@Composable
fun Viewer(
    items: List<Media>,
    start: Int,
    slideshow: Boolean,
    favorites: Set<String>,
    onClose: () -> Unit,
    onMoved: (Media) -> Unit,
    onShare: (Media) -> Unit,
    onDelete: (Media) -> Unit,
    onFavorite: (Media) -> Unit,
    onEdit: (Media) -> Unit,
    onWallpaper: (Media) -> Unit,
) {
    val context = LocalContext.current
    val pager = rememberPagerState(start) { items.size }
    var controls by remember { mutableStateOf(!slideshow) }
    var details by remember { mutableStateOf(false) }
    val current = items[pager.currentPage.coerceIn(0, items.lastIndex)]
    BackHandler(onBack = onClose)
    LaunchedEffect(pager.settledPage) { items.getOrNull(pager.settledPage)?.let(onMoved) }
    LaunchedEffect(slideshow) {
        while (slideshow) {
            delay(3000)
            pager.animateScrollToPage((pager.currentPage + 1) % items.size)
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pager) { page ->
            val m = items[page]
            if (m.video) {
                // Only the visible page plays.
                if (page == pager.settledPage) {
                    AndroidView(
                        { c ->
                            VideoView(c).apply {
                                setMediaController(MediaController(c).also { it.setAnchorView(this) })
                                setVideoURI(m.uri)
                                setOnPreparedListener { start() }
                            }
                        },
                        Modifier.fillMaxSize(),
                        onRelease = { it.stopPlayback() },
                    )
                }
            } else {
                ZoomImage(m) { controls = !controls }
            }
        }
        if (controls) {
            Row(Modifier.align(Alignment.TopStart).safeDrawingPadding().fillMaxWidth().background(Color(0x99000000))) {
                TextButton(onClose) { Text("← Back") }
                Text(current.name, Modifier.align(Alignment.CenterVertically), color = Color.White, maxLines = 1)
            }
            Row(
                Modifier.align(Alignment.BottomCenter).safeDrawingPadding().background(Color(0x99000000))
                    .horizontalScroll(rememberScrollState()),
            ) {
                TextButton({ onShare(current) }) { Text("Share") }
                TextButton({ onFavorite(current) }) { Text(if (current.uri.toString() in favorites) "★" else "☆") }
                if (!current.video) {
                    TextButton({ onEdit(current) }) { Text("Edit") }
                    TextButton({ onWallpaper(current) }) { Text("Wallpaper") }
                }
                TextButton({ details = true }) { Text("Info") }
                TextButton({ onDelete(current) }) { Text("Delete") }
            }
        }
        if (details) {
            AlertDialog(
                onDismissRequest = { details = false },
                confirmButton = { TextButton({ details = false }) { Text("OK") } },
                title = { Text(current.name) },
                text = {
                    Text(
                        "Album: ${current.album}\nDate: ${current.day}\n" +
                            "Size: ${Formatter.formatFileSize(context, current.size)}\n" +
                            "Dimensions: ${current.width} × ${current.height}",
                    )
                },
            )
        }
    }
}

/** Pinch or double tap to zoom. One finger still changes page when not zoomed. */
@Composable
private fun ZoomImage(m: Media, onTap: () -> Unit) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, m.uri) { value = MediaRepo.image(context, m.uri) }
    var scale by remember(m.uri) { mutableFloatStateOf(1f) }
    var offset by remember(m.uri) { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.fillMaxSize()
            .pointerInput(m.uri) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = {
                        scale = if (scale > 1f) 1f else 2.5f
                        offset = Offset.Zero
                    },
                )
            }
            .pointerInput(m.uri) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (scale > 1f || event.changes.count { it.pressed } > 1) {
                            scale = (scale * event.calculateZoom()).coerceIn(1f, 6f)
                            val maxX = size.width * (scale - 1) / 2
                            val maxY = size.height * (scale - 1) / 2
                            val moved = offset + event.calculatePan()
                            offset = Offset(moved.x.coerceIn(-maxX, maxX), moved.y.coerceIn(-maxY, maxY))
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        bitmap?.let {
            Image(
                it.asImageBitmap(), m.name,
                Modifier.fillMaxSize().graphicsLayer(
                    scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y,
                ),
                contentScale = ContentScale.Fit,
            )
        }
    }
}
