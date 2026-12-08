package com.sonora.music.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

private val imageClient by lazy { OkHttpClient() }

/** Small in-memory cache, sized in bytes. */
private object ImageCache : LruCache<String, ImageBitmap>(24 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
}

private fun download(url: String): ImageBitmap? {
    val request = Request.Builder().url(url).build()
    return imageClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) null
        else response.body?.byteStream()?.let { BitmapFactory.decodeStream(it)?.asImageBitmap() }
    }
}

/** Loads [url] with OkHttp and shows it cropped to fill; a tonal block stands in while loading or on failure. */
@Composable
fun RemoteImage(
    url: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = url?.let { ImageCache.get(it) }, url) {
        if (url == null) {
            value = null
            return@produceState
        }
        ImageCache.get(url)?.let {
            value = it
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) { runCatching { download(url) }.getOrNull() }
        if (loaded != null) ImageCache.put(url, loaded)
        value = loaded
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest))
    }
}
