package com.nobi.launcher.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.nobi.launcher.data.ImageFit
import com.nobi.launcher.data.WallpaperSettings
import java.io.File
import java.io.IOException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WallpaperFiles {
    private const val MAX_SIDE = 2400

    /** Copies the picked photo into app storage so it survives being moved or deleted. */
    suspend fun import(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        val target = File(context.filesDir, "wallpaper_${System.currentTimeMillis()}")
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            input.use { src -> target.outputStream().use { src.copyTo(it) } }
            if (decode(context, target.name) == null) {
                target.delete()
                null
            } else target.name
        } catch (e: IOException) {
            target.delete(); null
        } catch (e: SecurityException) {
            target.delete(); null
        }
    }

    /** Null when the file is missing or cannot be read; the system wallpaper then shows. */
    suspend fun decode(context: Context, name: String): Bitmap? = withContext(Dispatchers.IO) {
        if (name.isEmpty()) return@withContext null
        val file = File(context.filesDir, name)
        if (!file.isFile) return@withContext null
        try {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
                val side = max(info.size.width, info.size.height)
                if (side > MAX_SIDE) {
                    decoder.setTargetSize(info.size.width * MAX_SIDE / side, info.size.height * MAX_SIDE / side)
                }
            }
        } catch (e: IOException) {
            null
        }
    }

    fun cleanUp(context: Context, keep: String) {
        context.filesDir.listFiles()?.filter { it.name.startsWith("wallpaper_") && it.name != keep }?.forEach { it.delete() }
    }
}

@Composable
fun WallpaperLayer(w: WallpaperSettings, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, w.file) { value = WallpaperFiles.decode(context, w.file) }
    Box(modifier.fillMaxSize()) {
        bitmap?.let { b ->
            val image = b.asImageBitmap()
            Canvas(Modifier.fillMaxSize().background(Color.Black)) {
                val sx = size.width / image.width
                val sy = size.height / image.height
                val scale = (if (w.fit == ImageFit.FILL) max(sx, sy) else min(sx, sy)) * w.zoom
                val dw = image.width * scale
                val dh = image.height * scale
                val left = (size.width - dw) / 2 + w.offsetX * max(0f, (dw - size.width) / 2)
                val top = (size.height - dh) / 2 + w.offsetY * max(0f, (dh - size.height) / 2)
                clipRect {
                    drawImage(
                        image, IntOffset.Zero, IntSize(image.width, image.height),
                        IntOffset(left.roundToInt(), top.roundToInt()), IntSize(dw.roundToInt(), dh.roundToInt()),
                    )
                }
            }
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = w.dim)))
    }
}
