package com.veloplayer.app.util

import com.veloplayer.app.data.M3uChannel
import com.veloplayer.app.data.SavedStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

object StreamUtils {

    val USER_AGENT_PRESETS = listOf(
        "Default" to "",
        "VLC" to "VLC/3.0.20 LibVLC/3.0.20",
        "Chrome Mobile" to "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
        "IPTV Player" to "ExoPlayerLib/1.5.1 (Linux;Android 14) VeloPlayer/1.0",
        "Safari iOS" to "Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1"
    )

    val SAMPLE_STREAMS = listOf(
        SavedStream(
            id = "sample_hls_bbb",
            title = "Big Buck Bunny (HLS Adaptive 1080p)",
            url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            formatBadge = "HLS",
            isLiveLikely = false
        ),
        SavedStream(
            id = "sample_dash_tos",
            title = "Tears of Steel (MPEG-DASH)",
            url = "https://dash.akamaized.net/akamai/bbb_30fps/bbb_30fps.mpd",
            formatBadge = "DASH",
            isLiveLikely = false
        ),
        SavedStream(
            id = "sample_hls_live_like",
            title = "Sintel Trailer (HLS Stream)",
            url = "https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8",
            formatBadge = "HLS",
            isLiveLikely = false
        ),
        SavedStream(
            id = "sample_mp4_elephants",
            title = "Big Buck Bunny (Direct MP4 HD)",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            formatBadge = "MP4",
            isLiveLikely = false
        )
    )

    fun detectFormatBadge(url: String): String {
        val clean = url.lowercase(Locale.US).substringBefore('?').substringBefore('#')
        return when {
            clean.startsWith("rtsp://") || clean.startsWith("rtsps://") -> "RTSP"
            clean.startsWith("rtmp://") || clean.startsWith("rtmps://") -> "RTMP"
            clean.startsWith("mms://") -> "MMS"
            clean.contains(".m3u8") || clean.contains("/hls") -> "HLS"
            clean.contains(".mpd") || clean.contains("/dash") -> "DASH"
            clean.contains(".ism/manifest") || clean.contains(".isml") -> "MSS"
            clean.endsWith(".m3u") -> "M3U"
            clean.endsWith(".ts") -> "TS LIVE"
            clean.endsWith(".mkv") -> "MKV"
            clean.endsWith(".mp4") -> "MP4"
            clean.endsWith(".webm") -> "WEBM"
            clean.endsWith(".flv") -> "FLV"
            clean.endsWith(".avi") -> "AVI"
            clean.endsWith(".mov") -> "MOV"
            clean.endsWith(".3gp") -> "3GP"
            clean.startsWith("content://") || clean.startsWith("file://") -> "LOCAL"
            clean.contains("live") -> "LIVE"
            else -> "STREAM"
        }
    }

    fun isLikelyLive(url: String): Boolean {
        val lower = url.lowercase(Locale.US)
        return lower.startsWith("rtsp://") ||
            lower.startsWith("rtmp://") ||
            lower.startsWith("rtmps://") ||
            lower.contains("live") ||
            lower.endsWith(".ts") ||
            lower.contains(".ts?")
    }

    fun isPlaylistUrl(url: String): Boolean {
        val clean = url.lowercase(Locale.US).substringBefore('?').substringBefore('#')
        return clean.endsWith(".m3u")
    }

    fun extractUrlFromText(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val pattern = Pattern.compile("(https?|rtsp|rtsps|rtmp|rtmps|mms)://\\S+", Pattern.CASE_INSENSITIVE)
        val matcher = pattern.matcher(text)
        return if (matcher.find()) matcher.group(0)?.trimEnd('.', ',', ')', ']') else null
    }

    fun inferTitleFromUrl(url: String): String {
        val cleaned = url.substringBefore('?').substringBefore('#').trimEnd('/')
        val segment = cleaned.substringAfterLast('/', "").trim()
        return if (segment.isNotBlank() && segment.length <= 60) {
            segment.replace('_', ' ').replace('-', ' ')
        } else {
            detectFormatBadge(url) + " Stream"
        }
    }

