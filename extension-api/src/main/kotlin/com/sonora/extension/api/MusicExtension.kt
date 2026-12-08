package com.sonora.extension.api

import kotlinx.coroutines.flow.Flow
import okhttp3.OkHttpClient

/** Bump when the extension contract changes in an incompatible way. */
const val API_VERSION = 1

/** Feature name an extension APK declares with <uses-feature> so the host can discover it. */
const val EXTENSION_FEATURE = "com.sonora.extension"

/** <meta-data> key holding the fully qualified [MusicExtension] class name. */
const val EXTENSION_META_CLASS = "com.sonora.extension.class"

data class ExtensionMetadata(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val author: String,
    val apiVersion: Int = API_VERSION,
)

/** A user-editable setting. The host renders it and persists the value per extension. */
sealed interface Setting {
    val key: String
    val title: String
    val summary: String?

    data class Text(
        override val key: String,
        override val title: String,
        override val summary: String? = null,
        val default: String = "",
        val multiline: Boolean = false,
    ) : Setting

    data class Switch(
        override val key: String,
        override val title: String,
        override val summary: String? = null,
        val default: Boolean = false,
    ) : Setting

    /** [options] maps stored value -> label. */
    data class Choice(
        override val key: String,
        override val title: String,
        override val summary: String? = null,
        val options: Map<String, String>,
        val default: String,
    ) : Setting
}

/**
 * Describes a WebView login. The host opens [initialUrl]; once the page URL matches
 * [stopUrlRegex] and every cookie in [requiredCookies] exists for [cookieUrl], the cookie
 * header is saved into the setting [targetSettingKey] (which the user can still edit).
 */
data class WebLogin(
    val title: String,
    val initialUrl: String,
    val stopUrlRegex: String,
    val cookieUrl: String,
    val requiredCookies: List<String> = emptyList(),
    val targetSettingKey: String,
    val userAgent: String? = null,
)

interface SettingsStore {
    fun observeString(key: String): Flow<String?>
    suspend fun getString(key: String): String?
    suspend fun putString(key: String, value: String?)
    suspend fun getBoolean(key: String): Boolean?
    suspend fun putBoolean(key: String, value: Boolean)
}

interface ExtensionEnvironment {
    val settings: SettingsStore
    val httpClient: OkHttpClient
}

interface MusicExtension {
    val metadata: ExtensionMetadata
    val settings: List<Setting> get() = emptyList()
    val webLogin: WebLogin? get() = null

    /** Called once after the host loaded the extension. */
    fun attach(env: ExtensionEnvironment)

    /**
     * Home feed for the host's Home tab. Called on a background thread, so it may block.
     * Throw an exception with a readable message when loading fails.
     */
    fun getHome(): List<FeedSection> = emptyList()
}
