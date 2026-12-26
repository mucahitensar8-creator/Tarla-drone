package com.example.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import com.example.VideoPlayerActivity
import com.example.data.SavedVideo
import com.example.data.VideoRepository
import com.example.ui.components.SamsungNavBar
import com.example.ui.components.YouTubeEmbedPlayer
import com.example.ui.components.YouTubeWebController
import com.example.ui.components.YouTubeWebFeedView
import com.example.ui.components.shouldShowInAppNavBar
import com.example.ui.theme.CinemaBg
import com.example.ui.theme.CinemaBorder
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinemaSurface
import com.example.ui.theme.CinemaSurfaceAlt
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SageMuted
import com.example.ui.theme.WheatGold
import kotlinx.coroutines.launch

private enum class PlayerMode {
  LIVE_FEED,
  LITE_IFRAME,
}

private enum class VideoTab {
  HISTORY,
  FAVORITES,
}

private data class FeedChip(
  val labelRes: Int,
  val query: String,
)

private val FEED_CHIPS = listOf(
  FeedChip(R.string.video_chip_home, "türkiye popüler videolar"),
  FeedChip(R.string.video_chip_music, "türkçe müzik hit 2026"),
  FeedChip(R.string.video_chip_live, "canlı yayın haber müzik"),
  FeedChip(R.string.video_chip_podcast, "türkçe podcast sohbet"),
  FeedChip(R.string.video_chip_gaming, "oyun videoları türkçe"),
  FeedChip(R.string.video_chip_sports, "spor özetleri goller"),
  FeedChip(R.string.video_chip_news, "gündem haberler türkiye"),
  FeedChip(R.string.video_chip_science, "bilim teknoloji belgesel"),
  FeedChip(R.string.video_chip_comedy, "komik videolar eğlence"),
)

private val FeedDarkBg = Color(0xFF0F0F0F)
private val FeedChipInactive = Color(0xFF272727)

