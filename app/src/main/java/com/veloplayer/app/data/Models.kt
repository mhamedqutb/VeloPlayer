package com.veloplayer.app.data

data class LocalVideo(
    val id: String,
    val uri: String,
    val title: String,
    val displayName: String,
    val folderName: String,
    val bucketId: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val dateAddedSec: Long,
    val mimeType: String,
    val path: String = ""
)

data class VideoFolder(
    val bucketId: String,
    val name: String,
    val videoCount: Int,
    val totalSizeBytes: Long,
    val previewUri: String
)

data class SavedStream(
    val id: String,
    val title: String,
    val url: String,
    val userAgent: String = "",
    val referer: String = "",
    val origin: String = "",
    val cookie: String = "",
    val authorization: String = "",
    val customHeadersRaw: String = "",
    val formatBadge: String = "STREAM",
    val isLiveLikely: Boolean = false,
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long = 0L
) {
    fun toHeadersMap(): Map<String, String> {
        val map = linkedMapOf<String, String>()
        if (userAgent.isNotBlank()) map["User-Agent"] = userAgent.trim()
        if (referer.isNotBlank()) map["Referer"] = referer.trim()
        if (origin.isNotBlank()) map["Origin"] = origin.trim()
        if (cookie.isNotBlank()) map["Cookie"] = cookie.trim()
        if (authorization.isNotBlank()) map["Authorization"] = authorization.trim()
        customHeadersRaw.lines().forEach { line ->
            val idx = line.indexOf(':')
            if (idx > 0) {
                val k = line.substring(0, idx).trim()
                val v = line.substring(idx + 1).trim()
                if (k.isNotEmpty() && v.isNotEmpty()) map[k] = v
            }
        }
        return map
    }
}

data class M3uChannel(
    val id: String,
    val name: String,
    val url: String,
    val group: String = "General",
    val logoUrl: String = "",
    val userAgent: String = "",
    val referer: String = "",
    val origin: String = "",
    val cookie: String = "",
    val playlistName: String = ""
) {
    fun toHeadersMap(): Map<String, String> {
        val map = linkedMapOf<String, String>()
        if (userAgent.isNotBlank()) map["User-Agent"] = userAgent
        if (referer.isNotBlank()) map["Referer"] = referer
        if (origin.isNotBlank()) map["Origin"] = origin
        if (cookie.isNotBlank()) map["Cookie"] = cookie
        return map
    }
}

data class PlaybackItem(
    val id: String,
    val uri: String,
    val title: String,
    val isOnline: Boolean,
    val headers: Map<String, String> = emptyMap(),
    val subtitleUri: String? = null,
    val mimeTypeHint: String? = null,
    val isLiveHint: Boolean = false
)

data class PictureEnhance(
    val brightness: Float = 0f,     // -0.5 .. +0.5
    val contrast: Float = 1.0f,     // 0.5 .. 2.0
    val saturation: Float = 1.0f,   // 0.0 .. 2.0
    val warmth: Float = 0f,         // 0.0 .. 0.4
    val presetName: String = "Normal"
)

enum class EnhancePreset(
    val key: String,
    val labelEn: String,
    val labelAr: String,
    val config: PictureEnhance
) {
    NORMAL("Normal", "Normal", "عادي", PictureEnhance(0f, 1.0f, 1.0f, 0f, "Normal")),
    VIVID("Vivid", "Vivid", "زاهي", PictureEnhance(0.05f, 1.18f, 1.38f, 0f, "Vivid")),
    CINEMA("Cinema", "Cinema", "سينما", PictureEnhance(-0.04f, 1.22f, 0.92f, 0.14f, "Cinema")),
    CLASSIC("Classic Boost", "Classic Boost", "تحسين قديم", PictureEnhance(0.10f, 1.28f, 1.15f, 0.04f, "Classic Boost")),
    HDR_POP("HDR Pop", "HDR Pop", "وضوح HDR", PictureEnhance(0.08f, 1.32f, 1.45f, 0f, "HDR Pop")),
    NIGHT("Night", "Night", "ليلي", PictureEnhance(-0.16f, 0.95f, 0.80f, 0.26f, "Night"));

    companion object {
        fun fromKey(key: String): EnhancePreset = entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

enum class SortOption {
    DATE_DESC,
    NAME_ASC,
    DURATION_DESC,
    SIZE_DESC,
    VIEWS_DESC
}

data class AppSettings(
    val languageCode: String = "system", // "system", "ar", "en"
    val autoResume: Boolean = true,
    val gesturesEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val defaultSpeed: Float = 1.0f,
    val defaultPresetKey: String = EnhancePreset.NORMAL.key,
    val isGridView: Boolean = false
)
