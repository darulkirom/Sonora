package com.sonora.music.ui.home

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sonora.music.R
import com.sonora.music.ui.Screen

@Composable
fun SearchScreen() = PlaceholderScreen(R.string.nav_search, R.string.search_soon)

@Composable
fun LibraryScreen() = PlaceholderScreen(R.string.nav_library, R.string.library_soon)

@Composable
private fun PlaceholderScreen(@StringRes title: Int, @StringRes body: Int) {
    Screen(title = stringResource(title)) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
