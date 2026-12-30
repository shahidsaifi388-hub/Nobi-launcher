package com.nobi.launcher.launcher

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nobi.launcher.apps.AppEntry
import com.nobi.launcher.apps.AppList
import com.nobi.launcher.clock.settings.ClockStudio
import com.nobi.launcher.data.AppSettings
import com.nobi.launcher.gestures.DrawPad
import com.nobi.launcher.gestures.GestureAction
import com.nobi.launcher.gestures.GestureStudio
import com.nobi.launcher.gestures.Pt
import com.nobi.launcher.gestures.Shapes
import com.nobi.launcher.gallery.GalleryActivity
import com.nobi.launcher.phone.PhoneActivity
import com.nobi.launcher.ui.theme.NobiTheme
import com.nobi.launcher.wallpaper.WallpaperScreen

class MainActivity : ComponentActivity() {
    private val model: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { NobiTheme { Content() } }
    }

    override fun onResume() {
        super.onResume()
        model.refreshApps()
    }

    /** Pressing Home while already here returns to the empty screen. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) model.go(Screen.HOME)
    }

    @androidx.compose.runtime.Composable
    private fun Content() {
        val loaded by model.settings.collectAsStateWithLifecycle()
        val screen by model.screen.collectAsStateWithLifecycle()
        val apps by model.installed.collectAsStateWithLifecycle()
        val s = loaded ?: return

        when (screen) {
            Screen.HOME -> {
                BackHandler { } // Home is the root: Back does nothing.
                HomeScreen(s, ::perform)
            }
            Screen.SEARCH, Screen.LIBRARY, Screen.FAVORITES -> AppList(
                title = when (screen) {
                    Screen.SEARCH -> "Search"
                    Screen.FAVORITES -> "Favorites"
                    else -> "All apps"
                },
                apps = if (screen == Screen.FAVORITES) apps.filter { it.id in s.favorites } else apps,
                favorites = s.favorites,
                grid = screen == Screen.LIBRARY && s.gridLibrary,
                focusSearch = screen == Screen.SEARCH,
                icon = model.apps::icon,
                onOpen = ::launch,
                onFavorite = { app ->
                    model.update {
                        it.copy(favorites = if (app.id in it.favorites) it.favorites - app.id else it.favorites + app.id)
                    }
                },
                onToggleGrid = if (screen == Screen.LIBRARY) {
                    { model.update { it.copy(gridLibrary = !it.gridLibrary) } }
                } else null,
                onSettings = { model.go(Screen.SETTINGS) },
                onBack = { model.go(Screen.HOME) },
            )
            Screen.SETTINGS -> SettingsScreen(model::go)
            Screen.CLOCK -> ClockStudio(s, { clock ->
                model.update { it.copy(clock = clock) }
                model.go(Screen.HOME)
            }, { model.go(Screen.SETTINGS) })
            Screen.GESTURES -> GestureStudio(s.gestures, { g -> model.update { it.copy(gestures = g) } }) {
                model.go(Screen.SETTINGS)
            }
            Screen.WALLPAPER -> WallpaperScreen(s.wallpaper, { w ->
                model.update { it.copy(wallpaper = w) }
                model.cleanWallpapers(w.file)
            }) { model.go(Screen.SETTINGS) }
            Screen.SHAPES -> ShapesScreen(apps, s.shapes, { list -> model.update { it.copy(shapes = list) } }) {
                model.go(Screen.SETTINGS)
            }
            Screen.DRAW -> DrawPad("Draw your shape", { openShape(s, apps, it) }, { model.go(Screen.HOME) })
        }
    }

    private fun perform(action: GestureAction) {
        when (action) {
            GestureAction.SEARCH -> model.go(Screen.SEARCH)
            GestureAction.LIBRARY -> model.go(Screen.LIBRARY)
            GestureAction.CLOCK_STUDIO -> model.go(Screen.CLOCK)
            GestureAction.GESTURE_STUDIO -> model.go(Screen.GESTURES)
            GestureAction.SETTINGS -> model.go(Screen.SETTINGS)
            GestureAction.ANDROID_SETTINGS -> open(this, Settings.ACTION_SETTINGS)
            GestureAction.FAVORITES -> model.go(Screen.FAVORITES)
            GestureAction.DRAW -> model.go(Screen.DRAW)
            GestureAction.GALLERY -> startActivity(Intent(this, GalleryActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            GestureAction.PHONE -> startActivity(Intent(this, PhoneActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            GestureAction.NONE -> Unit
        }
    }

    private fun openShape(s: AppSettings, apps: List<AppEntry>, points: List<Pt>) {
        val best = s.shapes.map { link ->
            val shape = if (link.lat) Shapes.lat(s.latOpens[model.latKey(link.appId)] ?: 0) else Shapes.decode(link.shape)
            link to Shapes.score(points, shape)
        }.filter { it.second < Shapes.MATCH }.minByOrNull { it.second }?.first
        val app = apps.firstOrNull { it.id == best?.appId }
        if (best == null || app == null) {
            toast("No shape matched")
            return
        }
        if (best.lat) {
            val key = model.latKey(best.appId)
            model.update { it.copy(latOpens = it.latOpens + (key to (it.latOpens[key] ?: 0) + 1)) }
        }
        launch(app)
    }

    private fun launch(app: AppEntry) {
        // Opening ourselves from the library means "show settings".
        if (app.activity == MainActivity::class.java.name) {
            model.go(Screen.SETTINGS)
        } else if (model.apps.launch(app)) {
            model.go(Screen.HOME)
        } else {
            toast("${app.label} could not be opened")
            model.refreshApps()
        }
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}
