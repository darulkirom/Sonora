package com.sonora.ext.ytmusic

import com.sonora.extension.api.FeedSection
import com.sonora.extension.api.MediaItem
import com.sonora.extension.api.MediaKind
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale

/** Minimal client for the YouTube Music web API (WEB_REMIX). Parsing is defensive: unknown shapes are skipped. */
internal class InnerTube(private val client: OkHttpClient, rawCookie: String?) {

    private val cookie = rawCookie.orEmpty().replace("\n", "").replace("\r", "").trim()

    fun home(): List<FeedSection> {
        val root = browse("FEmusic_home")
        val sections = root.o("contents", "singleColumnBrowseResultsRenderer")
            .a("tabs").items().firstOrNull()
            .o("tabRenderer", "content", "sectionListRenderer")
            .a("contents").items()

        return sections.mapNotNull { section ->
            val shelf = section.o("musicCarouselShelfRenderer")
                ?: section.o("musicImmersiveCarouselShelfRenderer")
                ?: return@mapNotNull null
            val header = shelf.o("header")
            val title = (header.o("musicCarouselShelfBasicHeaderRenderer", "title")
                ?: header.o("musicImmersiveCarouselShelfBasicHeaderRenderer", "title")).runsText()
            val items = shelf.a("contents").items().mapNotNull { parseItem(it) }
            if (items.isEmpty()) null else FeedSection(title, items)
        }
    }

    private fun parseItem(content: JSONObject): MediaItem? {
        content.o("musicTwoRowItemRenderer")?.let { return twoRow(it) }
        content.o("musicResponsiveListItemRenderer")?.let { return listItem(it) }
        return null
    }

    private fun twoRow(r: JSONObject): MediaItem? {
        val title = r.o("title").runsText()
        if (title.isBlank()) return null
        val subtitle = r.o("subtitle").runsText()
        val thumb = thumbnail(r.o("thumbnailRenderer", "musicThumbnailRenderer", "thumbnail"))
        return fromEndpoint(r.o("navigationEndpoint"), title, subtitle, thumb)
    }

    private fun listItem(r: JSONObject): MediaItem? {
        val columns = r.a("flexColumns").items().map {
            it.o("musicResponsiveListItemFlexColumnRenderer", "text").runsText()
        }
        val title = columns.getOrNull(0).orEmpty()
        if (title.isBlank()) return null
        val subtitle = columns.getOrNull(1).orEmpty()
        val thumb = thumbnail(r.o("thumbnail", "musicThumbnailRenderer", "thumbnail"))
        val videoId = r.o("playlistItemData")?.optString("videoId").orEmpty().ifEmpty {
            r.o(
                "overlay", "musicItemThumbnailOverlayRenderer", "content",
                "musicPlayButtonRenderer", "playNavigationEndpoint", "watchEndpoint",
            )?.optString("videoId").orEmpty()
        }
        if (videoId.isNotEmpty()) {
            return MediaItem(videoId, MediaKind.SONG, title, subtitle, thumb, "$ORIGIN/watch?v=$videoId")
        }
        return fromEndpoint(r.o("navigationEndpoint"), title, subtitle, thumb)
    }

