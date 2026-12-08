package com.sonora.ext.ytmusic

import com.sonora.extension.api.ExtensionEnvironment
import com.sonora.extension.api.ExtensionMetadata
import com.sonora.extension.api.FeedSection
import com.sonora.extension.api.MusicExtension
import com.sonora.extension.api.Setting
import com.sonora.extension.api.WebLogin
import kotlinx.coroutines.runBlocking

class YoutubeMusicExtension : MusicExtension {

    override val metadata = ExtensionMetadata(
        id = "youtube-music",
        name = "YouTube Music",
        version = "0.2.0",
        description = "Browse and play music from YouTube Music. Sign in with the WebView or paste your cookie manually.",
        author = "Sonora",
    )

    override val settings: List<Setting> = listOf(
        Setting.Text(
            key = COOKIE_KEY,
            title = "Cookie",
            summary = "Filled automatically after WebView login. You can edit it at any time.",
            multiline = true,
        ),
    )

    override val webLogin: WebLogin? = WebLogin(
        title = "YouTube Music login",
        initialUrl = LOGIN_URL,
        stopUrlRegex = "https://music[.]youtube[.]com/.*",
        cookieUrl = "https://music.youtube.com",
        requiredCookies = listOf("SAPISID"),
        targetSettingKey = COOKIE_KEY,
        userAgent = USER_AGENT,
    )

    private var environment: ExtensionEnvironment? = null

    override fun attach(env: ExtensionEnvironment) {
        environment = env
    }

    override fun getHome(): List<FeedSection> {
        val env = environment ?: error("Extension is not attached")
        val cookie = runBlocking { env.settings.getString(COOKIE_KEY) }
        return InnerTube(env.httpClient, cookie).home()
    }

    companion object {
        const val COOKIE_KEY = "cookie"

        private const val LOGIN_URL =
            "https://accounts.google.com/ServiceLogin?ltmpl=music&service=youtube&passive=true" +
                "&continue=https%3A%2F%2Fwww.youtube.com%2Fsignin%3Faction_handle_signin%3Dtrue" +
                "%26next%3Dhttps%253A%252F%252Fmusic.youtube.com%252F"

        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/130.0.0.0 Mobile Safari/537.36"
    }
}
