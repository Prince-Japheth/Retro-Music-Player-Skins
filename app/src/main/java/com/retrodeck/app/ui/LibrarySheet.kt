package com.retrodeck.app.ui

import android.content.Intent
import com.retrodeck.app.R
import androidx.compose.ui.res.stringResource
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.retrodeck.app.media.LocalLibrary
import com.retrodeck.app.media.LocalPlayer
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.media.Song
import com.retrodeck.app.ui.skins.Txt
import com.retrodeck.app.ui.skins.colorsFor
import com.retrodeck.app.ui.skins.formatTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Accent = Color(0xFFFF5A36)

/** How the library is ordered; tapping the active one again flips its direction. Remembered between visits. */
private enum class SortBy(@androidx.annotation.StringRes val label: Int) { Title(R.string.sort_title), Artist(R.string.sort_artist), Album(R.string.sort_album), Recent(R.string.sort_recent) }

private fun sorted(songs: List<Song>, by: SortBy, reversed: Boolean): List<Song> {
    val ci = String.CASE_INSENSITIVE_ORDER
    val c: Comparator<Song> = when (by) {
        SortBy.Title -> compareBy(ci) { s: Song -> s.title }.thenBy(ci) { it.artist }
        SortBy.Artist -> compareBy(ci) { s: Song -> s.artist }.thenBy(ci) { it.album }.thenBy(ci) { it.title }
        SortBy.Album -> compareBy(ci) { s: Song -> s.album.ifBlank { "\uFFFF" } }.thenBy(ci) { it.title }
        SortBy.Recent -> compareByDescending<Song> { it.dateAdded }.thenBy(ci) { it.title }
    }
    return songs.sortedWith(if (reversed) c.reversed() else c)
}

@Composable
private fun directionLabel(by: SortBy, reversed: Boolean) = when (by) {
    SortBy.Recent -> if (reversed) stringResource(R.string.sort_oldest) else stringResource(R.string.sort_newest)
    else -> if (reversed) stringResource(R.string.sort_za) else stringResource(R.string.sort_az)
}
private val Muted = Color(0xFF8E93A0)

