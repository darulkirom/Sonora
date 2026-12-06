package com.sonora.music.data

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.sonora.extension.api.API_VERSION
import com.sonora.extension.api.EXTENSION_FEATURE
import com.sonora.extension.api.EXTENSION_META_CLASS
import com.sonora.extension.api.ExtensionEnvironment
import com.sonora.extension.api.MusicExtension
import com.sonora.extension.api.SettingsStore
import dagger.hilt.android.qualifiers.ApplicationContext
import dalvik.system.PathClassLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import javax.inject.Inject
import javax.inject.Singleton

data class LoadedExtension(
    val packageName: String,
    val versionName: String,
    val extension: MusicExtension,
    val store: SettingsStore,
) {
    val id: String get() = extension.metadata.id
}

/**
 * Finds installed extension APKs (packages declaring the com.sonora.extension feature) and loads
 * their [MusicExtension] class through a PathClassLoader whose parent is the host class loader,
 * so the shared extension-api classes are the same on both sides.
 */
@Singleton
class ExtensionRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStore: DataStore<Preferences>,
    private val httpClient: OkHttpClient,
) {
    private val mutex = Mutex()

    private val _extensions = MutableStateFlow<List<LoadedExtension>>(emptyList())
    val extensions: StateFlow<List<LoadedExtension>> = _extensions.asStateFlow()

    private val _errors = MutableStateFlow<List<String>>(emptyList())
    val errors: StateFlow<List<String>> = _errors.asStateFlow()

    @Volatile
    private var loadedOnce = false

    suspend fun ensureLoaded() {
        if (!loadedOnce) refresh()
    }

    suspend fun refresh() {
        mutex.withLock {
            val result = withContext(Dispatchers.IO) { scan() }
            _extensions.value = result.first
            _errors.value = result.second
            loadedOnce = true
        }
    }

    private fun scan(): Pair<List<LoadedExtension>, List<String>> {
        val loaded = mutableListOf<LoadedExtension>()
        val errors = mutableListOf<String>()

        for (pkg in installedPackages()) {
            val declares = pkg.reqFeatures?.any { it.name == EXTENSION_FEATURE } == true
            if (!declares) continue
            try {
                val appInfo = pkg.applicationInfo ?: continue
                val className = appInfo.metaData?.getString(EXTENSION_META_CLASS)
                    ?: error("Missing meta-data $EXTENSION_META_CLASS")
                val loader = PathClassLoader(appInfo.sourceDir, appInfo.nativeLibraryDir, context.classLoader)
                val extension = loader.loadClass(className)
                    .getDeclaredConstructor()
                    .newInstance() as MusicExtension
                val metadata = extension.metadata
                require(metadata.apiVersion == API_VERSION) {
                    "API version ${metadata.apiVersion} is not supported (host: $API_VERSION)"
                }
                if (loaded.any { it.id == metadata.id }) continue

                val store = ExtensionSettingsStore(dataStore, metadata.id)
                val client = httpClient
                extension.attach(object : ExtensionEnvironment {
                    override val settings: SettingsStore = store
                    override val httpClient: OkHttpClient = client
                })
                loaded += LoadedExtension(pkg.packageName, pkg.versionName.orEmpty(), extension, store)
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to load extension ${pkg.packageName}", t)
                errors += "${pkg.packageName}: ${t.message ?: t.javaClass.simpleName}"
            }
        }
        return loaded to errors
    }

    @Suppress("DEPRECATION")
    private fun installedPackages(): List<PackageInfo> {
        val flags = PackageManager.GET_CONFIGURATIONS or PackageManager.GET_META_DATA
        val pm = context.packageManager
        return if (Build.VERSION.SDK_INT >= 33) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getInstalledPackages(flags)
        }
    }

    private companion object {
        const val TAG = "ExtensionRepository"
    }
}
