package com.nobi.launcher.wallpaper

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nobi.launcher.data.ImageFit
import com.nobi.launcher.data.WallpaperSettings
import com.nobi.launcher.ui.components.Chips
import com.nobi.launcher.ui.components.LabeledSlider
import com.nobi.launcher.ui.components.Page
import kotlinx.coroutines.launch

@Composable
fun WallpaperScreen(saved: WallpaperSettings, onApply: (WallpaperSettings) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var file by rememberSaveable { mutableStateOf(saved.file) }
    var fit by rememberSaveable { mutableStateOf(saved.fit) }
    var zoom by rememberSaveable { mutableStateOf(saved.zoom) }
    var x by rememberSaveable { mutableStateOf(saved.offsetX) }
    var y by rememberSaveable { mutableStateOf(saved.offsetY) }
    var dim by rememberSaveable { mutableStateOf(saved.dim) }
    var message by rememberSaveable { mutableStateOf("") }
    val draft = WallpaperSettings(file, fit, zoom, x, y, dim)

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val name = WallpaperFiles.import(context, uri)
            if (name == null) message = "That image could not be opened. Try another one."
            else {
                file = name; zoom = 1f; x = 0f; y = 0f
                message = "Preview only. Press Apply to use it."
            }
        }
    }
    BackHandler(onBack = onBack)

    Page("Wallpaper", onBack) {
        Box(Modifier.fillMaxWidth().height(360.dp)) { WallpaperLayer(draft) }
        Text(message)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                Text("Choose wallpaper")
            }
            Button({ onApply(draft); message = "Applied" }) { Text("Apply") }
        }
        Chips(ImageFit.entries, fit, { it.name }) { fit = it }
        LabeledSlider("Zoom", zoom, 1f..3f) { zoom = it }
        LabeledSlider("Move left / right", x, -1f..1f) { x = it }
        LabeledSlider("Move up / down", y, -1f..1f) { y = it }
        LabeledSlider("Darken", dim, 0f..0.8f) { dim = it }
        OutlinedButton({ file = ""; onApply(draft.copy(file = "")); message = "Using the system wallpaper" }) {
            Text("Use system wallpaper")
        }
        OutlinedButton({
            try {
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "System wallpaper"))
            } catch (e: ActivityNotFoundException) {
                message = "Open the phone settings to change the system wallpaper."
            }
        }) { Text("Change system wallpaper") }
        Text("Chosen photos are shown as still images; GIFs and videos do not animate. For a live wallpaper, set it as the system wallpaper.")
    }
}
