package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import java.net.URLEncoder
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.CinemaBg
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinemaSurface
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SageMuted

class YouTubeWebController {
  internal var webView: WebView? = null

  private val trHeaders = mapOf("Accept-Language" to "tr-TR,tr;q=0.9,en;q=0.8")

  fun canGoBack(): Boolean = webView?.canGoBack() == true

  fun goBack() {
    webView?.goBack()
  }

  fun goHome() {
    webView?.loadUrl(HOME_URL, trHeaders)
  }

  fun loadSearch(query: String) {
    val encoded = URLEncoder.encode(query.trim(), "UTF-8")
    webView?.loadUrl("https://m.youtube.com/results?search_query=$encoded&hl=tr&gl=TR", trHeaders)
  }

  fun loadVideo(videoId: String) {
    webView?.loadUrl("https://m.youtube.com/watch?v=$videoId&hl=tr&gl=TR", trHeaders)
  }

  fun loadUrl(url: String) {
    webView?.loadUrl(url, trHeaders)
  }

  fun reload() {
    webView?.reload()
  }

  fun currentUrl(): String = webView?.url ?: HOME_URL

  companion object {
    // Loads live Turkish video feed immediately instead of the empty logged-out "Try searching" page
    const val HOME_URL = "https://m.youtube.com/results?search_query=t%C3%BCrkiye+pop%C3%BCler+videolar&hl=tr&gl=TR"
  }
}

/**
 * Hardware-accelerated live YouTube mobile web player (home feed, search, Shorts, playback).
 * - Pauses HTML5 videos cleanly on ON_PAUSE (no background audio hacks).
 * - Handles fullscreen custom views and real browser back history.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeWebFeedView(
  controller: YouTubeWebController,
  onEnterFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit,
  onExitFullscreen: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var loadProgress by remember { mutableIntStateOf(0) }
  var hasError by remember { mutableStateOf(false) }

  val allowedHosts = remember {
    setOf(
      "m.youtube.com",
      "www.youtube.com",
      "youtube.com",
      "youtu.be",
      "consent.youtube.com",
      "consent.google.com",
      "accounts.google.com",
      "myaccount.google.com",
    )
  }

  val webView = remember {
    WebView(context).apply {
      layoutParams = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
      )
      setBackgroundColor(Color.parseColor("#0F0F0F"))
      setLayerType(View.LAYER_TYPE_HARDWARE, null)
      isFocusable = true
      isFocusableInTouchMode = true
      requestFocus(View.FOCUS_DOWN)

      val self = this
      CookieManager.getInstance().apply {
        setAcceptCookie(true)
        setAcceptThirdPartyCookies(self, true)
      }

      settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        mediaPlaybackRequiresUserGesture = false
        loadWithOverviewMode = false
        useWideViewPort = true
        textZoom = 100
        allowFileAccess = false
        allowContentAccess = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        cacheMode = WebSettings.LOAD_DEFAULT
      }

      webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(
          view: WebView?,
          request: WebResourceRequest?,
        ): Boolean {
          val uri = request?.url ?: return false
          val scheme = uri.scheme?.lowercase().orEmpty()
          if (scheme == "https" || scheme == "http") {
            val host = uri.host?.lowercase().orEmpty()
            if (host in allowedHosts || host.endsWith(".youtube.com")) {
              return false
            }
            return try {
              context.startActivity(Intent(Intent.ACTION_VIEW, uri))
              true
            } catch (_: Exception) {
              true
            }
          }
          // Handle intent:// or custom schemes safely without ERR_UNKNOWN_URL_SCHEME
          if (scheme == "intent" || scheme == "vnd.youtube") {
            return try {
              val parsed = if (scheme == "intent") {
                Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
              } else {
                Intent(Intent.ACTION_VIEW, Uri.parse(uri.toString()))
              }
              context.startActivity(parsed)
              true
            } catch (_: Exception) {
              true
            }
          }
          return true
        }

        override fun onPageFinished(view: WebView?, url: String?) {
          super.onPageFinished(view, url)
          loadProgress = 100
        }

        override fun onReceivedError(
          view: WebView?,
          request: WebResourceRequest?,
          error: WebResourceError?,
        ) {
          if (request?.isForMainFrame == true) {
            hasError = true
          }
        }
      }

      webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
          loadProgress = newProgress
          if (newProgress in 1..99) hasError = false
        }

        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
          if (view != null && callback != null) {
            onEnterFullscreen(view, callback)
          }
        }

        override fun onHideCustomView() {
          onExitFullscreen()
        }
      }

      controller.webView = this
      loadUrl(YouTubeWebController.HOME_URL, mapOf("Accept-Language" to "tr-TR,tr;q=0.9,en;q=0.8"))
    }
  }

  DisposableEffect(lifecycleOwner, webView) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> {
          webView.evaluateJavascript("document.querySelectorAll('video').forEach(function(v){v.pause();});", null)
          CookieManager.getInstance().flush()
          webView.onPause()
        }
        Lifecycle.Event.ON_RESUME -> {
          webView.onResume()
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      controller.webView = null
      (webView.parent as? ViewGroup)?.removeView(webView)
      webView.stopLoading()
      webView.loadUrl("about:blank")
      webView.destroy()
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    AndroidView(
      factory = { webView },
      modifier = Modifier.fillMaxSize(),
    )

    if (loadProgress in 1..99) {
      LinearProgressIndicator(
        progress = { loadProgress / 100f },
        color = CinemaRed,
        trackColor = CinemaBg,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .fillMaxWidth()
          .height(3.dp),
      )
    }

    if (hasError) {
      Surface(
        color = CinemaSurface,
        modifier = Modifier.fillMaxSize(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
          Text(
            text = stringResource(R.string.video_feed_offline),
            style = MaterialTheme.typography.bodyLarge,
            color = ParchmentText,
            textAlign = TextAlign.Center,
          )
          Text(
            text = YouTubeWebController.HOME_URL,
            style = MaterialTheme.typography.labelSmall,
            color = SageMuted,
          )
          Button(
            onClick = {
              hasError = false
              webView.loadUrl(YouTubeWebController.HOME_URL)
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CinemaRed),
          ) {
            Text(text = stringResource(R.string.video_retry))
          }
        }
      }
    }
  }
}