@Composable
fun VideoPlayerScreen(
  onOpenHub: () -> Unit,
  onExitApp: () -> Unit,
) {
  val context = LocalContext.current
  val keyboard = LocalSoftwareKeyboardController.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  var playerMode by remember { mutableStateOf(PlayerMode.LIVE_FEED) }
  var headerExpanded by remember { mutableStateOf(true) }
  var showOverflowMenu by remember { mutableStateOf(false) }
  var selectedChipIdx by remember { mutableIntStateOf(0) }
  var feedSearchText by remember { mutableStateOf("") }
  val webController = remember { YouTubeWebController() }

  var liteInputText by remember { mutableStateOf("") }
  var videos by remember { mutableStateOf(VideoRepository.loadHistory(context)) }
  var activeVideo by remember { mutableStateOf<SavedVideo?>(null) }
  var loadingMeta by remember { mutableStateOf(false) }
  var activeTab by remember { mutableStateOf(VideoTab.HISTORY) }

  var fullscreenView by remember { mutableStateOf<View?>(null) }
  var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

  fun exitFullscreen() {
    fullscreenCallback?.onCustomViewHidden()
    fullscreenCallback = null
    fullscreenView = null
  }

  fun openWithUserAccount() {
    try {
      val url = if (playerMode == PlayerMode.LIVE_FEED) webController.currentUrl() else "https://m.youtube.com"
      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
    }
  }

  // Native phone Back (<) flow:
  // Fullscreen -> restore header if collapsed -> web history back -> close lite player -> exit app
  BackHandler {
    when {
      fullscreenView != null -> exitFullscreen()
      playerMode == PlayerMode.LIVE_FEED && !headerExpanded -> headerExpanded = true
      playerMode == PlayerMode.LIVE_FEED && webController.canGoBack() -> webController.goBack()
      playerMode == PlayerMode.LITE_IFRAME && activeVideo != null -> activeVideo = null
      else -> onExitApp()
    }
  }

  fun pinShortcutToHome() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val sm = context.getSystemService(ShortcutManager::class.java)
      if (sm != null && sm.isRequestPinShortcutSupported) {
        val shortcut = ShortcutInfo.Builder(context, "yt_oynatici_home_pin")
          .setShortLabel(context.getString(R.string.mode_video_player))
          .setLongLabel(context.getString(R.string.mode_video_player))
          .setIcon(Icon.createWithResource(context, R.mipmap.ic_video_player))
          .setIntent(
            Intent(context, VideoPlayerActivity::class.java)
              .setAction(Intent.ACTION_VIEW),
          )
          .build()
        val ok = sm.requestPinShortcut(shortcut, null)
        scope.launch {
          snackbarHostState.showSnackbar(
            context.getString(if (ok) R.string.video_pin_requested else R.string.video_pin_unsupported),
          )
        }
        return
      }
    }
    scope.launch {
      snackbarHostState.showSnackbar(context.getString(R.string.video_pin_unsupported))
    }
  }

  fun updateVideos(next: List<SavedVideo>) {
    videos = next
    VideoRepository.saveHistory(context, next)
  }

  fun playLiteVideoById(rawId: String, knownVideo: SavedVideo? = null) {
    val existing = knownVideo ?: videos.firstOrNull { it.videoId == rawId }
    val initial = existing?.copy(addedAtMs = System.currentTimeMillis())
      ?: SavedVideo(
        videoId = rawId,
        title = context.getString(R.string.video_loading_title),
        channel = "YouTube",
      )
    activeVideo = initial
    val merged = listOf(initial) + videos.filterNot { it.videoId == rawId }
    updateVideos(merged)

    if (existing == null || existing.title.startsWith("YouTube (")) {
      loadingMeta = true
      scope.launch {
        val meta = VideoRepository.fetchVideoMetadata(rawId)
        val currentFav = videos.firstOrNull { it.videoId == rawId }?.isFavorite ?: false
        val enriched = meta.copy(isFavorite = currentFav, addedAtMs = System.currentTimeMillis())
        if (activeVideo?.videoId == rawId) activeVideo = enriched
        val refreshed = listOf(enriched) + videos.filterNot { it.videoId == rawId }
        updateVideos(refreshed)
        loadingMeta = false
      }
    }
  }

  fun submitFeedSearch() {
    val query = feedSearchText.trim()
    if (query.isEmpty()) return
    keyboard?.hide()
    val videoId = VideoRepository.extractVideoId(query)
    if (videoId != null) {
      webController.loadVideo(videoId)
    } else {
      selectedChipIdx = -1
      webController.loadSearch(query)
    }
  }

  fun submitLiteInput() {
    val trimmed = liteInputText.trim()
    if (trimmed.isEmpty()) return
    keyboard?.hide()
    val extractedId = VideoRepository.extractVideoId(trimmed)
    if (extractedId != null) {
      liteInputText = ""
      playLiteVideoById(extractedId)
    } else {
      feedSearchText = trimmed
      playerMode = PlayerMode.LIVE_FEED
      headerExpanded = true
      webController.loadSearch(trimmed)
    }
  }

  fun toggleFavorite(video: SavedVideo) {
    val updated = videos.map {
      if (it.videoId == video.videoId) it.copy(isFavorite = !it.isFavorite) else it
    }
    updateVideos(updated)
    if (activeVideo?.videoId == video.videoId) {
      activeVideo = activeVideo?.copy(isFavorite = !video.isFavorite)
    }
  }

  fun removeVideo(video: SavedVideo) {
    updateVideos(videos.filterNot { it.videoId == video.videoId })
    if (activeVideo?.videoId == video.videoId) {
      activeVideo = null
    }
    scope.launch {
      snackbarHostState.showSnackbar(context.getString(R.string.video_removed))
    }
  }

  val parsedLiteId = remember(liteInputText) { VideoRepository.extractVideoId(liteInputText) }
  val shownVideos = remember(videos, activeTab) {
    if (activeTab == VideoTab.FAVORITES) videos.filter { it.isFavorite } else videos
  }

  Scaffold(
    containerColor = FeedDarkBg,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
          .navigationBarsPadding()
          .imePadding(),
      )
    },
  ) { _ ->
    Box(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .imePadding(),
      ) {
        if (playerMode == PlayerMode.LIVE_FEED) {
          // Real YouTube-inspired dark #0F0F0F native search header + Turkish category chips
          // Collapses cleanly on Expand tap so user gets maximum video area!
          AnimatedVisibility(
            visible = headerExpanded,
            enter = expandVertically(),
            exit = shrinkVertically(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .background(FeedDarkBg)
                .padding(top = 6.dp, bottom = 6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              // Row 1: Easy-to-type wide native search pill + Expand + Overflow Menu
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(24.dp),
                  color = FeedChipInactive,
                  border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxSize()
                      .padding(start = 14.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Search,
                      contentDescription = null,
                      tint = Color.White.copy(alpha = 0.72f),
                      modifier = Modifier.size(20.dp),
                    )
                    Box(
                      modifier = Modifier.weight(1f),
                      contentAlignment = Alignment.CenterStart,
                    ) {
                      if (feedSearchText.isEmpty()) {
                        Text(
                          text = stringResource(R.string.video_search_hint),
                          style = MaterialTheme.typography.bodyMedium,
                          color = Color.White.copy(alpha = 0.56f),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                      BasicTextField(
                        value = feedSearchText,
                        onValueChange = { feedSearchText = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                        cursorBrush = SolidColor(CinemaRed),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submitFeedSearch() }),
                        modifier = Modifier
                          .fillMaxWidth()
                          .testTag("video_native_search_input"),
                      )
                    }
                    if (feedSearchText.isNotEmpty()) {
                      IconButton(onClick = { feedSearchText = "" }) {
                        Icon(
                          imageVector = Icons.Outlined.Close,
                          contentDescription = stringResource(R.string.cd_video_clear_input),
                          tint = Color.White.copy(alpha = 0.8f),
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    } else {
                      IconButton(
                        onClick = {
                          val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                          val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
                          if (clip.isEmpty()) {
                            scope.launch {
                              snackbarHostState.showSnackbar(context.getString(R.string.video_clipboard_empty))
                            }
                          } else {
                            feedSearchText = clip
                            submitFeedSearch()
                          }
                        },
                        modifier = Modifier.testTag("video_native_paste_button"),
                      ) {
                        Icon(
                          imageVector = Icons.Outlined.ContentPaste,
                          contentDescription = stringResource(R.string.video_btn_paste),
                          tint = Color.White.copy(alpha = 0.72f),
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                }

                IconButton(
                  onClick = {
                    keyboard?.hide()
                    headerExpanded = false
                  },
                  modifier = Modifier.testTag("video_expand_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = stringResource(R.string.cd_video_expand),
                    tint = Color.White,
                    modifier = Modifier.size(23.dp),
                  )
                }

                Box {
                  IconButton(
                    onClick = { showOverflowMenu = true },
                    modifier = Modifier.testTag("video_menu_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.MoreVert,
                      contentDescription = stringResource(R.string.cd_video_menu),
                      tint = Color.White,
                      modifier = Modifier.size(22.dp),
                    )
                  }
                  DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false },
                    containerColor = CinemaSurface,
                  ) {
                    DropdownMenuItem(
                      text = { Text(stringResource(R.string.video_open_with_account), color = ParchmentText) },
                      leadingIcon = { Icon(Icons.Outlined.AccountCircle, null, tint = CinemaRed) },
                      onClick = {
                        showOverflowMenu = false
                        openWithUserAccount()
                      },
                    )
                    DropdownMenuItem(
                      text = { Text(stringResource(R.string.video_mode_lite), color = ParchmentText) },
                      leadingIcon = { Icon(Icons.Outlined.Bolt, null, tint = WheatGold) },
                      onClick = {
                        showOverflowMenu = false
                        playerMode = PlayerMode.LITE_IFRAME
                      },
                    )
                    DropdownMenuItem(
                      text = { Text(stringResource(R.string.video_btn_home), color = ParchmentText) },
                      leadingIcon = { Icon(Icons.Outlined.Home, null, tint = ParchmentText) },
                      onClick = {
                        showOverflowMenu = false
                        selectedChipIdx = 0
                        webController.goHome()
                      },
                    )
                    DropdownMenuItem(
                      text = { Text(stringResource(R.string.video_btn_refresh), color = ParchmentText) },
                      leadingIcon = { Icon(Icons.Outlined.Refresh, null, tint = ParchmentText) },
                      onClick = {
                        showOverflowMenu = false
                        webController.reload()
                      },
                    )
                    HorizontalDivider(color = CinemaBorder)
                    DropdownMenuItem(
                      text = { Text(stringResource(R.string.video_btn_pin), color = ParchmentText) },
                      leadingIcon = { Icon(Icons.Outlined.AddToHomeScreen, null, tint = WheatGold) },
                      onClick = {
                        showOverflowMenu = false
                        pinShortcutToHome()
                      },
                    )
                    DropdownMenuItem(
                      text = { Text(stringResource(R.string.btn_hub_back), color = ParchmentText) },
                      leadingIcon = { Icon(Icons.Outlined.Apps, null, tint = ParchmentText) },
                      onClick = {
                        showOverflowMenu = false
                        onOpenHub()
                      },
                    )
                  }
                }
              }

              // Row 2: Turkish category chips matching real YouTube app styling!
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState())
                  .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FEED_CHIPS.forEachIndexed { idx, chip ->
                  val selected = idx == selectedChipIdx
                  Surface(
                    onClick = {
                      keyboard?.hide()
                      selectedChipIdx = idx
                      feedSearchText = ""
                      webController.loadSearch(chip.query)
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) Color.White else FeedChipInactive,
                    modifier = Modifier
                      .height(48.dp)
                      .padding(vertical = 5.dp)
                      .testTag("video_chip_$idx"),
                  ) {
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier.padding(horizontal = 14.dp),
                    ) {
                      Text(
                        text = stringResource(chip.labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.Black else Color.White,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            }
          }

          // Live full-bleed Turkish YouTube feed + video playback
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          ) {
            YouTubeWebFeedView(
              controller = webController,
              onEnterFullscreen = { view, cb ->
                fullscreenView = view
                fullscreenCallback = cb
              },
              onExitFullscreen = { exitFullscreen() },
              modifier = Modifier
                .fillMaxSize()
                .testTag("video_web_feed"),
            )

            // When user expands to full screen, show only a small search pill in bottom-right corner
            if (!headerExpanded) {
              Surface(
                onClick = { headerExpanded = true },
                shape = CircleShape,
                color = FeedDarkBg.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                tonalElevation = 6.dp,
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .padding(end = 14.dp, bottom = 68.dp)
                  .size(50.dp)
                  .testTag("video_restore_header_fab"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_video_controls),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                  )
                }
              }
            }
          }
        } else {
          // LITE IFRAME MODE (0 MB idle RAM, link paste, history & favorites)
          Surface(
            color = CinemaSurface,
            border = BorderStroke(1.dp, CinemaBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                onClick = { playerMode = PlayerMode.LIVE_FEED },
                shape = RoundedCornerShape(10.dp),
                color = CinemaSurfaceAlt,
                border = BorderStroke(1.dp, CinemaBorder),
                modifier = Modifier
                  .height(48.dp)
                  .weight(1f)
                  .testTag("video_back_to_feed"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                  modifier = Modifier.padding(horizontal = 10.dp),
                ) {
                  Icon(Icons.Outlined.LiveTv, null, tint = CinemaRed, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = stringResource(R.string.video_mode_feed),
                    style = MaterialTheme.typography.labelLarge,
                    color = ParchmentText,
                  )
                }
              }
              IconButton(
                onClick = { pinShortcutToHome() },
                modifier = Modifier.testTag("video_pin_home_button"),
              ) {
                Icon(Icons.Outlined.AddToHomeScreen, stringResource(R.string.video_btn_pin), tint = WheatGold)
              }
              IconButton(
                onClick = onOpenHub,
                modifier = Modifier.testTag("video_hub_button"),
              ) {
                Icon(Icons.Outlined.Apps, stringResource(R.string.btn_hub_back), tint = ParchmentText)
              }
            }
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
          ) {
            LazyColumn(
              modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              item {
                Surface(
                  shape = RoundedCornerShape(20.dp),
                  color = CinemaSurface,
                  border = BorderStroke(1.dp, CinemaBorder),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    OutlinedTextField(
                      value = liteInputText,
                      onValueChange = { liteInputText = it },
                      placeholder = {
                        Text(
                          text = stringResource(R.string.video_input_hint),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      },
                      singleLine = true,
                      leadingIcon = {
                        Icon(
                          imageVector = if (parsedLiteId != null) Icons.Rounded.SmartDisplay else Icons.Rounded.Search,
                          contentDescription = null,
                          tint = if (parsedLiteId != null) CinemaRed else SageMuted,
                        )
                      },
                      trailingIcon = {
                        if (liteInputText.isNotEmpty()) {
                          IconButton(onClick = { liteInputText = "" }) {
                            Icon(Icons.Outlined.Close, stringResource(R.string.cd_video_clear_input), tint = SageMuted)
                          }
                        }
                      },
                      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                      keyboardActions = KeyboardActions(onGo = { submitLiteInput() }),
                      colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinemaRed,
                        unfocusedBorderColor = CinemaBorder,
                        focusedTextColor = ParchmentText,
                        unfocusedTextColor = ParchmentText,
                        cursorColor = CinemaRed,
                      ),
                      shape = RoundedCornerShape(14.dp),
                      modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_url_input"),
                    )

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Surface(
                        onClick = {
                          val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                          val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
                          if (clip.isEmpty()) {
                            scope.launch {
                              snackbarHostState.showSnackbar(context.getString(R.string.video_clipboard_empty))
                            }
                          } else {
                            liteInputText = clip
                            val id = VideoRepository.extractVideoId(clip)
                            if (id != null) {
                              liteInputText = ""
                              playLiteVideoById(id)
                            }
                          }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = CinemaSurfaceAlt,
                        border = BorderStroke(1.dp, CinemaBorder),
                        modifier = Modifier
                          .height(48.dp)
                          .testTag("video_paste_button"),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 14.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                          Icon(Icons.Outlined.ContentPaste, stringResource(R.string.video_btn_paste), tint = ParchmentText, modifier = Modifier.size(18.dp))
                          Text(stringResource(R.string.video_btn_paste), style = MaterialTheme.typography.labelLarge, color = ParchmentText)
                        }
                      }

                      Button(
                        onClick = { submitLiteInput() },
                        enabled = liteInputText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                          containerColor = CinemaRed,
                          contentColor = Color.White,
                          disabledContainerColor = CinemaSurfaceAlt,
                          disabledContentColor = SageMuted,
                        ),
                        modifier = Modifier
                          .weight(1f)
                          .height(48.dp)
                          .testTag("video_submit_button"),
                      ) {
                        Icon(if (parsedLiteId != null) Icons.Rounded.PlayArrow else Icons.Rounded.Search, null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                          text = stringResource(if (parsedLiteId != null) R.string.video_btn_play else R.string.video_btn_search_yt),
                          style = MaterialTheme.typography.labelLarge,
                        )
                      }
                    }
                  }
                }
              }

              activeVideo?.let { current ->
                item(key = "active_player") {
                  Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CinemaSurface,
                    border = BorderStroke(1.dp, CinemaRed.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                      YouTubeEmbedPlayer(
                        videoId = current.videoId,
                        onEnterFullscreen = { view, cb ->
                          fullscreenView = view
                          fullscreenCallback = cb
                        },
                        onExitFullscreen = { exitFullscreen() },
                        modifier = Modifier
                          .fillMaxWidth()
                          .aspectRatio(16f / 9f)
                          .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                          .testTag("video_iframe_player"),
                      )

                      Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        Text(
                          text = if (loadingMeta && current.title.startsWith("Video bilgisi")) {
                            stringResource(R.string.video_loading_title)
                          } else {
                            current.title
                          },
                          style = MaterialTheme.typography.titleMedium,
                          fontWeight = FontWeight.Bold,
                          color = ParchmentText,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(current.channel, style = MaterialTheme.typography.labelMedium, color = SageMuted, maxLines = 1)
                        Text(stringResource(R.string.video_embed_hint), style = MaterialTheme.typography.labelSmall, color = SageMuted.copy(alpha = 0.8f))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                          PlayerChipButton(
                            label = stringResource(R.string.video_btn_open_yt),
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            tint = CinemaRed,
                            modifier = Modifier.weight(1f),
                            testTag = "video_open_external_button",
                            onClick = { VideoRepository.openExternalVideo(context, current.videoId) },
                          )
                          PlayerIconAction(
                            icon = if (current.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                            contentDescription = stringResource(R.string.cd_video_favorite),
                            tint = if (current.isFavorite) WheatGold else ParchmentText,
                            testTag = "video_active_fav_button",
                            onClick = { toggleFavorite(current) },
                          )
                          PlayerIconAction(
                            icon = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.video_btn_share),
                            tint = ParchmentText,
                            testTag = "video_active_share_button",
                            onClick = {
                              val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "${current.title}\n${current.watchUrl}")
                              }
                              context.startActivity(Intent.createChooser(intent, current.title))
                            },
                          )
                          PlayerIconAction(
                            icon = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.video_btn_close_player),
                            tint = ParchmentText,
                            testTag = "video_close_player_button",
                            onClick = { activeVideo = null },
                          )
                        }
                      }
                    }
                  }
                }
              }

              item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  VideoTabChip(
                    label = "${stringResource(R.string.video_tab_history)} (${videos.size})",
                    selected = activeTab == VideoTab.HISTORY,
                    testTag = "video_tab_history",
                    modifier = Modifier.weight(1f),
                    onClick = { activeTab = VideoTab.HISTORY },
                  )
                  VideoTabChip(
                    label = "${stringResource(R.string.video_tab_favorites)} (${videos.count { it.isFavorite }})",
                    selected = activeTab == VideoTab.FAVORITES,
                    testTag = "video_tab_favorites",
                    modifier = Modifier.weight(1f),
                    onClick = { activeTab = VideoTab.FAVORITES },
                  )
                }
              }

              if (shownVideos.isEmpty()) {
                item {
                  Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CinemaSurface,
                    border = BorderStroke(1.dp, CinemaBorder),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      Surface(shape = CircleShape, color = CinemaRed.copy(alpha = 0.16f), modifier = Modifier.size(56.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(
                            imageVector = if (activeTab == VideoTab.FAVORITES) Icons.Outlined.StarOutline else Icons.Rounded.SmartDisplay,
                            contentDescription = null,
                            tint = CinemaRed,
                            modifier = Modifier.size(28.dp),
                          )
                        }
                      }
                      Text(
                        text = if (activeTab == VideoTab.FAVORITES) stringResource(R.string.video_tab_favorites) else stringResource(R.string.video_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ParchmentText,
                      )
                      Text(
                        text = if (activeTab == VideoTab.FAVORITES) stringResource(R.string.video_favorites_empty) else stringResource(R.string.video_empty_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SageMuted,
                      )
                    }
                  }
                }
              } else {
                items(shownVideos, key = { it.videoId }) { video ->
                  VideoHistoryCard(
                    video = video,
                    isPlaying = activeVideo?.videoId == video.videoId,
                    onPlay = { playLiteVideoById(video.videoId, video) },
                    onToggleFav = { toggleFavorite(video) },
                    onRemove = { removeVideo(video) },
                  )
                }
              }
            }
          }
        }

        if (shouldShowInAppNavBar()) {
          SamsungNavBar(
            containerColor = FeedDarkBg,
            onRecents = onOpenHub,
            onHome = {
              if (playerMode == PlayerMode.LIVE_FEED) {
                selectedChipIdx = 0
                headerExpanded = true
                feedSearchText = ""
                webController.goHome()
              } else {
                activeVideo = null
                playerMode = PlayerMode.LIVE_FEED
              }
            },
            onBack = {
              when {
                playerMode == PlayerMode.LIVE_FEED && !headerExpanded -> headerExpanded = true
                playerMode == PlayerMode.LIVE_FEED && webController.canGoBack() -> webController.goBack()
                playerMode == PlayerMode.LITE_IFRAME && activeVideo != null -> activeVideo = null
                else -> onExitApp()
              }
            },
          )
        }
      }

      fullscreenView?.let { fsView ->
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
          AndroidView(
            factory = {
              (fsView.parent as? ViewGroup)?.removeView(fsView)
              fsView
            },
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }
  }
}

