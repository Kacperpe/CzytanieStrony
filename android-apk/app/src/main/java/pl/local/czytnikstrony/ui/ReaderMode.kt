@file:OptIn(ExperimentalMaterial3Api::class)

package pl.local.czytnikstrony

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/** Tryb czytania: artykuł bez reklam, z własną czcionką i motywem. */
@Composable
fun ReaderModeScreen(state: AppState, articleId: String) {
    val article = state.library.get(articleId)
    val ctx = state.activity
    val prefs = remember { ctx.getSharedPreferences("reader_mode", Context.MODE_PRIVATE) }
    var zoom by remember { mutableIntStateOf(prefs.getInt("zoom", 100)) }
    var theme by remember { mutableStateOf(prefs.getString("theme", "auto") ?: "auto") }
    var themeMenu by remember { mutableStateOf(false) }
    val colors = ReaderPage.colors(theme, isSystemInDarkTheme())
    val background = Color(android.graphics.Color.parseColor(colors[0]))
    val foreground = Color(android.graphics.Color.parseColor(colors[1]))

    fun changeZoom(by: Int) {
        zoom = (zoom + by).coerceIn(70, 200)
        prefs.edit().putInt("zoom", zoom).apply()
    }

    Surface(Modifier.fillMaxSize(), color = background, contentColor = foreground) {
        Column(Modifier.statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { state.readerModeId = null }) { Icon(Icons.Rounded.Close, "Zamknij") }
                Text("Tryb czytania", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = { changeZoom(-10) }) { Icon(Icons.Rounded.TextDecrease, "Mniejszy tekst") }
                IconButton(onClick = { changeZoom(10) }) { Icon(Icons.Rounded.TextIncrease, "Większy tekst") }
                Box {
                    IconButton(onClick = { themeMenu = true }) { Icon(Icons.Rounded.Palette, "Motyw") }
                    DropdownMenu(expanded = themeMenu, onDismissRequest = { themeMenu = false }) {
                        for (t in ReaderPage.THEMES) DropdownMenuItem(
                            text = { Text(ReaderPage.themeLabel(t)) },
                            leadingIcon = { RadioButton(selected = t == theme, onClick = null) },
                            onClick = { themeMenu = false; theme = t; prefs.edit().putString("theme", t).apply() }
                        )
                    }
                }
                if (article != null && article.url.isNotEmpty()) {
                    IconButton(onClick = { state.openInBrowser(article.url) }) {
                        Icon(Icons.Rounded.OpenInBrowser, "Otwórz w przeglądarce")
                    }
                }
                if (article != null) {
                    IconButton(onClick = { state.readerModeId = null; state.openArticle(article) }) {
                        Icon(Icons.Rounded.Headphones, "Czytaj na głos")
                    }
                }
            }
            if (article != null) key(articleId, colors[0]) {
                val page = remember {
                    val title = article.title
                    val body = state.library.html(articleId)
                        ?: ReaderPage.fromText(title, state.library.text(articleId) ?: "")
                    ReaderPage.build(title, article.domain(), body, colors)
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { c ->
                        WebView(c).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            setBackgroundColor(android.graphics.Color.parseColor(colors[0]))
                            settings.javaScriptEnabled = false
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                    state.openInBrowser(request.url.toString())
                                    return true
                                }

                                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
                                    if (AdBlock.blocked(request.url.host)) AdBlock.emptyResponse() else null
                            }
                            loadDataWithBaseURL(article.url.ifEmpty { null }, page, "text/html", "utf-8", null)
                        }
                    },
                    update = { it.settings.textZoom = zoom },
                    onRelease = { it.destroy() }
                )
            }
        }
    }
}

/** Otwiera adres http(s) w przeglądarce telefonu. */
fun AppState.openInBrowser(url: String) {
    if (!url.startsWith("http://") && !url.startsWith("https://")) return
    try { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    catch (e: Exception) { message = "Brak przeglądarki w telefonie" }
}
