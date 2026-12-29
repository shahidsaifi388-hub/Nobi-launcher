package com.nobi.launcher.gestures

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nobi.launcher.ui.components.Heading
import com.nobi.launcher.ui.components.LabeledSlider
import com.nobi.launcher.ui.components.Page
import com.nobi.launcher.ui.components.Toggle

@Composable
fun GestureStudio(settings: GestureSettings, onChange: (GestureSettings) -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var tested by remember { mutableStateOf("Try a gesture here") }
    Page("Gesture Studio", onBack) {
        Text("Locked out? Hold the home screen for 3 seconds, or open Nobi Launcher from the app library.")
        settings.warnings().forEach { Text("⚠ $it", color = Color(0xFFFFCC66)) }

        Heading("Test area (swipe sideways outside this box to scroll)")
        Box(
            Modifier.fillMaxWidth().height(200.dp).border(1.dp, Color.Gray)
                .launcherGesturesConsuming(settings) { tested = it },
            contentAlignment = Alignment.Center,
        ) { Text(tested) }

        LabeledSlider("Swipe sensitivity", settings.sensitivity, 0f..1f) { onChange(settings.copy(sensitivity = it)) }

        Gesture.entries.forEach { g ->
            val binding = settings.binding(g)
            Heading(g.label)
            Toggle("${g.label} enabled", binding.enabled) { onChange(settings.with(g, binding.copy(enabled = it))) }
            var open by remember { mutableStateOf(false) }
            Box {
                OutlinedButton({ open = true }) { Text(binding.action.label) }
                DropdownMenu(open, { open = false }) {
                    GestureAction.entries.forEach { action ->
                        DropdownMenuItem({ Text(action.label) }, {
                            open = false
                            onChange(settings.with(g, Binding(action, action != GestureAction.NONE)))
                        })
                    }
                }
            }
        }
        OutlinedButton({ onChange(GestureSettings()) }) { Text("Reset gestures to defaults") }
        Text(
            "Back, Home, the notification shade and accessibility shortcuts belong to Android and cannot be reassigned.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
