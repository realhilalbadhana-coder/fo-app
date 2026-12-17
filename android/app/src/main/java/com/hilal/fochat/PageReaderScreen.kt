package com.hilal.fochat

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * A real browser on his own connection. He can tap a captcha or sign in, then hand the page
 * to the Task, which reads what is actually on screen. This is the route for portals that
 * refuse a server.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun PageReader(
    startUrl: String,
    onClose: () -> Unit,
    onHandOver: (url: String, text: String) -> Unit,
) {
    var address by remember { mutableStateOf(startUrl) }
    var typed by remember { mutableStateOf(startUrl) }
    var current by remember { mutableStateOf(startUrl) }
    var loading by remember { mutableStateOf(true) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var reading by remember { mutableStateOf(false) }
    BackHandler {
        val view = webView
        if (view != null && view.canGoBack()) view.goBack() else onClose()
    }
    PageReaderFrame(
        typed = typed,
        onTypedChange = { typed = it },
        onClose = onClose,
        onGo = {
            val target = normaliseAddress(typed)
            typed = target
            address = target
            webView?.loadUrl(target)
        },
        loading = loading,
        reading = reading,
        onHandOver = {
            if (!reading) {
                reading = true
                val view = webView
                if (view == null) {
                    reading = false
                } else {
                    view.evaluateJavascript(
                        "(function(){var t=document.body?document.body.innerText:'';return t.slice(0,12000);})()",
                    ) { raw ->
                        reading = false
                        val text = unquoteJs(raw)
                        onHandOver(current, text)
                    }
                }
            }
        },
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.userAgentString = settings.userAgentString + " AsterionApp/1.0"
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            loading = true
                            url?.let { current = it; address = it; typed = it }
                        }
                        override fun onPageFinished(view: WebView?, url: String?) {
                            loading = false
                            url?.let { current = it; address = it; typed = it }
                        }
                    }
                    loadUrl(address)
                    webView = this
                }
            },
            update = { view -> webView = view },
        )
    }
}

/**
 * The reader's frame, split from the WebView so it can be rendered without a live browser.
 * Address bar, reload and the hand-over button are the whole of what he touches.
 */
@Composable
internal fun PageReaderFrame(
    typed: String,
    onTypedChange: (String) -> Unit,
    onClose: () -> Unit,
    onGo: () -> Unit,
    loading: Boolean,
    reading: Boolean,
    onHandOver: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Light.page).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButtonTint(AIcons.back, "Close the page", onClick = onClose)
            Box(Modifier.weight(1f).padding(start = 4.dp)) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Light.tile).padding(horizontal = 12.dp, vertical = 10.dp)) {
                    if (typed.isEmpty()) Text("Type a web address", color = Light.textSecondary, fontSize = 14.sp)
                    BasicTextField(
                        value = typed,
                        onValueChange = onTypedChange,
                        singleLine = true,
                        textStyle = TextStyle(color = Light.ink, fontSize = 14.sp),
                        cursorBrush = SolidColor(Light.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Box(Modifier.padding(start = 6.dp)) {
                IconButtonTint(AIcons.search, "Go to this address", onClick = onGo)
            }
        }
        if (loading) {
            Text("Opening\u2026", color = Light.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, bottom = 6.dp))
        }
        Box(Modifier.weight(1f)) { content() }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.weight(1f).height(48.dp).clip(CircleShape)
                    .background(if (reading) Light.accent.copy(alpha = 0.5f) else Light.accent)
                    .pressable { onHandOver() },
                contentAlignment = Alignment.Center,
            ) {
                Text(if (reading) "Reading the page\u2026" else "Use this page", color = Light.white, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

/** "example.com" becomes a real URL; anything without a scheme is treated as a site. */
internal fun normaliseAddress(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return "https://www.google.com"
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
    return "https://" + trimmed
}

/** The value comes back as a JavaScript string literal, so the quotes and escapes are undone. */
internal fun unquoteJs(raw: String?): String {
    if (raw.isNullOrBlank() || raw == "null") return ""
    val body = if (raw.length >= 2 && raw.startsWith("\"") && raw.endsWith("\"")) raw.substring(1, raw.length - 1) else raw
    return body
        .replace("\\n", "\n").replace("\\t", " ").replace("\\\"", "\"")
        .replace("\\/", "/").replace("\\\\", "\\")
        .replace("\\u003C", "<").replace("\\u003E", ">")
        .trim()
}
