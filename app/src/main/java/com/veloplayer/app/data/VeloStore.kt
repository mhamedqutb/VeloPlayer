package com.veloplayer.app.data

import android.content.Context
import com.veloplayer.app.util.FormatUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class VeloStore(context: Context) {

    private val prefs = context.getSharedPreferences("veloplayer_store_v1", Context.MODE_PRIVATE)

    private val _favorites = MutableStateFlow(loadStringSet(KEY_FAVORITES))
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private val _privateIds = MutableStateFlow(loadStringSet(KEY_PRIVATE))
    val privateIds: StateFlow<Set<String>> = _privateIds.asStateFlow()

    private val _positions = MutableStateFlow(loadLongMap(KEY_POSITIONS))
    val positions: StateFlow<Map<String, Long>> = _positions.asStateFlow()

    private val _durations = MutableStateFlow(loadLongMap(KEY_DURATIONS))
    val durations: StateFlow<Map<String, Long>> = _durations.asStateFlow()

    private val _viewCounts = MutableStateFlow(loadIntMap(KEY_VIEWS))
    val viewCounts: StateFlow<Map<String, Int>> = _viewCounts.asStateFlow()

    private val _labels = MutableStateFlow(loadLabels())
    val labels: StateFlow<List<String>> = _labels.asStateFlow()

    private val _videoLabels = MutableStateFlow(loadStringMap(KEY_VIDEO_LABELS))
    val videoLabels: StateFlow<Map<String, String>> = _videoLabels.asStateFlow()

    private val _savedStreams = MutableStateFlow(loadSavedStreams())
    val savedStreams: StateFlow<List<SavedStream>> = _savedStreams.asStateFlow()

    private val _m3uChannels = MutableStateFlow(loadM3uChannels())
    val m3uChannels: StateFlow<List<M3uChannel>> = _m3uChannels.asStateFlow()

    private val _settingsFlow = MutableStateFlow(loadSettings())
    val settingsFlow: StateFlow<AppSettings> = _settingsFlow.asStateFlow()

    val settings: AppSettings
        get() = _settingsFlow.value

    fun hasPin(): Boolean = !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()

    fun setPin(pin: String) {
        prefs.edit().putString(KEY_PIN_HASH, FormatUtils.sha256(pin)).apply()
    }

    fun verifyPin(pin: String): Boolean {
        val saved = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return saved == FormatUtils.sha256(pin)
    }

    fun toggleFavorite(id: String) {
        val next = _favorites.value.toMutableSet()
        if (!next.add(id)) next.remove(id)
        _favorites.value = next
        saveStringSet(KEY_FAVORITES, next)
    }

    fun togglePrivate(id: String) {
        val next = _privateIds.value.toMutableSet()
        if (!next.add(id)) next.remove(id)
        _privateIds.value = next
        saveStringSet(KEY_PRIVATE, next)
    }

    fun saveProgress(id: String, positionMs: Long, durationMs: Long) {
        val posMap = _positions.value.toMutableMap()
        val durMap = _durations.value.toMutableMap()
        // If near end (>95%), clear resume point so video replays cleanly
        if (durationMs > 0L && positionMs > (durationMs * 0.95f).toLong()) {
            posMap.remove(id)
        } else if (positionMs > 2000L) {
            posMap[id] = positionMs
        }
        if (durationMs > 0L) durMap[id] = durationMs
        _positions.value = posMap
        _durations.value = durMap
        saveLongMap(KEY_POSITIONS, posMap)
        saveLongMap(KEY_DURATIONS, durMap)
    }

    fun getPosition(id: String): Long = _positions.value[id] ?: 0L

    fun incrementViewCount(id: String) {
        val next = _viewCounts.value.toMutableMap()
        next[id] = (next[id] ?: 0) + 1
        _viewCounts.value = next
        saveIntMap(KEY_VIEWS, next)
    }

    fun addLabel(label: String) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        val next = _labels.value.toMutableList()
        if (next.none { it.equals(clean, ignoreCase = true) }) {
            next.add(clean)
            _labels.value = next
            prefs.edit().putString(KEY_LABELS, JSONArray(next).toString()).apply()
        }
    }

    fun deleteLabel(label: String) {
        val next = _labels.value.filterNot { it == label }
        _labels.value = next
        prefs.edit().putString(KEY_LABELS, JSONArray(next).toString()).apply()
        val mapNext = _videoLabels.value.filterValues { it != label }
        _videoLabels.value = mapNext
        saveStringMap(KEY_VIDEO_LABELS, mapNext)
    }

    fun assignLabel(videoId: String, label: String?) {
        val next = _videoLabels.value.toMutableMap()
        if (label.isNullOrBlank()) next.remove(videoId) else next[videoId] = label
        _videoLabels.value = next
        saveStringMap(KEY_VIDEO_LABELS, next)
    }

    fun upsertStream(stream: SavedStream) {
        val list = _savedStreams.value.toMutableList()
        val idx = list.indexOfFirst { it.id == stream.id || it.url == stream.url }
        val updated = stream.copy(lastPlayedAt = System.currentTimeMillis())
        if (idx >= 0) {
            list[idx] = updated.copy(isFavorite = list[idx].isFavorite || updated.isFavorite)
        } else {
            list.add(0, updated)
        }
        val trimmed = list.sortedByDescending { it.lastPlayedAt }.take(100)
        _savedStreams.value = trimmed
        saveSavedStreams(trimmed)
    }

    fun toggleStreamFavorite(id: String) {
        val next = _savedStreams.value.map {
            if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it
        }
        _savedStreams.value = next
        saveSavedStreams(next)
    }

    fun deleteStream(id: String) {
        val next = _savedStreams.value.filterNot { it.id == id }
        _savedStreams.value = next
        saveSavedStreams(next)
    }

    fun saveM3uChannels(channels: List<M3uChannel>, append: Boolean = false) {
        val next = if (append) {
            (_m3uChannels.value + channels).distinctBy { it.url + "|" + it.name }.take(2000)
        } else {
            channels.take(2000)
        }
        _m3uChannels.value = next
        saveM3uList(next)
    }

    fun clearM3uChannels() {
        _m3uChannels.value = emptyList()
        prefs.edit().remove(KEY_M3U_CHANNELS).apply()
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settingsFlow.value)
        _settingsFlow.value = next
        val obj = JSONObject().apply {
            put("languageCode", next.languageCode)
            put("autoResume", next.autoResume)
            put("gesturesEnabled", next.gesturesEnabled)
            put("keepScreenOn", next.keepScreenOn)
            put("defaultSpeed", next.defaultSpeed.toDouble())
            put("defaultPresetKey", next.defaultPresetKey)
            put("isGridView", next.isGridView)
        }
        prefs.edit().putString(KEY_SETTINGS, obj.toString()).apply()
    }

    // ---- Serialization helpers ----

    private fun loadStringSet(key: String): Set<String> =
        prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet()

    private fun saveStringSet(key: String, set: Set<String>) {
        prefs.edit().putStringSet(key, set.toSet()).apply()
    }

    private fun loadLongMap(key: String): Map<String, Long> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { k -> put(k, obj.optLong(k, 0L)) }
            }
        }.getOrDefault(emptyMap())
    }

    private fun saveLongMap(key: String, map: Map<String, Long>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(key, obj.toString()).apply()
    }

    private fun loadIntMap(key: String): Map<String, Int> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { k -> put(k, obj.optInt(k, 0)) }
            }
        }.getOrDefault(emptyMap())
    }

    private fun saveIntMap(key: String, map: Map<String, Int>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(key, obj.toString()).apply()
    }

    private fun loadStringMap(key: String): Map<String, String> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { k -> put(k, obj.optString(k, "")) }
            }
        }.getOrDefault(emptyMap())
    }

    private fun saveStringMap(key: String, map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(key, obj.toString()).apply()
    }

    private fun loadLabels(): List<String> {
        val raw = prefs.getString(KEY_LABELS, null)
        if (raw.isNullOrBlank()) {
            return if (FormatUtils.isArabicLocale()) {
                listOf("أفلام", "مسلسلات", "رياضة", "وثائقيات", "مقاطع")
            } else {
                listOf("Movies", "Series", "Sports", "Documentaries", "Clips")
            }
        }
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    private fun loadSavedStreams(): List<SavedStream> {
        val raw = prefs.getString(KEY_STREAMS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val o = arr.getJSONObject(idx)
                SavedStream(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    url = o.optString("url"),
                    userAgent = o.optString("userAgent"),
                    referer = o.optString("referer"),
                    origin = o.optString("origin"),
                    cookie = o.optString("cookie"),
                    authorization = o.optString("authorization"),
                    customHeadersRaw = o.optString("customHeadersRaw"),
                    formatBadge = o.optString("formatBadge", "STREAM"),
                    isLiveLikely = o.optBoolean("isLiveLikely", false),
                    isFavorite = o.optBoolean("isFavorite", false),
                    lastPlayedAt = o.optLong("lastPlayedAt", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveSavedStreams(list: List<SavedStream>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("title", s.title)
                put("url", s.url)
                put("userAgent", s.userAgent)
                put("referer", s.referer)
                put("origin", s.origin)
                put("cookie", s.cookie)
                put("authorization", s.authorization)
                put("customHeadersRaw", s.customHeadersRaw)
                put("formatBadge", s.formatBadge)
                put("isLiveLikely", s.isLiveLikely)
                put("isFavorite", s.isFavorite)
                put("lastPlayedAt", s.lastPlayedAt)
            })
        }
        prefs.edit().putString(KEY_STREAMS, arr.toString()).apply()
    }

    private fun loadM3uChannels(): List<M3uChannel> {
        val raw = prefs.getString(KEY_M3U_CHANNELS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val o = arr.getJSONObject(idx)
                M3uChannel(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    url = o.optString("url"),
                    group = o.optString("group", "General"),
                    logoUrl = o.optString("logoUrl"),
                    userAgent = o.optString("userAgent"),
                    referer = o.optString("referer"),
                    origin = o.optString("origin"),
                    cookie = o.optString("cookie"),
                    playlistName = o.optString("playlistName")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveM3uList(list: List<M3uChannel>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("url", c.url)
                put("group", c.group)
                put("logoUrl", c.logoUrl)
                put("userAgent", c.userAgent)
                put("referer", c.referer)
                put("origin", c.origin)
                put("cookie", c.cookie)
                put("playlistName", c.playlistName)
            })
        }
        prefs.edit().putString(KEY_M3U_CHANNELS, arr.toString()).apply()
    }

    private fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return runCatching {
            val o = JSONObject(raw)
            AppSettings(
                languageCode = o.optString("languageCode", "system"),
                autoResume = o.optBoolean("autoResume", true),
                gesturesEnabled = o.optBoolean("gesturesEnabled", true),
                keepScreenOn = o.optBoolean("keepScreenOn", true),
                defaultSpeed = o.optDouble("defaultSpeed", 1.0).toFloat(),
                defaultPresetKey = o.optString("defaultPresetKey", EnhancePreset.NORMAL.key),
                isGridView = o.optBoolean("isGridView", false)
            )
        }.getOrDefault(AppSettings())
    }

    companion object {
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_PRIVATE = "private_ids"
        private const val KEY_POSITIONS = "positions"
        private const val KEY_DURATIONS = "durations"
        private const val KEY_VIEWS = "view_counts"
        private const val KEY_LABELS = "custom_labels"
        private const val KEY_VIDEO_LABELS = "video_labels"
        private const val KEY_STREAMS = "saved_streams"
        private const val KEY_M3U_CHANNELS = "m3u_channels"
        private const val KEY_SETTINGS = "settings"
        private const val KEY_PIN_HASH = "pin_hash"
    }
}
