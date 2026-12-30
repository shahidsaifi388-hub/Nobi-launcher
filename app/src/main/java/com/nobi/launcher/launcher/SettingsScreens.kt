package com.nobi.launcher.launcher

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nobi.launcher.apps.AppEntry
import com.nobi.launcher.apps.ShapeLink
import com.nobi.launcher.gestures.DrawPad
import com.nobi.launcher.gestures.Shapes
import com.nobi.launcher.gallery.GalleryActivity
import com.nobi.launcher.phone.PhoneActivity
import com.nobi.launcher.ui.components.Page

fun open(context: Context, action: String) {
    try {
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
fun SettingsScreen(go: (Screen) -> Unit) {
    val context = LocalContext.current
    BackHandler { go(Screen.HOME) }
    Page("Nobi settings", { go(Screen.HOME) }) {
        listOf(
            "Clock Studio" to Screen.CLOCK,
            "Gesture Studio" to Screen.GESTURES,
            "Wallpaper" to Screen.WALLPAPER,
            "Drawn shapes" to Screen.SHAPES,
            "App library" to Screen.LIBRARY,
        ).forEach { (label, screen) ->
            OutlinedButton({ go(screen) }, Modifier.fillMaxWidth()) { Text(label) }
        }
        listOf("Nobi Gallery" to GalleryActivity::class.java, "Nobi Phone" to PhoneActivity::class.java).forEach { (label, target) ->
            OutlinedButton(
                { context.startActivity(Intent(context, target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                Modifier.fillMaxWidth(),
            ) { Text(label) }
        }
        OutlinedButton({ open(context, Settings.ACTION_HOME_SETTINGS) }, Modifier.fillMaxWidth()) {
            Text("Set or change default launcher")
        }
        OutlinedButton({ open(context, Settings.ACTION_SETTINGS) }, Modifier.fillMaxWidth()) { Text("Android Settings") }
        Text("To return to your old launcher, press \"Set or change default launcher\" and pick it.")
    }
}

/** Manage the shapes that open apps. */
@Composable
fun ShapesScreen(
    apps: List<AppEntry>,
    links: List<ShapeLink>,
    onChange: (List<ShapeLink>) -> Unit,
    onBack: () -> Unit,
) {
    var picking by remember { mutableStateOf<Boolean?>(null) } // value = lat
    var drawing by remember { mutableStateOf<AppEntry?>(null) }
    var message by remember { mutableStateOf("") }
    BackHandler(onBack = onBack)
    val target = drawing
    if (target != null) {
        DrawPad("Draw the shape for ${target.label}", { points ->
            val clash = links.firstOrNull {
                !it.lat && it.appId != target.id && Shapes.score(points, Shapes.decode(it.shape)) < Shapes.MATCH
            }
            if (clash != null) message = "Too close to another shape. Draw something different."
            else {
                onChange(links.filter { it.appId != target.id } + ShapeLink(target.id, Shapes.encode(points)))
                message = "Saved"
            }
            drawing = null
        }, { drawing = null })
        return
    }
    Page("Drawn shapes", onBack) {
        Text("Set a gesture to \"Draw a shape to open an app\" in Gesture Studio. A timepass app needs a harder shape every time you open it in one day.")
        Text(message)
        links.forEach { link ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                val name = apps.firstOrNull { it.id == link.appId }?.label ?: "Removed app"
                Text(if (link.lat) "$name (timepass)" else name, Modifier.weight(1f))
                TextButton({ onChange(links - link) }) { Text("Delete") }
            }
        }
        OutlinedButton({ picking = false }) { Text("Add a shape") }
        OutlinedButton({ picking = true }) { Text("Add a timepass app") }
    }
    picking?.let { lat ->
        AlertDialog(
            onDismissRequest = { picking = null },
            confirmButton = { TextButton({ picking = null }) { Text("Cancel") } },
            title = { Text("Choose an app") },
            text = {
                androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(apps.size) { i ->
                        val app = apps.sortedBy { it.label.lowercase() }[i]
                        TextButton({
                            picking = null
                            if (lat) onChange(links.filter { it.appId != app.id } + ShapeLink(app.id, "", true))
                            else drawing = app
                        }) { Text(app.label) }
                    }
                }
            },
        )
    }
}