    fun parseM3u(content: String, playlistName: String = "IPTV"): List<M3uChannel> {
        val lines = content.lines().map { it.trim() }
        val channels = mutableListOf<M3uChannel>()

        var currentName = ""
        var currentGroup = "General"
        var currentLogo = ""
        var currentUa = ""
        var currentReferer = ""
        var currentOrigin = ""
        var currentCookie = ""

        val attrPattern = Pattern.compile("([a-zA-Z0-9_-]+)=\"([^\"]*)\"")

        for (line in lines) {
            if (line.isEmpty()) continue
            when {
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    currentUa = ""
                    currentReferer = ""
                    currentOrigin = ""
                    currentCookie = ""
                    currentGroup = "General"
                    currentLogo = ""

                    val matcher = attrPattern.matcher(line)
                    while (matcher.find()) {
                        val key = matcher.group(1)?.lowercase(Locale.US) ?: continue
                        val value = matcher.group(2).orEmpty()
                        when (key) {
                            "group-title" -> if (value.isNotBlank()) currentGroup = value
                            "tvg-logo" -> currentLogo = value
                            "http-user-agent" -> currentUa = value
                            "http-referrer", "http-referer" -> currentReferer = value
                        }
                    }
                    val commaIdx = line.lastIndexOf(',')
                    currentName = if (commaIdx >= 0 && commaIdx < line.lastIndex) {
                        line.substring(commaIdx + 1).trim()
                    } else {
                        "Channel ${channels.size + 1}"
                    }
                }
                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    val opt = line.substringAfter(':')
                    val key = opt.substringBefore('=').trim().lowercase(Locale.US)
                    val valPart = opt.substringAfter('=', "").trim()
                    when (key) {
                        "http-user-agent" -> currentUa = valPart
                        "http-referrer", "http-referer" -> currentReferer = valPart
                        "http-origin" -> currentOrigin = valPart
                    }
                }
                line.startsWith("#EXTHTTP:", ignoreCase = true) -> {
                    val raw = line.substringAfter(':').trim()
                    val cookieMatch = Regex("\"Cookie\"\\s*:\\s*\"([^\"]+)\"", RegexOption.IGNORE_CASE).find(raw)
                    if (cookieMatch != null) currentCookie = cookieMatch.groupValues[1]
                    val uaMatch = Regex("\"User-Agent\"\\s*:\\s*\"([^\"]+)\"", RegexOption.IGNORE_CASE).find(raw)
                    if (uaMatch != null) currentUa = uaMatch.groupValues[1]
                }
                line.startsWith("#") -> {
                    // Ignore other comments/metadata lines
                }
                line.startsWith("http://", true) ||
                    line.startsWith("https://", true) ||
                    line.startsWith("rtsp://", true) ||
                    line.startsWith("rtmp://", true) ||
                    line.startsWith("rtmps://", true) -> {
                    val name = currentName.ifBlank { inferTitleFromUrl(line) }
                    channels.add(
                        M3uChannel(
                            id = UUID.randomUUID().toString(),
                            name = name,
                            url = line,
                            group = currentGroup.ifBlank { "General" },
                            logoUrl = currentLogo,
                            userAgent = currentUa,
                            referer = currentReferer,
                            origin = currentOrigin,
                            cookie = currentCookie,
                            playlistName = playlistName
                        )
                    )
                    currentName = ""
                }
            }
        }
        return channels
    }

    suspend fun fetchTextUrl(url: String, userAgent: String = ""): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val client = OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .followRedirects(true)
                    .followSslRedirects(true)
                    .build()

                val reqBuilder = Request.Builder().url(url.trim())
                if (userAgent.isNotBlank()) {
                    reqBuilder.header("User-Agent", userAgent)
                } else {
                    reqBuilder.header("User-Agent", "VeloPlayer/1.0 (Android)")
                }
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("HTTP ${resp.code}: ${resp.message}")
                    }
                    resp.body?.string() ?: throw IllegalStateException("Empty response")
                }
            }
        }
}
