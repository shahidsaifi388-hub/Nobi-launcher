package com.nobi.launcher.data

import com.nobi.launcher.apps.ShapeLink
import com.nobi.launcher.gestures.Binding
import com.nobi.launcher.gestures.Gesture
import com.nobi.launcher.gestures.GestureAction
import com.nobi.launcher.gestures.GestureSettings

data class AppSettings(
    val clock: ClockSettings = ClockSettings(),
    val gestures: GestureSettings = GestureSettings(),
    val wallpaper: WallpaperSettings = WallpaperSettings(),
    val favorites: Set<String> = emptySet(),
    val shapes: List<ShapeLink> = emptyList(),
    val gridLibrary: Boolean = false,
    /** "yyyy-MM-dd|appId" -> times opened by a lat shape that day. */
    val latOpens: Map<String, Int> = emptyMap(),
)

/** Turns settings into plain strings and back. A bad or missing value falls back to its default. */
object SettingsCodec {
    fun encode(s: AppSettings): Map<String, String> = buildMap {
        val c = s.clock
        put("c.style", c.style.name); put("c.scale", "${c.scale}"); put("c.x", "${c.x}"); put("c.y", "${c.y}")
        put("c.align", c.align.name); put("c.spacing", "${c.spacing}"); put("c.thickness", "${c.thickness}")
        put("c.primary", "${c.primary}"); put("c.secondary", "${c.secondary}"); put("c.opacity", "${c.opacity}")
        put("c.panel", "${c.panel}"); put("c.visible", "${c.visible}"); put("c.seconds", "${c.showSeconds}")
        put("c.date", "${c.showDate}"); put("c.weekday", "${c.showWeekday}"); put("c.24h", "${c.use24h}")
        put("c.dateFormat", c.dateFormat.name); put("c.readable", "${c.readableDigits}")
        put("c.contrast", "${c.boostContrast}"); put("c.animate", "${c.animate}")
        put("c.intensity", "${c.intensity}"); put("c.speed", "${c.speed}"); put("c.reduced", "${c.reducedMotion}")
        val w = s.wallpaper
        put("w.file", w.file); put("w.fit", w.fit.name); put("w.zoom", "${w.zoom}")
        put("w.x", "${w.offsetX}"); put("w.y", "${w.offsetY}"); put("w.dim", "${w.dim}")
        put("g.sensitivity", "${s.gestures.sensitivity}")
        Gesture.entries.forEach {
            val b = s.gestures.binding(it)
            put("g.${it.name}", "${b.action.name},${b.enabled}")
        }
        put("favorites", s.favorites.joinToString("\n"))
        put("shapes", s.shapes.joinToString("\n") { "${it.appId}|${it.shape}|${it.lat}" })
        put("grid", "${s.gridLibrary}")
        put("lat", s.latOpens.entries.joinToString("\n") { "${it.key}=${it.value}" })
    }

    fun decode(m: Map<String, String>): AppSettings {
        val d = ClockSettings()
        fun str(k: String) = m[k]
        fun f(k: String, def: Float) = m[k]?.toFloatOrNull() ?: def
        fun b(k: String, def: Boolean) = m[k]?.toBooleanStrictOrNull() ?: def
        fun l(k: String, def: Long) = m[k]?.toLongOrNull() ?: def
        val clock = ClockSettings(
            style = enumOr(str("c.style"), d.style), scale = f("c.scale", d.scale), x = f("c.x", d.x), y = f("c.y", d.y),
            align = enumOr(str("c.align"), d.align), spacing = f("c.spacing", d.spacing),
            thickness = f("c.thickness", d.thickness), primary = l("c.primary", d.primary),
            secondary = l("c.secondary", d.secondary), opacity = f("c.opacity", d.opacity), panel = f("c.panel", d.panel),
            visible = b("c.visible", d.visible), showSeconds = b("c.seconds", d.showSeconds),
            showDate = b("c.date", d.showDate), showWeekday = b("c.weekday", d.showWeekday),
            use24h = b("c.24h", d.use24h), dateFormat = enumOr(str("c.dateFormat"), d.dateFormat),
            readableDigits = b("c.readable", d.readableDigits), boostContrast = b("c.contrast", d.boostContrast),
            animate = b("c.animate", d.animate), intensity = f("c.intensity", d.intensity),
            speed = f("c.speed", d.speed), reducedMotion = b("c.reduced", d.reducedMotion),
        ).sanitized()
        val wd = WallpaperSettings()
        val wallpaper = WallpaperSettings(
            file = str("w.file") ?: "", fit = enumOr(str("w.fit"), wd.fit), zoom = f("w.zoom", wd.zoom),
            offsetX = f("w.x", 0f), offsetY = f("w.y", 0f), dim = f("w.dim", wd.dim),
        ).sanitized()
        val bindings = Gesture.entries.associateWith { g ->
            val def = GestureSettings.DEFAULTS.getValue(g)
            val parts = m["g.${g.name}"]?.split(",") ?: return@associateWith def
            Binding(enumOr(parts.getOrNull(0), def.action), parts.getOrNull(1)?.toBooleanStrictOrNull() ?: def.enabled)
        }
        fun lines(k: String) = m[k]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()
        return AppSettings(
            clock = clock,
            gestures = GestureSettings(bindings, f("g.sensitivity", 0.5f).safe(0f, 1f, 0.5f)),
            wallpaper = wallpaper,
            favorites = lines("favorites").toSet(),
            shapes = lines("shapes").mapNotNull {
                val p = it.split("|")
                if (p.size == 3) ShapeLink(p[0], p[1], p[2].toBoolean()) else null
            },
            gridLibrary = b("grid", false),
            latOpens = lines("lat").mapNotNull {
                val n = it.substringAfterLast('=').toIntOrNull()
                if (n != null && '=' in it) it.substringBeforeLast('=') to n else null
            }.toMap(),
        )
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, def: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: def
}