    private fun fromEndpoint(nav: JSONObject?, title: String, subtitle: String, thumb: String?): MediaItem? {
        val videoId = nav.o("watchEndpoint")?.optString("videoId").orEmpty()
        if (videoId.isNotEmpty()) {
            return MediaItem(videoId, MediaKind.SONG, title, subtitle, thumb, "$ORIGIN/watch?v=$videoId")
        }
        val browse = nav.o("browseEndpoint")
        val browseId = browse?.optString("browseId").orEmpty()
        if (browseId.isNotEmpty()) {
            val pageType = browse.o("browseEndpointContextSupportedConfigs", "browseEndpointContextMusicConfig")
                ?.optString("pageType").orEmpty()
            return when (pageType) {
                "MUSIC_PAGE_TYPE_ALBUM" ->
                    MediaItem(browseId, MediaKind.ALBUM, title, subtitle, thumb, "$ORIGIN/browse/$browseId")
                "MUSIC_PAGE_TYPE_ARTIST", "MUSIC_PAGE_TYPE_USER_CHANNEL" ->
                    MediaItem(browseId, MediaKind.ARTIST, title, subtitle, thumb, "$ORIGIN/channel/$browseId")
                "MUSIC_PAGE_TYPE_PLAYLIST" ->
                    MediaItem(browseId, MediaKind.PLAYLIST, title, subtitle, thumb, "$ORIGIN/playlist?list=${browseId.removePrefix("VL")}")
                else ->
                    MediaItem(browseId, MediaKind.PLAYLIST, title, subtitle, thumb, "$ORIGIN/browse/$browseId")
            }
        }
        val playlistId = nav.o("watchPlaylistEndpoint")?.optString("playlistId").orEmpty()
        if (playlistId.isNotEmpty()) {
            return MediaItem(playlistId, MediaKind.PLAYLIST, title, subtitle, thumb, "$ORIGIN/playlist?list=$playlistId")
        }
        return null
    }

    private fun thumbnail(obj: JSONObject?): String? {
        val url = obj.a("thumbnails").items().lastOrNull()?.optString("url").orEmpty()
        if (url.isEmpty()) return null
        // Googleusercontent thumbnails encode their size in the URL; ask for a sharper one.
        return url.replace(Regex("""=w\d+-h\d+"""), "=w360-h360")
    }

    private fun browse(browseId: String): JSONObject {
        val locale = Locale.getDefault()
        val body = JSONObject()
            .put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject()
                        .put("clientName", "WEB_REMIX")
                        .put("clientVersion", CLIENT_VERSION)
                        .put("hl", locale.language.ifEmpty { "en" })
                        .put("gl", locale.country.ifEmpty { "US" }),
                ),
            )
            .put("browseId", browseId)

        val request = Request.Builder()
            .url("$ORIGIN/youtubei/v1/browse?prettyPrint=false")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .header("User-Agent", USER_AGENT)
            .header("Origin", ORIGIN)
            .header("Referer", "$ORIGIN/")
            .header("X-Origin", ORIGIN)
            .header("X-Youtube-Client-Name", "67")
            .header("X-Youtube-Client-Version", CLIENT_VERSION)
            .header("Accept-Language", locale.toLanguageTag())
            .apply {
                if (cookie.isNotEmpty()) {
                    header("Cookie", cookie)
                    val sapisid = cookieValue("SAPISID") ?: cookieValue("__Secure-3PAPISID")
                    if (sapisid != null) {
                        header("Authorization", sapisidHash(sapisid))
                        header("X-Goog-AuthUser", "0")
                    }
                }
            }
            .build()

        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
            return JSONObject(text)
        }
    }

    private fun cookieValue(name: String): String? =
        cookie.split(";").map { it.trim() }.firstOrNull { it.substringBefore("=") == name }?.substringAfter("=")

    private fun sapisidHash(sapisid: String): String {
        val timestamp = System.currentTimeMillis() / 1000
        val digest = MessageDigest.getInstance("SHA-1").digest("$timestamp $sapisid $ORIGIN".toByteArray())
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${timestamp}_$hex"
    }

    private companion object {
        const val ORIGIN = "https://music.youtube.com"
        const val CLIENT_VERSION = "1.20250310.01.00"
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/130.0.0.0 Mobile Safari/537.36"
    }
}

// --- null-safe JSON helpers -------------------------------------------------

private fun JSONObject?.o(vararg keys: String): JSONObject? {
    var current: JSONObject? = this
    for (key in keys) current = current?.optJSONObject(key)
    return current
}

private fun JSONObject?.a(key: String): JSONArray? = this?.optJSONArray(key)

private fun JSONArray?.items(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

private fun JSONObject?.runsText(): String =
    a("runs").items().joinToString("") { it.optString("text") }
