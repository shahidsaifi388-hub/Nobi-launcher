package com.nobi.launcher.gallery

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.Size
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Media(
    val id: Long,
    val uri: Uri,
    val name: String,
    val album: String,
    val time: Long,
    val size: Long,
    val width: Int,
    val height: Int,
    val video: Boolean,
) {
    val day: String get() = DateTimeFormatter.ofPattern("d MMMM yyyy")
        .format(Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()))
}

enum class Filter(val label: String) { NONE("Original"), MONO("B&W"), SEPIA("Sepia"), VIVID("Vivid"), COOL("Cool") }

object MediaRepo {
    suspend fun load(context: Context): List<Media> = withContext(Dispatchers.IO) {
        (query(context, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, false) +
            query(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true))
            .sortedByDescending { it.time }
    }

    private fun query(context: Context, base: Uri, video: Boolean): List<Media> {
        val columns = arrayOf(
            MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME, MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.WIDTH, MediaStore.MediaColumns.HEIGHT,
        )
        val out = mutableListOf<Media>()
        try {
            context.contentResolver.query(base, columns, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    out += Media(
                        id, ContentUris.withAppendedId(base, id), c.getString(1) ?: "", c.getString(2) ?: "Other",
                        c.getLong(3) * 1000, c.getLong(4), c.getInt(5), c.getInt(6), video,
                    )
                }
            }
        } catch (e: SecurityException) {
            // No permission for this type.
        }
        return out
    }

    suspend fun thumbnail(context: Context, m: Media): Bitmap? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.loadThumbnail(m.uri, Size(320, 320), null)
        } catch (e: IOException) {
            null
        } catch (e: SecurityException) {
            null
        }
    }

    suspend fun image(context: Context, uri: Uri, max: Int = 2400): Bitmap? = withContext(Dispatchers.IO) {
        try {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, info, _ ->
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val side = maxOf(info.size.width, info.size.height)
                if (side > max) d.setTargetSize(info.size.width * max / side, info.size.height * max / side)
            }
        } catch (e: IOException) {
            null
        } catch (e: SecurityException) {
            null
        }
    }

    fun matrix(filter: Filter, brightness: Float): ColorMatrix {
        val m = ColorMatrix()
        when (filter) {
            Filter.NONE -> Unit
            Filter.MONO -> m.setSaturation(0f)
            Filter.SEPIA -> {
                m.setSaturation(0f)
                m.postConcat(ColorMatrix().apply { setScale(1.1f, 0.95f, 0.75f, 1f) })
            }
            Filter.VIVID -> m.setSaturation(1.6f)
            Filter.COOL -> m.setScale(0.9f, 1f, 1.2f, 1f)
        }
        val b = brightness.coerceIn(-100f, 100f)
        m.postConcat(ColorMatrix(floatArrayOf(1f, 0f, 0f, 0f, b, 0f, 1f, 0f, 0f, b, 0f, 0f, 1f, 0f, b, 0f, 0f, 0f, 1f, 0f)))
        return m
    }

    fun edit(source: Bitmap, degrees: Int, filter: Filter, brightness: Float, square: Boolean): Bitmap {
        var b = source
        if (degrees % 360 != 0) {
            b = Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(degrees.toFloat()) }, true)
        }
        if (square) {
            val side = minOf(b.width, b.height)
            b = Bitmap.createBitmap(b, (b.width - side) / 2, (b.height - side) / 2, side, side)
        }
        val out = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(matrix(filter, brightness)) }
        Canvas(out).drawBitmap(b, 0f, 0f, paint)
        return out
    }

    /** Saves an edited copy; the original stays untouched. */
    suspend fun saveCopy(context: Context, bitmap: Bitmap): Boolean = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "nobi_${System.currentTimeMillis()}.jpg")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Nobi")
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
        try {
            resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.JPEG, 94, it) } ?: false
        } catch (e: IOException) {
            resolver.delete(uri, null, null)
            false
        }
    }
}
