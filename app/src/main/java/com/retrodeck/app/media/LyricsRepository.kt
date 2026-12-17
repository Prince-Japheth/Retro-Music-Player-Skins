package com.retrodeck.app.media

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Song lyrics from LRCLIB (lrclib.net — free, open, no key). Only the track's title, artist,
 * album and length are sent. Used by The Daily Spin (page + widget).
 */
object LyricsRepository {
    data class Line(val timeMs: Long, val text: String)

    enum class Status { Idle, Loading, Found, Instrumental, Missing }

    data class State(
        val key: String = "",
        val status: Status = Status.Idle,
        val plain: List<String> = emptyList(),
        /** Time-stamped lines when available (lets the page highlight the line being sung). */
        val synced: List<Line> = emptyList(),
    ) {
        val lines: List<String> get() = if (synced.isNotEmpty()) synced.map { it.text } else plain

        /** Index of the line being sung at [posMs] (synced), or an estimate from song progress (plain). */
        fun currentIndex(posMs: Long, durationMs: Long): Int {
            if (synced.isNotEmpty()) return synced.indexOfLast { it.timeMs <= posMs }.coerceAtLeast(0)
            if (plain.isEmpty() || durationMs <= 0) return 0
            return ((posMs.toFloat() / durationMs) * plain.size).toInt().coerceIn(0, plain.size - 1)
        }
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    /** Puts [s] on screen directly, for previews and store-art exports (debug builds). */
    internal fun showForPreview(s: State) { _state.value = s }
    private val cache = object : LinkedHashMap<String, State>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, State>?) = size > 40
    }

    fun keyOf(title: String, artist: String) = "${artist.lowercase()}|${title.lowercase()}"

    suspend fun load(title: String, artist: String, album: String, durationMs: Long) {
        val key = keyOf(title, artist)
        if (_state.value.key == key && _state.value.status != Status.Missing) return
        cache[key]?.let { _state.value = it; return }
        _state.value = State(key, Status.Loading)
        val result = withContext(Dispatchers.IO) { runCatching { fetch(key, title, artist, album, durationMs) }.getOrNull() }
            ?: State(key, Status.Missing)
        cache[key] = result
        if (_state.value.key == key) _state.value = result
    }

    private fun fetch(key: String, title: String, artist: String, album: String, durationMs: Long): State {
        val mainArtist = artist.split(",", " feat.", " ft.", " & ", " x ").first().trim()
        val q = buildString {
            append("track_name=").append(enc(cleanTitle(title)))
            append("&artist_name=").append(enc(mainArtist))
            if (album.isNotBlank()) append("&album_name=").append(enc(album))
            if (durationMs > 0) append("&duration=").append(durationMs / 1000)
        }
        http("https://lrclib.net/api/get?$q")?.let { return parse(key, JSONObject(it)) }
        // fall back to a search (tolerates small title/album differences)
        val found = http("https://lrclib.net/api/search?track_name=${enc(cleanTitle(title))}&artist_name=${enc(mainArtist)}")
            ?.let { JSONArray(it) } ?: return State(key, Status.Missing)
        for (i in 0 until found.length()) {
            val s = parse(key, found.getJSONObject(i))
            if (s.status == Status.Found || s.status == Status.Instrumental) return s
        }
        return State(key, Status.Missing)
    }

    /** "Song (Remastered 2011) - Live" -> "Song" for better matches. */
    private fun cleanTitle(t: String) = t
        .replace(Regex("\\s*[\\(\\[](feat\\.?|ft\\.?|featuring|with)\\s[^)\\]]*[\\)\\]]", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s*[\\(\\[][^)\\]]*(remaster|live|version|edit|mix)[^)\\]]*[\\)\\]]", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s+-\\s+.*(remaster|live|version|edit|mix).*$", RegexOption.IGNORE_CASE), "").trim()

    private fun parse(key: String, o: JSONObject): State {
        if (o.optBoolean("instrumental")) return State(key, Status.Instrumental)
        val synced = o.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }?.let(::parseLrc).orEmpty()
        val plain = o.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }?.lines()?.map { it.trim() }.orEmpty()
        return if (synced.isEmpty() && plain.isEmpty()) State(key, Status.Missing) else State(key, Status.Found, plain, synced)
    }

    private fun parseLrc(lrc: String): List<Line> {
        val tag = Regex("\\[(\\d+):(\\d+(?:\\.\\d+)?)]")
        return lrc.lines().flatMap { raw ->
            val times = tag.findAll(raw).map { (it.groupValues[1].toLong() * 60_000 + (it.groupValues[2].toDouble() * 1000).toLong()) }.toList()
            val text = raw.replace(tag, "").trim()
            times.map { Line(it, text) }
        }.sortedBy { it.timeMs }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun http(url: String): String? {
        val c = URL(url).openConnection() as HttpURLConnection
        return try {
            c.connectTimeout = 8_000
            c.readTimeout = 8_000
            c.setRequestProperty("User-Agent", "RetroDeck/0.1 (Android music skin app)")
            if (c.responseCode == 200) c.inputStream.bufferedReader().use { it.readText() } else null
        } finally {
            c.disconnect()
        }
    }
}
