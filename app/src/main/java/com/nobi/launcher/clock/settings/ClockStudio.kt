package com.nobi.launcher.clock.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nobi.launcher.clock.TimeCodeClock
import com.nobi.launcher.data.AppSettings
import com.nobi.launcher.data.ClockAlign
import com.nobi.launcher.data.ClockSettings
import com.nobi.launcher.data.ClockStyle
import com.nobi.launcher.data.DateFormat
import com.nobi.launcher.data.SettingsCodec
import com.nobi.launcher.ui.components.Chips
import com.nobi.launcher.ui.components.ColorRow
import com.nobi.launcher.ui.components.Heading
import com.nobi.launcher.ui.components.LabeledSlider
import com.nobi.launcher.ui.components.Page
import com.nobi.launcher.ui.components.Toggle
import com.nobi.launcher.wallpaper.WallpaperLayer

private fun pack(c: ClockSettings) =
    HashMap(SettingsCodec.encode(AppSettings(clock = c)).filterKeys { it.startsWith("c.") })

/** Edits a draft with a live preview; nothing is saved until Apply. */
@Composable
fun ClockStudio(settings: AppSettings, onApply: (ClockSettings) -> Unit, onBack: () -> Unit) {
    var packed by rememberSaveable { mutableStateOf(pack(settings.clock)) }
    val c = SettingsCodec.decode(packed).clock
    fun set(next: ClockSettings) { packed = pack(next.sanitized()) }
    BackHandler(onBack = onBack)

    Page("Clock Studio", onBack, scroll = false) {
        Box(Modifier.fillMaxWidth().height(260.dp)) {
            WallpaperLayer(settings.wallpaper)
            TimeCodeClock(c, Modifier.fillMaxSize())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ onApply(c) }) { Text("Apply") }
            OutlinedButton({ set(settings.clock) }) { Text("Undo") }
            OutlinedButton({ set(ClockSettings()) }) { Text("Defaults") }
        }
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Heading("Style")
            Chips(ClockStyle.entries, c.style, { it.name }) { set(c.copy(style = it)) }
            Toggle("Show clock", c.visible) { set(c.copy(visible = it)) }
            Toggle("Readable standard digits", c.readableDigits) { set(c.copy(readableDigits = it)) }

            Heading("Size and position")
            LabeledSlider("Size", c.scale, 0.3f..1f) { set(c.copy(scale = it)) }
            LabeledSlider("Horizontal", c.x, 0f..1f) { set(c.copy(x = it)) }
            LabeledSlider("Vertical", c.y, 0f..1f) { set(c.copy(y = it)) }
            OutlinedButton({ val d = ClockSettings(); set(c.copy(x = d.x, y = d.y)) }) { Text("Reset position") }
            Text("Date alignment")
            Chips(ClockAlign.entries, c.align, { it.name }) { set(c.copy(align = it)) }
            LabeledSlider("Digit spacing", c.spacing, 0.05f..1f) { set(c.copy(spacing = it)) }
            LabeledSlider("Line thickness", c.thickness, 1f..8f) { set(c.copy(thickness = it)) }

            Heading("Colour")
            ColorRow("Primary", c.primary) { set(c.copy(primary = it)) }
            ColorRow("Secondary", c.secondary) { set(c.copy(secondary = it)) }
            LabeledSlider("Opacity", c.opacity, 0.15f..1f) { set(c.copy(opacity = it)) }
            LabeledSlider("Background panel", c.panel, 0f..0.8f) { set(c.copy(panel = it)) }
            Toggle("Extra contrast outline", c.boostContrast) { set(c.copy(boostContrast = it)) }

            Heading("Time and date")
            Toggle("24-hour time", c.use24h) { set(c.copy(use24h = it)) }
            Toggle("Seconds", c.showSeconds) { set(c.copy(showSeconds = it)) }
            Toggle("Weekday", c.showWeekday) { set(c.copy(showWeekday = it)) }
            Toggle("Date", c.showDate) { set(c.copy(showDate = it)) }
            Chips(DateFormat.entries, c.dateFormat, { it.name }) { set(c.copy(dateFormat = it)) }

            Heading("Animation")
            Toggle("Animate minute change", c.animate) { set(c.copy(animate = it)) }
            Toggle("Reduced motion", c.reducedMotion) { set(c.copy(reducedMotion = it)) }
            LabeledSlider("Intensity", c.intensity, 0f..1f) { set(c.copy(intensity = it)) }
            LabeledSlider("Speed", c.speed, 0.5f..2f) { set(c.copy(speed = it)) }
        }
    }
}
