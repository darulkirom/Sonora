package com.sonora.music.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private const val LATEST_RELEASE_URL = "https://api.github.com/repos/darulkirom/Sonora/releases/latest"
private const val APP_ASSET = "Sonora-app.apk"
private const val EXTENSION_ASSET_PREFIX = "Sonora-extension-"
private const val EXTENSION_PACKAGE_PREFIX = "com.sonora.ext."

data class ReleaseAsset(val name: String, val url: String, val size: Long)

/** [assets] only holds what must be installed; empty means everything is current. Extensions come first, the app last. */
data class UpdateInfo(val build: Int, val assets: List<ReleaseAsset>)

/**
 * Checks the latest GitHub release of Sonora (tag `build-N`, N = CI run number = versionCode),
 * downloads the APKs and hands them to the system installer. All APKs are signed with the same
 * testkey, so Android accepts them as updates.
 */
@Singleton
class UpdateRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val client: OkHttpClient,
) {

    val currentVersionLabel: String
        get() = "${versionName(context.packageName)} (build ${versionCode(context.packageName) ?: 0})"

    suspend fun check(): UpdateInfo = withContext(Dispatchers.IO) { fetchLatest() }

    private fun fetchLatest(): UpdateInfo {
        val request = Request.Builder()
            .url(LATEST_RELEASE_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Sonora-Updater")
            .build()
        val json = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            JSONObject(response.body?.string().orEmpty())
        }

        val build = json.optString("tag_name").takeLastWhile { it.isDigit() }.toIntOrNull()
            ?: throw IOException("Unrecognized release tag")
        val appBuild = versionCode(context.packageName) ?: 0L

        val needed = mutableListOf<ReleaseAsset>()
        var appAsset: ReleaseAsset? = null
        val assets = json.optJSONArray("assets")
        for (i in 0 until (assets?.length() ?: 0)) {
            val a = assets?.optJSONObject(i) ?: continue
            val asset = ReleaseAsset(
                name = a.optString("name"),
                url = a.optString("browser_download_url"),
                size = a.optLong("size"),
            )
            when {
                asset.name == APP_ASSET -> if (build > appBuild) appAsset = asset
                asset.name.startsWith(EXTENSION_ASSET_PREFIX) && asset.name.endsWith(".apk") -> {
                    val id = asset.name.removePrefix(EXTENSION_ASSET_PREFIX).removeSuffix(".apk")
                    // Only update extensions that are already installed.
                    val installed = versionCode(EXTENSION_PACKAGE_PREFIX + id)
                    if (installed != null && build > installed) needed += asset
                }
            }
        }
        appAsset?.let { needed += it }
        return UpdateInfo(build, needed)
    }

    suspend fun download(asset: ReleaseAsset, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val file = File(dir, asset.name)
        val request = Request.Builder().url(asset.url).header("User-Agent", "Sonora-Updater").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body ?: throw IOException("Empty response")
            val total = body.contentLength().takeIf { it > 0 } ?: asset.size
            body.byteStream().use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                        if (total > 0) onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
        }
        file
    }

    fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Opens the "install unknown apps" screen for Sonora. */
    fun openInstallPermissionSettings() {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /** Streams [file] into a PackageInstaller session. The result arrives through [InstallEvents]. */
    fun commitInstall(file: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            file.inputStream().use { input ->
                session.openWrite("apk", 0, file.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            val intent = Intent(context, InstallReceiver::class.java).setPackage(context.packageName)
            val pending = PendingIntent.getBroadcast(
                context,
                sessionId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            session.commit(pending.intentSender)
        }
    }

    @Suppress("DEPRECATION")
    private fun packageInfo(packageName: String) = try {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            pm.getPackageInfo(packageName, 0)
        }
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    private fun versionCode(packageName: String): Long? = packageInfo(packageName)?.longVersionCode

    private fun versionName(packageName: String): String = packageInfo(packageName)?.versionName.orEmpty()
}