/** Songs stored on the phone, played on RetroDeck's own player. */
@Composable
fun LibrarySheet(np: NowPlaying, onConnect: (() -> Unit)? = null, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(LocalLibrary.hasPermission(context)) }
    var refused by remember { mutableStateOf(false) }
    var askedAt by remember { mutableStateOf(0L) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        // Closing the question once is not a final no: only send people to settings when Android stopped asking,
        // which shows as an answer that comes back at once, without any dialog.
        refused = !ok && SystemClock.elapsedRealtime() - askedAt < 400
    }
    // switched on in the phone's settings meanwhile
    LifecycleResumeEffect(Unit) {
        if (LocalLibrary.hasPermission(context)) granted = true
        onPauseOrDispose { }
    }
    var songs by remember { mutableStateOf<List<Song>?>(null) }
    LaunchedEffect(granted) {
        if (granted) songs = withContext(Dispatchers.IO) { LocalLibrary.load(context) }
    }
    var query by remember { mutableStateOf("") }
    val prefs = remember { context.getSharedPreferences("library", android.content.Context.MODE_PRIVATE) }
    var sortBy by remember { mutableStateOf(runCatching { SortBy.valueOf(prefs.getString("sort", null) ?: "") }.getOrDefault(SortBy.Title)) }
    var reversed by remember { mutableStateOf(prefs.getBoolean("sort_reversed", false)) }
    val shown = remember(songs, query, sortBy, reversed) {
        val q = query.trim()
        sorted(songs.orEmpty().filter { q.isEmpty() || it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true) }, sortBy, reversed)
    }
    val ours = np.sourcePackage == context.packageName

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss)
            .safeDrawingPadding()
            .padding(12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .heightIn(max = 760.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF16171B))
                .clickable(remember { MutableInteractionSource() }, null) {}
                .padding(16.dp),
        ) {
            Txt(stringResource(R.string.library_title), TextStyle(color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black))
            Txt(stringResource(R.string.library_subtitle), TextStyle(color = Muted, fontSize = 12.sp), Modifier.padding(top = 2.dp, bottom = 12.dp), maxLines = 2)
            when {
                !granted -> AccessPrompt(refused) {
                    if (!refused) { askedAt = SystemClock.elapsedRealtime(); ask.launch(LocalLibrary.permission) }
                    else context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
                songs == null -> Note(stringResource(R.string.library_loading))
                songs!!.isEmpty() -> {
                    Note(stringResource(R.string.library_empty))
                    if (onConnect != null) PrimaryButton(stringResource(R.string.onboarding_allow), onConnect)
                }
                else -> {
                    SearchField(query) { query = it }
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Chip(stringResource(R.string.library_shuffle_all), highlight = true) {
                            LocalPlayer.play(context, shown, (shown.indices).random(), shuffle = true)
                            onDismiss()
                        }
                        Spacer(Modifier.weight(1f))
                        Txt(context.resources.getQuantityString(R.plurals.library_count, shown.size, shown.size), TextStyle(color = Muted, fontSize = 12.sp))
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SortBy.entries.forEach { option ->
                            val active = option == sortBy
                            SortPill(if (active) "${stringResource(option.label)} · ${directionLabel(option, reversed)}" else stringResource(option.label), active) {
                                if (active) reversed = !reversed else { sortBy = option; reversed = false }
                                prefs.edit().putString("sort", sortBy.name).putBoolean("sort_reversed", reversed).apply()
                            }
                        }
                    }
                    if (shown.isEmpty()) Note(stringResource(R.string.library_no_match, query.trim()))
                    LazyColumn(Modifier.fillMaxWidth()) {
                        itemsIndexed(shown, key = { _, s -> s.id }) { i, s ->
                            SongRow(s, playing = ours && np.title == s.title && np.artist == s.artist) {
                                LocalPlayer.play(context, shown, i)
                                onDismiss()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessPrompt(refused: Boolean, onClick: () -> Unit) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Txt(
        if (refused) stringResource(R.string.library_access_off)
        else stringResource(R.string.library_access_ask),
        TextStyle(color = Color(0xFFCFD2DA), fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 20.sp),
        maxLines = 4,
    )
    Spacer(Modifier.height(16.dp))
    PrimaryButton(if (refused) stringResource(R.string.library_open_settings) else stringResource(R.string.library_allow), onClick)
}

@Composable
private fun SortPill(text: String, active: Boolean, onClick: () -> Unit) = Box(
    Modifier
        .clip(RoundedCornerShape(50))
        .background(if (active) Accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f))
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 6.dp),
) { Txt(text, TextStyle(color = if (active) Accent else Color(0xFFCFD2DA), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)) }

@Composable
private fun Note(text: String) = Txt(
    text,
    TextStyle(color = Muted, fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 20.sp),
    Modifier.fillMaxWidth().padding(vertical = 24.dp),
    maxLines = 4,
)

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.08f)).padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        if (value.isEmpty()) Txt(stringResource(R.string.library_search), TextStyle(color = Muted, fontSize = 14.sp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
            cursorBrush = SolidColor(Accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SongRow(song: Song, playing: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (playing) Accent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Thumb(song)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Txt(song.title, TextStyle(color = if (playing) Accent else Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
            Txt(listOf(song.artist, song.album).filter { it.isNotBlank() }.joinToString(" · "), TextStyle(color = Muted, fontSize = 12.sp))
        }
        Spacer(Modifier.width(10.dp))
        Txt(formatTime(song.durationMs), TextStyle(color = Muted, fontSize = 12.sp))
    }
}

/** The song's cover from Android's thumbnail cache, or a colored tile when it has none. */
@Composable
private fun Thumb(song: Song) {
    val context = LocalContext.current
    val img by produceState<ImageBitmap?>(null, song.id) {
        value = withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT >= 29) runCatching { context.contentResolver.loadThumbnail(song.uri, Size(144, 144), null).asImageBitmap() }.getOrNull()
            else null
        }
    }
    val shape = RoundedCornerShape(8.dp)
    val m = Modifier.size(44.dp).clip(shape)
    val art = img
    if (art != null) {
        Image(art, null, m, contentScale = ContentScale.Crop)
    } else {
        val (a, b) = colorsFor(song.album.ifBlank { song.title })
        Box(m.background(Brush.linearGradient(listOf(a, b))), contentAlignment = Alignment.Center) {
            Txt("♪", TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 18.sp, fontWeight = FontWeight.Bold))
        }
    }
}
