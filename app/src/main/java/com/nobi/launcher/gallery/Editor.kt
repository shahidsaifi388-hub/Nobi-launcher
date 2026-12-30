package com.nobi.launcher.gallery

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nobi.launcher.ui.components.Chips
import com.nobi.launcher.ui.components.LabeledSlider
import com.nobi.launcher.ui.components.Page
import com.nobi.launcher.ui.components.Toggle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun Editor(m: Media, onCancel: () -> Unit, onSaved: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val source by produceState<Bitmap?>(null, m.uri) { value = MediaRepo.image(context, m.uri) }
    var degrees by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf(Filter.NONE) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var square by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val preview by produceState<Bitmap?>(null, source, degrees, filter, brightness, square) {
        val s = source ?: return@produceState
        value = withContext(Dispatchers.Default) { MediaRepo.edit(s, degrees, filter, brightness, square) }
    }
    BackHandler(onBack = onCancel)
    Page("Edit photo", onCancel) {
        Box(Modifier.fillMaxWidth().height(400.dp)) {
            preview?.let { Image(it.asImageBitmap(), "Preview", Modifier.fillMaxWidth().height(400.dp)) }
        }
        Row {
            OutlinedButton({ degrees = (degrees + 90) % 360 }) { Text("Rotate") }
            Button(
                {
                    val result = preview ?: return@Button
                    saving = true
                    scope.launch { onSaved(MediaRepo.saveCopy(context, result)) }
                },
                enabled = preview != null && !saving,
            ) { Text("Save copy") }
        }
        Chips(Filter.entries, filter, { it.label }) { filter = it }
        LabeledSlider("Brightness", brightness, -100f..100f) { brightness = it }
        Toggle("Square crop", square) { square = it }
    }
}
