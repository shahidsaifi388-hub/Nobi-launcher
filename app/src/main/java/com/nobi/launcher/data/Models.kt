package com.nobi.launcher.data

enum class ClockStyle { LINEAR, GRID, SEGMENT, ORBITAL, MINIMAL }
enum class ClockAlign { LEFT, CENTER, RIGHT }
enum class DateFormat(val pattern: String) {
    SHORT("d MMM"), LONG("d MMMM yyyy"), NUMERIC("dd/MM/yyyy")
}
enum class ImageFit { FILL, FIT }

data class ClockSettings(
    val style: ClockStyle = ClockStyle.LINEAR,
    val scale: Float = 0.7f,
    val x: Float = 0.5f,
    val y: Float = 0.25f,
    val align: ClockAlign = ClockAlign.CENTER,
    val spacing: Float = 0.3f,
    val thickness: Float = 3f,
    val primary: Long = 0xFFFFFFFF,
    val secondary: Long = 0xFF9E9E9E,
    val opacity: Float = 1f,
    val panel: Float = 0f,
    val visible: Boolean = true,
    val showSeconds: Boolean = false,
    val showDate: Boolean = true,
    val showWeekday: Boolean = true,
    val use24h: Boolean = true,
    val dateFormat: DateFormat = DateFormat.SHORT,
    val readableDigits: Boolean = false,
    val boostContrast: Boolean = false,
    val animate: Boolean = true,
    val intensity: Float = 0.5f,
    val speed: Float = 1f,
    val reducedMotion: Boolean = false,
) {
    /** Forces every number into its safe range. */
    fun sanitized(): ClockSettings = copy(
        scale = scale.safe(0.3f, 1f, 0.7f),
        x = x.safe(0f, 1f, 0.5f),
        y = y.safe(0f, 1f, 0.25f),
        spacing = spacing.safe(0.05f, 1f, 0.3f),
        thickness = thickness.safe(1f, 8f, 3f),
        opacity = opacity.safe(0.15f, 1f, 1f),
        panel = panel.safe(0f, 0.8f, 0f),
        intensity = intensity.safe(0f, 1f, 0.5f),
        speed = speed.safe(0.5f, 2f, 1f),
    )
}

data class WallpaperSettings(
    val file: String = "",
    val fit: ImageFit = ImageFit.FILL,
    val zoom: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val dim: Float = 0.15f,
) {
    fun sanitized(): WallpaperSettings = copy(
        zoom = zoom.safe(1f, 3f, 1f),
        offsetX = offsetX.safe(-1f, 1f, 0f),
        offsetY = offsetY.safe(-1f, 1f, 0f),
        dim = dim.safe(0f, 0.8f, 0.15f),
    )
}

internal fun Float.safe(min: Float, max: Float, fallback: Float): Float =
    if (isNaN() || isInfinite()) fallback else coerceIn(min, max)
