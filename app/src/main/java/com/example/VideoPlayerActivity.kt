package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.ui.AppHubScreen
import com.example.ui.VideoPlayerScreen
import com.example.ui.theme.MyApplicationTheme

class VideoPlayerActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      MyApplicationTheme {
        var showHub by rememberSaveable { mutableStateOf(false) }
        if (showHub) {
          BackHandler { showHub = false }
          AppHubScreen(
            onOpenTarlaDrone = {
              startActivity(Intent(this, MainActivity::class.java))
            },
            onOpenPocketCraft = {
              startActivity(Intent(this, PocketCraftActivity::class.java))
            },
            onOpenToolbox = {
              startActivity(Intent(this, ToolboxActivity::class.java))
            },
            onOpenVideoPlayer = { showHub = false },
            onBack = { showHub = false },
          )
        } else {
          VideoPlayerScreen(
            onOpenHub = { showHub = true },
            onExitApp = { finish() },
          )
        }
      }
    }
  }
}
