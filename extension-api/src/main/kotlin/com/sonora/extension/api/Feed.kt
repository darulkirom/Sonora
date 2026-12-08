package com.sonora.extension.api

enum class MediaKind { SONG, VIDEO, ALBUM, PLAYLIST, ARTIST }

data class MediaItem(
    val id: String,
    val kind: MediaKind,
    val title: String,
    val subtitle: String = "",
    val thumbnailUrl: String? = null,
    /** Web page that plays or shows the item. Used until the in-app player exists. */
    val webUrl: String? = null,
)

/** One shelf of the home feed. A blank [title] lets the host pick a default label. */
data class FeedSection(
    val title: String,
    val items: List<MediaItem>,
)