@Composable
private fun VideoHistoryCard(
  video: SavedVideo,
  isPlaying: Boolean,
  onPlay: () -> Unit,
  onToggleFav: () -> Unit,
  onRemove: () -> Unit,
) {
  val inPreview = LocalInspectionMode.current
  Surface(
    onClick = onPlay,
    shape = RoundedCornerShape(16.dp),
    color = if (isPlaying) CinemaSurfaceAlt else CinemaSurface,
    border = BorderStroke(if (isPlaying) 1.5.dp else 1.dp, if (isPlaying) CinemaRed else CinemaBorder),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("video_card_${video.videoId}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .width(120.dp)
          .aspectRatio(16f / 9f)
          .clip(RoundedCornerShape(10.dp))
          .background(CinemaSurfaceAlt),
        contentAlignment = Alignment.Center,
      ) {
        if (!inPreview) {
          AsyncImage(
            model = video.thumbnailUrl,
            contentDescription = video.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.62f), modifier = Modifier.size(34.dp)) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
          }
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(video.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = ParchmentText, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(video.channel, style = MaterialTheme.typography.labelSmall, color = SageMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }

      Column {
        IconButton(onClick = onToggleFav) {
          Icon(
            imageVector = if (video.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
            contentDescription = stringResource(R.string.cd_video_favorite),
            tint = if (video.isFavorite) WheatGold else SageMuted,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onRemove) {
          Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.cd_video_remove), tint = SageMuted, modifier = Modifier.size(20.dp))
        }
      }
    }
  }
}

@Composable
private fun VideoTabChip(
  label: String,
  selected: Boolean,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = if (selected) CinemaRed.copy(alpha = 0.22f) else CinemaSurface,
    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) CinemaRed else CinemaBorder),
    modifier = modifier
      .height(48.dp)
      .testTag(testTag),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
      Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else SageMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun PlayerChipButton(
  label: String,
  icon: ImageVector,
  tint: Color,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = CinemaSurfaceAlt,
    border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
    modifier = modifier
      .height(48.dp)
      .testTag(testTag),
  ) {
    Row(modifier = Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
      Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text(label, style = MaterialTheme.typography.labelLarge, color = ParchmentText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun PlayerIconAction(
  icon: ImageVector,
  contentDescription: String,
  tint: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = CinemaSurfaceAlt,
    border = BorderStroke(1.dp, CinemaBorder),
    modifier = Modifier
      .size(48.dp)
      .testTag(testTag),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(20.dp))
    }
  }
}
