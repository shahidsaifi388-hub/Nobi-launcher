package com.nobi.launcher.apps

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nobi.launcher.search.AppSearch
import com.nobi.launcher.ui.components.Page

@Composable
private fun AppIcon(app: AppEntry, load: suspend (AppEntry) -> Bitmap?) {
    val icon by produceState<Bitmap?>(null, app.id) { value = load(app) }
    Box(Modifier.size(40.dp)) { icon?.let { Image(it.asImageBitmap(), null, Modifier.size(40.dp)) } }
}

/** Search, library and favorites share this screen. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppList(
    title: String,
    apps: List<AppEntry>,
    favorites: Set<String>,
    grid: Boolean,
    focusSearch: Boolean,
    icon: suspend (AppEntry) -> Bitmap?,
    onOpen: (AppEntry) -> Unit,
    onFavorite: (AppEntry) -> Unit,
    onToggleGrid: (() -> Unit)?,
    onSettings: () -> Unit,
    onBack: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val found = remember(apps, query) { AppSearch.filter(apps, query) }
    BackHandler(onBack = onBack)
    LaunchedEffect(focusSearch) { if (focusSearch) focus.requestFocus() }

    Page(title, onBack, scroll = false) {
        OutlinedTextField(
            query, { query = it },
            Modifier.fillMaxWidth().focusRequester(focus).testTag("search"),
            label = { Text("Search apps") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { found.firstOrNull()?.let(onOpen) }),
        )
        Row {
            TextButton(onSettings) { Text("Nobi settings") }
            if (onToggleGrid != null) TextButton(onToggleGrid) { Text(if (grid) "List view" else "Grid view") }
        }
        if (found.isEmpty()) {
            Text(
                if (query.isBlank()) "Nothing here yet. Star apps to add favorites." else "No app matches \"$query\".",
                Modifier.padding(24.dp),
            )
        } else if (grid) {
            LazyVerticalGrid(GridCells.Adaptive(88.dp)) {
                items(found, key = { it.id }) { app ->
                    Column(
                        Modifier.combinedClickable(
                            onClick = { onOpen(app) },
                            onLongClick = { onFavorite(app) },
                            onLongClickLabel = "Toggle favorite",
                        ).padding(8.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AppIcon(app, icon)
                        val star = if (app.id in favorites) "★ " else ""
                        Text(star + app.label, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            LazyColumn {
                items(found, key = { it.id }) { app ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier.weight(1f).combinedClickable(onClick = { onOpen(app) }).padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(app, icon)
                            Text(app.label, Modifier.padding(start = 16.dp))
                        }
                        TextButton(
                            { onFavorite(app) },
                            Modifier.semantics { contentDescription = "Favorite ${app.label}" },
                        ) { Text(if (app.id in favorites) "★" else "☆") }
                    }
                }
            }
        }
    }
}
