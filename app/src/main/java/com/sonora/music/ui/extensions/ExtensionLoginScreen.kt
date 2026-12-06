package com.sonora.music.ui.extensions

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonora.music.R
import com.sonora.music.ui.Screen
import kotlinx.coroutines.launch

/**
 * Generic WebView login driven by the extension's WebLogin description. When the page reaches
 * the stop URL and the required cookies exist, the cookie header is written into the extension's
 * setting (shown as an editable text field on the extension screen) and we navigate back.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ExtensionLoginScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: ExtensionDetailViewModel = hiltViewModel(),
) {
    val loaded by viewModel.extension.collectAsStateWithLifecycle()
    val current = loaded
    val login = current?.extension?.webLogin

    if (current == null || login == null) {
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

    fun tryFinish(url: String?) {
        if (finished || url == null || !stopRegex.matches(url)) return
        val cookie = CookieManager.getInstance().getCookie(login.cookieUrl).orEmpty()
        val names = cookie.split(";").map { it.substringBefore("=").trim() }.toSet()
        if (login.requiredCookies.all { it in names }) {
            finished = true
            scope.launch {
                current.store.putString(login.targetSettingKey, cookie)
                Toast.makeText(context, R.string.login_saved, Toast.LENGTH_SHORT).show()
                onDone()
            }
        }
    }

    Screen(title = login.title, onBack = onBack) { padding ->
        AndroidView(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    login.userAgent?.let { settings.userAgentString = it }

                    val cookies = CookieManager.getInstance()
                    cookies.setAcceptCookie(true)
                    cookies.setAcceptThirdPartyCookies(this, true)

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            tryFinish(url)
                        }
                    }

                    // Start from a clean session so the user can switch accounts.
                    cookies.removeAllCookies { loadUrl(login.initialUrl) }
                }
            },
            onRelease = { it.destroy() },
        )
    }
}
