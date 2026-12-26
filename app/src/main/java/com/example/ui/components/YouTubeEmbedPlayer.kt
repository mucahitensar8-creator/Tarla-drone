package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.VideoRepository

/**
 * Lightweight, lifecycle-aware official YouTube IFrame WebView player.
 * - Strictly pauses playback on ON_PAUSE (no background audio hacks).
 * - Routes external links cleanly to the native YouTube app / browser.
 * - Supports native WebView fullscreen via [onEnterFullscreen] / [onExitFullscreen].
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeEmbedPlayer(
  videoId: String,
  onEnterFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit,
  onExitFullscreen: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  val webView = remember {
    WebView(context).apply {
      layoutParams = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
      )
      setBackgroundColor(Color.BLACK)
      setLayerType(View.LAYER_TYPE_HARDWARE, null)
      isVerticalScrollBarEnabled = false
      isHorizontalScrollBarEnabled = false

      settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        mediaPlaybackRequiresUserGesture = false
        loadWithOverviewMode = true
        useWideViewPort = true
        allowFileAccess = false
        allowContentAccess = false
        cacheMode = WebSettings.LOAD_DEFAULT
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
      }

      webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(
          view: WebView?,
          request: WebResourceRequest?,
        ): Boolean {
          val uri = request?.url ?: return false
          val host = uri.host?.lowercase().orEmpty()
          val isEmbedHost = host == "www.youtube.com" ||
            host == "youtube.com" ||
            host == "www.youtube-nocookie.com" ||
            host == "accounts.google.com"
          val path = uri.path?.lowercase().orEmpty()
          if (isEmbedHost && (path.startsWith("/embed/") || path.startsWith("/api/") || path.isEmpty())) {
            return false
          }
          if (uri.scheme == "https" || uri.scheme == "http") {
            try {
              context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (_: Exception) {
            }
            return true
          }
          return true
        }
      }

      webChromeClient = object : WebChromeClient() {
        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
          if (view != null && callback != null) {
            onEnterFullscreen(view, callback)
          }
        }

        override fun onHideCustomView() {
          onExitFullscreen()
        }
      }
    }
  }

  LaunchedEffect(videoId) {
    val html = VideoRepository.buildEmbedHtml(videoId)
    webView.loadDataWithBaseURL(
      "https://www.youtube.com",
      html,
      "text/html",
      "UTF-8",
      null,
    )
  }

  DisposableEffect(lifecycleOwner, webView) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> {
          webView.evaluateJavascript(
            "var f=document.getElementById('ytplayer');if(f&&f.contentWindow){f.contentWindow.postMessage('{\"event\":\"command\",\"func\":\"pauseVideo\",\"args\":\"\"}','*');}",
            null,
          )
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
      (webView.parent as? ViewGroup)?.removeView(webView)
      webView.stopLoading()
      webView.loadUrl("about:blank")
      webView.destroy()
    }
  }

  AndroidView(
    factory = { webView },
    modifier = modifier,
  )
}
