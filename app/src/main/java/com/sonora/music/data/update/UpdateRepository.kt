package com.sonora.music.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-app updater backed by GitHub Releases. CI publishes a release tagged v0.1.<build number> with
 * the signed APK on every push to main; the same build number is the app's versionCode, so a newer
 * tag means a newer build. All builds share the AOSP testkey signature, so Android installs the
 * download as an update over the current app.
 */
@Singleton
class UpdateRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val client: OkHttpClient,
) {
    data class Release(
        val tag: String,
        val number: Long,
        val notes: String,
        val apkUrl: String,
        val apkSize: Long,
    )

    val currentVersionCode: Long get() = packageInfo().longVersionCode
    val currentVersionName: String get() = packageInfo().versionName.orEmpty()

    @Suppress("DEPRECATION")
    private fun packageInfo(): PackageInfo =
        if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }

    /** Latest published release, or null when it has no installable app APK. */
    suspend fun fetchLatest(): Release? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(LATEST_URL)
            .header("Accept", "application/vnd.github+json")
            .build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "GitHub responded with ${response.code}" }
            parse(JSONObject(response.body?.string().orEmpty()))
        }
    }

    private fun parse(json: JSONObject): Release? {
        val tag = json.optString("tag_name")
        val number = tag.substringAfterLast('.').filter(Char::isDigit).toLongOrNull() ?: return null
        val assets = json.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.getJSONObject(i)
            val name = asset.optString("name")
            // The release also carries the YouTube Music extension APK; this updater is for the app.
            if (name.endsWith(".apk") && !name.contains("ytmusic")) {
                return Release(
                    tag = tag,
                    number = number,
                    notes = json.optString("body").trim(),
                    apkUrl = asset.getString("browser_download_url"),
                    apkSize = asset.optLong("size"),
                )
            }
        }
        return null
    }

    suspend fun download(release: Release, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val target = File(dir, "Sonora-${release.tag}.apk")

        client.newCall(Request.Builder().url(release.apkUrl).build()).execute().use { response ->
            check(response.isSuccessful) { "Download failed with ${response.code}" }
            val body = checkNotNull(response.body) { "Empty download" }
            val total = body.contentLength().takeIf { it > 0 } ?: release.apkSize
            body.byteStream().use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var done = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                        if (total > 0) onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
        }
        target
    }

    /**
     * Opens the system installer for [file]. Returns false when Android first needs the user to
     * allow installs from Sonora; the settings page for that is opened instead.
     */
    fun install(file: File): Boolean {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(intent)
        return true
    }

    private companion object {
        const val LATEST_URL = "https://api.github.com/repos/darulkirom/Sonora/releases/latest"
    }
}
