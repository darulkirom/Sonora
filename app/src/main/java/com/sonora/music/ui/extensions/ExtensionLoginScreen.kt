package com.sonora.music.ui.extensions

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.sonora.music.R
import com.sonora.music.data.LoadedExtension
import com.sonora.music.ui.Screen
import com.sonora.music.ui.components.CtaSize
import com.sonora.music.ui.components.SonoraButton
import com.sonora.music.ui.components.SonoraCircularProgress
import kotlinx.coroutines.launch

/**
 * Generic WebView login driven by the extension's WebLogin description. When the page reaches
 * the stop URL and the required cookies exist, the cookie header is written into the extension's
 * setting (shown as an editable text field on the extension screen) and we navigate back.
 * A manual "save cookie now" button covers pages that never hit the stop URL.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ExtensionLoginScreen(
    extension: LoadedExtension?,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val login = extension?.extension?.webLogin

    if (extension == null || login == null) {
        Screen(title = stringResource(R.string.ext_account), onBack = onBack) { padding ->
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.ext_not_found))
            }
        }
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stopRegex = remember(login) { Regex(login.stopUrlRegex) }
    var finished by remember { mutableStateOf(false) }
    var pageLoading by remember { mutableStateOf(true) }

    fun trySave(manual: Boolean) {
        if (finished) return
        val cookie = CookieManager.getInstance().getCookie(login.cookieUrl).orEmpty()
        val names = cookie.split(";").map { it.substringBefore("=").trim() }.toSet()
        if (login.requiredCookies.all { it in names }) {
            finished = true
            scope.launch {
                extension.store.putString(login.targetSettingKey, cookie)
                Toast.makeText(context, R.string.login_saved, Toast.LENGTH_SHORT).show()
                onDone()
            }
        } else if (manual) {
            Toast.makeText(context, R.string.login_cookie_incomplete, Toast.LENGTH_LONG).show()
        }
    }

    Screen(
        title = login.title,
        onBack = onBack,
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.login_bar_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SonoraButton(
                        text = stringResource(R.string.login_save_now),
                        onClick = { trySave(manual = true) },
                        size = CtaSize.Medium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        login.userAgent?.let { settings.userAgentString = it }

                        val cookies = CookieManager.getInstance()
                        cookies.setAcceptCookie(true)
                        cookies.setAcceptThirdPartyCookies(this, true)

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                pageLoading = true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                pageLoading = false
                                if (url != null && stopRegex.matches(url)) trySave(manual = false)
                            }
                        }

                        // Start from a clean session so the user can switch accounts.
                        cookies.removeAllCookies { loadUrl(login.initialUrl) }
                    }
                },
                onRelease = { it.destroy() },
            )
            if (pageLoading) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 16.dp),
                ) {
                    // Follows the progress style picked in Settings (wavy or flat).
                    SonoraCircularProgress(Modifier.padding(10.dp).size(40.dp))
                }
            }
        }
    }
}
