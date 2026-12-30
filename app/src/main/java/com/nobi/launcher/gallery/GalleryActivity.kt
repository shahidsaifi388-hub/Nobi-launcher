package com.nobi.launcher.gallery

import android.Manifest
import android.app.RecoverableSecurityException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.nobi.launcher.data.SettingsRepository
import com.nobi.launcher.data.WallpaperSettings
import com.nobi.launcher.ui.components.Chips
import com.nobi.launcher.ui.components.Page
import com.nobi.launcher.ui.theme.NobiTheme
import com.nobi.launcher.wallpaper.WallpaperFiles
import kotlinx.coroutines.launch

class GalleryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { NobiTheme { Gallery(::finish) } }
    }
}

private val permissions: Array<String> = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
    )
    Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun allowed(context: Context) =
    permissions.any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

private enum class Tab(val label: String) { PHOTOS("Photos"), ALBUMS("Albums"), VIDEOS("Videos"), FAVORITES("Favorites") }

@Composable
private fun Gallery(close: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("gallery", Context.MODE_PRIVATE) }
    var favorites by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())!!.toSet()) }
    var granted by remember { mutableStateOf(allowed(context)) }
    var reload by remember { mutableIntStateOf(0) }
    var tab by rememberSaveable { mutableStateOf(Tab.PHOTOS) }
    var album by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var viewing by rememberSaveable { mutableStateOf<String?>(null) }
    var slideshow by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Media?>(null) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var columns by rememberSaveable { mutableIntStateOf(3) }

    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = allowed(context); reload++
    }
    LifecycleResumeEffect(Unit) {
        granted = allowed(context); reload++
        onPauseOrDispose { }
    }
    val media by produceState(emptyList<Media>(), granted, reload) {
        value = if (granted) MediaRepo.load(context) else emptyList()
    }

    fun toast(t: String) = Toast.makeText(context, t, Toast.LENGTH_SHORT).show()

    val confirmDelete = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        selected = emptySet(); reload++
    }

    fun delete(items: List<Media>) {
        if (items.isEmpty()) return
        if (Build.VERSION.SDK_INT >= 30) {
            val request = MediaStore.createDeleteRequest(context.contentResolver, items.map { it.uri })
            confirmDelete.launch(IntentSenderRequest.Builder(request.intentSender).build())
        } else {
            try {
                items.forEach { context.contentResolver.delete(it.uri, null, null) }
                reload++
            } catch (e: RecoverableSecurityException) {
                confirmDelete.launch(IntentSenderRequest.Builder(e.userAction.actionIntent.intentSender).build())
            }
            selected = emptySet()
        }
    }

    fun share(items: List<Media>) {
        if (items.isEmpty()) return
        val send = Intent(if (items.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE)
            .setType(if (items.all { it.video }) "video/*" else if (items.none { it.video }) "image/*" else "*/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (items.size == 1) send.putExtra(Intent.EXTRA_STREAM, items[0].uri)
        else send.putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(items.map { it.uri }))
        context.startActivity(Intent.createChooser(send, "Share"))
    }

    fun favorite(m: Media) {
        val key = m.uri.toString()
        favorites = if (key in favorites) favorites - key else favorites + key
        prefs.edit().putStringSet("favorites", favorites).apply()
    }

    fun setWallpaper(m: Media) = scope.launch {
        val name = WallpaperFiles.import(context, m.uri)
        if (name == null) toast("Could not use this photo")
        else {
            SettingsRepository(context).update { it.copy(wallpaper = WallpaperSettings(file = name, dim = it.wallpaper.dim)) }
            WallpaperFiles.cleanUp(context, name)
            toast("Set as Nobi wallpaper")
        }
    }

    val shown = media.filter {
        when {
            album != null -> it.album == album
            tab == Tab.VIDEOS -> it.video
            tab == Tab.FAVORITES -> it.uri.toString() in favorites
            else -> true
        }
    }.filter { query.isBlank() || it.name.contains(query, true) || it.album.contains(query, true) || it.day.contains(query, true) }

    val edit = editing
    if (edit != null) {
        Editor(edit, { editing = null }) { saved ->
            toast(if (saved) "Saved a copy in Pictures/Nobi" else "Could not save")
            editing = null; reload++
        }
        return
    }
    val start = shown.indexOfFirst { it.uri.toString() == viewing }
    if (start >= 0) {
        Viewer(
            shown, start, slideshow, favorites,
            onClose = { viewing = null; slideshow = false },
            onMoved = { viewing = it.uri.toString() },
            onShare = { share(listOf(it)) },
            onDelete = { delete(listOf(it)) },
            onFavorite = ::favorite,
            onEdit = { editing = it },
            onWallpaper = { setWallpaper(it) },
        )
        return
    }

    BackHandler {
        when {
            selected.isNotEmpty() -> selected = emptySet()
            album != null -> album = null
            else -> close()
        }
    }
    Page(album ?: "Gallery", { if (album != null) album = null else close() }, scroll = false) {
        if (!granted) {
            Text("Allow photos and videos to see your gallery.", Modifier.padding(vertical = 16.dp))
            Button({ ask.launch(permissions) }) { Text("Allow access") }
            return@Page
        }
        Chips(Tab.entries, tab, { it.label }) { tab = it; album = null }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Search name, album or date") }, singleLine = true)
        if (selected.isNotEmpty()) {
            val chosen = media.filter { it.uri.toString() in selected }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${selected.size} selected", Modifier.weight(1f))
                TextButton({ share(chosen) }) { Text("Share") }
                TextButton({ delete(chosen) }) { Text("Delete") }
                TextButton({ selected = emptySet() }) { Text("Cancel") }
            }
        } else {
            Row {
                TextButton({ columns = if (columns >= 5) 2 else columns + 1 }) { Text("Grid: $columns") }
                if (shown.isNotEmpty()) TextButton({ slideshow = true; viewing = shown[0].uri.toString() }) { Text("Slideshow") }
            }
        }

        if (tab == Tab.ALBUMS && album == null) {
            val albums = shown.groupBy { it.album }.toList().sortedBy { it.first.lowercase() }
            LazyVerticalGrid(GridCells.Fixed(2)) {
                items(albums, key = { it.first }) { (name, list) ->
                    Column(Modifier.padding(4.dp)) {
                        Thumb(list.first(), false, { album = name }, { album = name })
                        Text("$name (${list.size})")
                    }
                }
            }
        } else if (shown.isEmpty()) {
            Text("Nothing to show here.", Modifier.padding(24.dp))
        } else {
            LazyVerticalGrid(GridCells.Fixed(columns)) {
                shown.groupBy { it.day }.forEach { (day, list) ->
                    item(key = day, span = { GridItemSpan(maxLineSpan) }) { Text(day, Modifier.padding(vertical = 8.dp)) }
                    items(list, key = { it.uri.toString() }) { m ->
                        val key = m.uri.toString()
                        fun toggle() { selected = if (key in selected) selected - key else selected + key }
                        Thumb(
                            m, key in selected,
                            { if (selected.isEmpty()) viewing = key else toggle() },
                            { toggle() },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Thumb(m: Media, selected: Boolean, onClick: () -> Unit, onLong: () -> Unit) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, m.uri) { value = MediaRepo.thumbnail(context, m) }
    Box(
        Modifier.fillMaxWidth().aspectRatio(1f).padding(1.dp).background(Color(0xFF1C1C1C))
            .combinedClickable(onClick = onClick, onLongClick = onLong, onLongClickLabel = "Select")
            .semantics { contentDescription = m.name },
    ) {
        bitmap?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        if (m.video) Text("▶", Modifier.align(Alignment.BottomEnd).padding(4.dp), color = Color.White)
        if (selected) Box(Modifier.fillMaxSize().background(Color(0x88000000)), Alignment.Center) { Text("✓", color = Color.White) }
    }
}
