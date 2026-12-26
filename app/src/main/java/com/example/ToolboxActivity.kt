package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.ui.AppHubScreen
import com.example.ui.ToolboxScreen
import com.example.ui.theme.MyApplicationTheme

class ToolboxActivity : ComponentActivity() {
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
          AppHubScreen(
            onOpenTarlaDrone = { startActivity(Intent(this, MainActivity::class.java)) },
            onOpenPocketCraft = { startActivity(Intent(this, PocketCraftActivity::class.java)) },
            onOpenToolbox = { showHub = false },
            onOpenVideoPlayer = { startActivity(Intent(this, VideoPlayerActivity::class.java)) },
          )
        } else {
          ToolboxScreen(
            onOpenHub = { showHub = true },
          )
        }
      }
    }
  }
}
