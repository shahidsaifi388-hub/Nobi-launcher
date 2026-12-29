package com.nobi.launcher.launcher

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nobi.launcher.clock.TimeCodeClock
import com.nobi.launcher.data.AppSettings
import com.nobi.launcher.gestures.GestureAction
import com.nobi.launcher.gestures.launcherGestures
import com.nobi.launcher.wallpaper.WallpaperLayer

/** Wallpaper, clock, nothing else. */
@Composable
fun HomeScreen(settings: AppSettings, perform: (GestureAction) -> Unit) {
    val accessible = listOf(
        GestureAction.SEARCH, GestureAction.LIBRARY, GestureAction.FAVORITES,
        GestureAction.SETTINGS, GestureAction.ANDROID_SETTINGS,
    ).map { action -> CustomAccessibilityAction(action.label) { perform(action); true } }
    Box(
        Modifier.fillMaxSize().testTag("home")
            .semantics {
                contentDescription = "Home screen"
                customActions = accessible
            }
            .launcherGestures(
                settings.gestures,
                onGesture = { perform(settings.gestures.actionFor(it)) },
                onRescue = { perform(GestureAction.SETTINGS) },
            ),
    ) {
        WallpaperLayer(settings.wallpaper)
        TimeCodeClock(settings.clock, Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp))
    }
}
