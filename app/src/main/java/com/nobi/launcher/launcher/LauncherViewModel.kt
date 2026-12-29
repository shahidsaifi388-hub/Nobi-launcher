package com.nobi.launcher.launcher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.nobi.launcher.apps.AppEntry
import com.nobi.launcher.apps.AppRepository
import com.nobi.launcher.data.AppSettings
import com.nobi.launcher.data.SettingsRepository
import com.nobi.launcher.wallpaper.WallpaperFiles
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Screen { HOME, SEARCH, LIBRARY, FAVORITES, SETTINGS, CLOCK, GESTURES, WALLPAPER, SHAPES, DRAW }

class LauncherViewModel(app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    private val repository = SettingsRepository(app)
    val apps = AppRepository(app)

    /** Null until the saved settings have been read. */
    val settings: StateFlow<AppSettings?> =
        repository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val installed = MutableStateFlow<List<AppEntry>>(emptyList())
    val screen: StateFlow<Screen> = saved.getStateFlow("screen", Screen.HOME)

    fun go(to: Screen) { saved["screen"] = to }

    fun refreshApps() = viewModelScope.launch { installed.value = apps.load() }

    fun update(change: (AppSettings) -> AppSettings) = viewModelScope.launch {
        repository.update(change)
    }

    fun cleanWallpapers(keep: String) = WallpaperFiles.cleanUp(getApplication(), keep)

    fun latKey(appId: String) = "${LocalDate.now()}|$appId"
}
