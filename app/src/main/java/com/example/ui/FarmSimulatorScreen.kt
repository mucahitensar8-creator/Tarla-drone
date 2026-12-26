package com.example.ui

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.SimulatorExporter
import com.example.ui.components.BottomControlDock
import com.example.ui.components.ExportBottomSheet
import com.example.ui.components.TopTelemetryHud
import com.example.ui.theme.SkyBackdrop
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SkyMid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FarmSimulatorScreen(
  onSwitchToPocketCraft: () -> Unit,
  onOpenHub: () -> Unit,
  viewModel: SimulatorViewModel = viewModel(),
) {
  BackHandler(onBack = onOpenHub)
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val webView = remember {
    WebView(context).apply {
      setBackgroundColor(android.graphics.Color.TRANSPARENT)
      setLayerType(View.LAYER_TYPE_HARDWARE, null)
      overScrollMode = View.OVER_SCROLL_NEVER
      isVerticalScrollBarEnabled = false
      isHorizontalScrollBarEnabled = false
      settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        allowFileAccess = true
        loadWithOverviewMode = true
        useWideViewPort = true
        cacheMode = WebSettings.LOAD_DEFAULT
      }
      webChromeClient = WebChromeClient()
      webViewClient = WebViewClient()
    }
  }

  DisposableEffect(webView) {
    val bridge = object {
      @JavascriptInterface
      fun onState(json: String) {
        webView.post {
          viewModel.updateFromWebBridge(json)
        }
      }
    }
    webView.addJavascriptInterface(bridge, "AndroidBridge")
    webView.loadUrl("file:///android_asset/${SimulatorExporter.ASSET_FILE_NAME}?host=android")
    onDispose {
      webView.removeJavascriptInterface("AndroidBridge")
      webView.destroy()
    }
  }

  val saveDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/html"),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val result = withContext(Dispatchers.IO) { SimulatorExporter.writeHtmlToUri(context, uri) }
        val msg = if (result.isSuccess) {
          context.getString(R.string.msg_saved_downloads)
        } else {
          context.getString(R.string.msg_save_error)
        }
        snackbarHostState.showSnackbar(msg)
      }
    }
  }

  fun runJs(command: String) {
    webView.evaluateJavascript("window.TarlaSim && window.TarlaSim.$command;", null)
  }

  Scaffold(
    containerColor = SkyBackdrop,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
          .navigationBarsPadding()
          .padding(bottom = 132.dp),
      )
    },
  ) { _ ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(SkyBackdrop, SkyMid, SkyHorizon),
          ),
        ),
    ) {
      // Full-bleed interactive 3D WebGL scene
      AndroidView(
        factory = { webView },
        modifier = Modifier.fillMaxSize(),
      )

      // Top native Material 3 HUD
      TopTelemetryHud(
        state = uiState,
        onResetCamera = { runJs("resetCamera()") },
        onOpenExport = { viewModel.setExportSheetVisible(true) },
        onToggleHint = { viewModel.toggleHintBanner() },
        onSwitchToPocketCraft = onSwitchToPocketCraft,
        onOpenHub = onOpenHub,
        onCyclePerf = {
          val next = viewModel.cyclePerfProfile()
          runJs("setPerf('${next.webModeKey}')")
        },
        modifier = Modifier
          .align(Alignment.TopCenter)
          .statusBarsPadding()
          .padding(horizontal = 12.dp, vertical = 10.dp),
      )

      // Bottom native Material 3 control dock & log bar
      BottomControlDock(
        state = uiState,
        onToggleRun = { runJs("toggle()") },
        onStep = { runJs("step()") },
        onReset = { runJs("reset()") },
        onCycleSpeed = {
          val nextSpeed = (uiState.speed % 3) + 1
          runJs("setSpeed($nextSpeed)")
        },
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(horizontal = 12.dp, vertical = 12.dp),
      )
    }
  }

  if (uiState.showExportSheet) {
    ExportBottomSheet(
      onDismiss = { viewModel.setExportSheetVisible(false) },
      onSaveToDownloads = {
        viewModel.setExportSheetVisible(false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          scope.launch {
            val result = withContext(Dispatchers.IO) { SimulatorExporter.saveToDownloadsApi29Plus(context) }
            val msg = if (result.isSuccess) {
              context.getString(R.string.msg_saved_downloads)
            } else {
              context.getString(R.string.msg_save_error)
            }
            snackbarHostState.showSnackbar(msg)
          }
        } else {
          saveDocumentLauncher.launch(SimulatorExporter.ASSET_FILE_NAME)
        }
      },
      onCopyPythonScript = {
        viewModel.setExportSheetVisible(false)
        scope.launch {
          val script = withContext(Dispatchers.IO) { SimulatorExporter.buildPydroidScript(context) }
          val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
          clipboard.setPrimaryClip(ClipData.newPlainText("tarla_pydroid_script", script))
          snackbarHostState.showSnackbar(context.getString(R.string.msg_copied_python))
        }
      },
      onShareHtml = {
        viewModel.setExportSheetVisible(false)
        val shareIntent = SimulatorExporter.buildShareIntent(context)
        context.startActivity(Intent.createChooser(shareIntent, SimulatorExporter.ASSET_FILE_NAME))
      },
    )
  }
}
