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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.FeedCategory
import com.example.data.FeedVideo
import com.example.data.SavedVideo
import com.example.data.VideoRepository
import com.example.ui.components.VidoBrandHeader
import com.example.ui.components.VidoCategoryStrip
import com.example.ui.components.VidoFeedSkeletonCard
import com.example.ui.components.VidoFeedVideoCard
import com.example.ui.components.VidoMiniPlayerBar
import com.example.ui.components.VidoShortsPager
import com.example.ui.components.VidoWatchView
import com.example.ui.components.YouTubeWebController
import com.example.ui.components.YouTubeWebFeedView
import com.example.ui.theme.CinemaBg
import com.example.ui.theme.CinemaBorder
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinemaSurface
import com.example.ui.theme.CinemaSurfaceAlt
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.WheatGold
import kotlinx.coroutines.launch

private enum class VidoTab {
  HOME,
  SHORTS,
  EXPLORE,
  LIBRARY,
}

private enum class LibraryFilter {
  HISTORY,
  LIKED,
  LATER,
}

private data class ExploreChip(
  val labelRes: Int,
  val query: String,
)

private val EXPLORE_CHIPS = listOf(
  ExploreChip(R.string.video_chip_home, "türkiye popüler videolar"),
  ExploreChip(R.string.video_chip_music, "türkçe müzik hit 2026"),
  ExploreChip(R.string.video_chip_live, "canlı yayın haber"),
  ExploreChip(R.string.video_chip_gaming, "minecraft türkçe oyun"),
  ExploreChip(R.string.video_chip_sports, "futbol özetleri goller"),
  ExploreChip(R.string.video_chip_science, "bilim teknoloji belgesel"),
  ExploreChip(R.string.video_chip_podcast, "türkçe podcast"),
  ExploreChip(R.string.video_chip_comedy, "komik eğlence"),
)

@Composable
fun VideoPlayerScreen(
  onOpenHub: () -> Unit,
  onExitApp: () -> Unit,
) {
  val context = LocalContext.current
  val keyboard = LocalSoftwareKeyboardController.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  var currentTab by remember { mutableStateOf(VidoTab.HOME) }
  var selectedCategory by remember { mutableStateOf(FeedCategory.ALL) }
  var feedVideos by remember { mutableStateOf<List<FeedVideo>>(emptyList()) }
  var shortsVideos by remember { mutableStateOf<List<FeedVideo>>(emptyList()) }
  var isLoadingFeed by remember { mutableStateOf(true) }
  var feedError by remember { mutableStateOf(false) }

  var searchExpanded by remember { mutableStateOf(false) }
  var searchText by remember { mutableStateOf("") }
  var linkInput by remember { mutableStateOf("") }
  var libraryFilter by remember { mutableStateOf(LibraryFilter.HISTORY) }
  var selectedExploreChip by remember { mutableIntStateOf(0) }
  val webController = remember { YouTubeWebController() }

  var savedVideos by remember { mutableStateOf(VideoRepository.loadHistory(context)) }
  var activeVideo by remember { mutableStateOf<SavedVideo?>(null) }
  var watchExpanded by remember { mutableStateOf(false) }
  var loadingMeta by remember { mutableStateOf(false) }

  var fullscreenView by remember { mutableStateOf<View?>(null) }
  var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

  val likedIds = remember(savedVideos) { savedVideos.filter { it.isFavorite }.map { it.videoId }.toSet() }
  val laterIds = remember(savedVideos) { savedVideos.filter { it.isWatchLater }.map { it.videoId }.toSet() }

  fun exitFullscreen() {
    fullscreenCallback?.onCustomViewHidden()
    fullscreenCallback = null
    fullscreenView = null
  }

  fun updateSaved(next: List<SavedVideo>) {
    savedVideos = next
    VideoRepository.saveHistory(context, next)
  }

  fun loadCategoryFeed(cat: FeedCategory, force: Boolean = false) {
    isLoadingFeed = true
    feedError = false
    scope.launch {
      val result = VideoRepository.fetchFeed(cat, forceRefresh = force)
      result.fold(
        onSuccess = { list ->
          feedVideos = list
          if (cat == FeedCategory.ALL && shortsVideos.isEmpty()) {
            shortsVideos = list.shuffled()
          }
          feedError = false
        },
        onFailure = {
          feedError = true
        },
      )
      isLoadingFeed = false
    }
  }

  LaunchedEffect(selectedCategory) {
    loadCategoryFeed(selectedCategory)
  }

  fun openWatch(video: SavedVideo) {
    keyboard?.hide()
    val existing = savedVideos.firstOrNull { it.videoId == video.videoId }
    val merged = video.copy(
      isFavorite = existing?.isFavorite ?: video.isFavorite,
      isWatchLater = existing?.isWatchLater ?: video.isWatchLater,
      viewsText = video.viewsText.ifBlank { existing?.viewsText.orEmpty() },
      publishedText = video.publishedText.ifBlank { existing?.publishedText.orEmpty() },
      addedAtMs = System.currentTimeMillis(),
    )
    activeVideo = merged
    watchExpanded = true
    updateSaved(listOf(merged) + savedVideos.filterNot { it.videoId == merged.videoId })

    if (merged.title.startsWith("Video (")) {
      loadingMeta = true
      scope.launch {
        val meta = VideoRepository.fetchVideoMetadata(merged.videoId)
        val cur = savedVideos.firstOrNull { it.videoId == merged.videoId }
        val enriched = meta.copy(
          isFavorite = cur?.isFavorite ?: merged.isFavorite,
          isWatchLater = cur?.isWatchLater ?: merged.isWatchLater,
          addedAtMs = System.currentTimeMillis(),
        )
        if (activeVideo?.videoId == merged.videoId) activeVideo = enriched
        updateSaved(listOf(enriched) + savedVideos.filterNot { it.videoId == merged.videoId })
        loadingMeta = false
      }
    }
  }

  fun playById(rawId: String) {
    val existing = savedVideos.firstOrNull { it.videoId == rawId }
    if (existing != null) {
      openWatch(existing)
    } else {
      val fromFeed = feedVideos.firstOrNull { it.videoId == rawId }
      if (fromFeed != null) {
        openWatch(fromFeed.toSavedVideo())
      } else {
        openWatch(SavedVideo(videoId = rawId, title = "Video ($rawId)", channel = "Seyir"))
      }
    }
  }

  fun toggleLikeFor(videoId: String, title: String, channel: String, viewsText: String = "", pubText: String = "") {
    val existing = savedVideos.firstOrNull { it.videoId == videoId }
    val newLiked = !(existing?.isFavorite ?: false)
    val updated = if (existing != null) {
      savedVideos.map { if (it.videoId == videoId) it.copy(isFavorite = newLiked) else it }
    } else {
      listOf(
        SavedVideo(
          videoId = videoId,
          title = title,
          channel = channel,
          isFavorite = newLiked,
          viewsText = viewsText,
          publishedText = pubText,
        ),
      ) + savedVideos
    }
    updateSaved(updated)
    if (activeVideo?.videoId == videoId) activeVideo = activeVideo?.copy(isFavorite = newLiked)
    scope.launch {
      snackbarHostState.showSnackbar(
        context.getString(if (newLiked) R.string.vido_added_liked else R.string.vido_removed_liked),
      )
    }
  }

  fun toggleLaterFor(videoId: String, title: String, channel: String, viewsText: String = "", pubText: String = "") {
    val existing = savedVideos.firstOrNull { it.videoId == videoId }
    val newLater = !(existing?.isWatchLater ?: false)
    val updated = if (existing != null) {
      savedVideos.map { if (it.videoId == videoId) it.copy(isWatchLater = newLater) else it }
    } else {
      listOf(
        SavedVideo(
          videoId = videoId,
          title = title,
          channel = channel,
          isWatchLater = newLater,
          viewsText = viewsText,
          publishedText = pubText,
        ),
      ) + savedVideos
    }
    updateSaved(updated)
    if (activeVideo?.videoId == videoId) activeVideo = activeVideo?.copy(isWatchLater = newLater)
    scope.launch {
      snackbarHostState.showSnackbar(
        context.getString(if (newLater) R.string.vido_added_later else R.string.vido_removed_later),
      )
    }
  }

  fun shareVideo(title: String, videoId: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, "$title\nhttps://www.youtube.com/watch?v=$videoId")
    }
    context.startActivity(Intent.createChooser(intent, title))
  }

  fun submitSearch() {
    val q = searchText.trim()
    if (q.isEmpty()) return
    keyboard?.hide()
    val vid = VideoRepository.extractVideoId(q)
    if (vid != null) {
      searchText = ""
      searchExpanded = false
      playById(vid)
    } else {
      currentTab = VidoTab.EXPLORE
      selectedExploreChip = -1
      webController.loadSearch(q)
    }
  }

  fun pasteIntoSearch() {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
    if (clip.isEmpty()) {
      scope.launch {
        snackbarHostState.showSnackbar(context.getString(R.string.video_clipboard_empty))
      }
      return
    }
    searchText = clip
    submitSearch()
  }

  fun pinShortcutToHome() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val sm = context.getSystemService(ShortcutManager::class.java)
      if (sm != null && sm.isRequestPinShortcutSupported) {
        val shortcut = ShortcutInfo.Builder(context, "seyir_home_pin")
          .setShortLabel(context.getString(R.string.mode_video_player))
          .setLongLabel(context.getString(R.string.mode_video_player))
          .setIcon(Icon.createWithResource(context, R.mipmap.ic_video_player))
          .setIntent(Intent(context, VideoPlayerActivity::class.java).setAction(Intent.ACTION_VIEW))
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

  // Flagship phone Back (<) flow:
  // Fullscreen -> Minimize Watch -> Close Search -> Explore WebView back -> Home tab -> App Hub
  BackHandler {
    when {
      fullscreenView != null -> exitFullscreen()
      watchExpanded && activeVideo != null -> watchExpanded = false
      searchExpanded -> {
        searchExpanded = false
        searchText = ""
      }
      currentTab == VidoTab.EXPLORE && webController.canGoBack() -> webController.goBack()
      currentTab != VidoTab.HOME -> currentTab = VidoTab.HOME
      else -> onOpenHub()
    }
  }

  val libraryItems = remember(savedVideos, libraryFilter) {
    when (libraryFilter) {
      LibraryFilter.HISTORY -> savedVideos
      LibraryFilter.LIKED -> savedVideos.filter { it.isFavorite }
      LibraryFilter.LATER -> savedVideos.filter { it.isWatchLater }
    }
  }

  Scaffold(
    containerColor = CinemaBg,
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
          .navigationBarsPadding()
          .imePadding(),
      )
    },
    bottomBar = {
      if (!watchExpanded) {
        Column(modifier = Modifier.background(CinemaBg)) {
          val mini = activeVideo
          AnimatedVisibility(visible = mini != null, enter = fadeIn(), exit = fadeOut()) {
            if (mini != null) {
              VidoMiniPlayerBar(
                video = mini,
                onExpand = { watchExpanded = true },
                onClose = {
                  activeVideo = null
                  watchExpanded = false
                },
              )
            }
          }
          NavigationBar(
            containerColor = CinemaBg,
            contentColor = Color.White,
            tonalElevation = 0.dp,
            modifier = Modifier.navigationBarsPadding(),
          ) {
            NavigationBarItem(
              selected = currentTab == VidoTab.HOME,
              onClick = { currentTab = VidoTab.HOME },
              icon = {
                Icon(
                  if (currentTab == VidoTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                  contentDescription = stringResource(R.string.vido_nav_home),
                )
              },
              label = { Text(stringResource(R.string.vido_nav_home), maxLines = 1) },
              colors = vidoNavColors(),
              modifier = Modifier.testTag("vido_nav_home"),
            )
            NavigationBarItem(
              selected = currentTab == VidoTab.SHORTS,
              onClick = { currentTab = VidoTab.SHORTS },
              icon = {
                Icon(
                  if (currentTab == VidoTab.SHORTS) Icons.Rounded.Bolt else Icons.Outlined.Bolt,
                  contentDescription = stringResource(R.string.vido_nav_shorts),
                )
              },
              label = { Text(stringResource(R.string.vido_nav_shorts), maxLines = 1) },
              colors = vidoNavColors(),
              modifier = Modifier.testTag("vido_nav_shorts"),
            )
            NavigationBarItem(
              selected = currentTab == VidoTab.EXPLORE,
              onClick = { currentTab = VidoTab.EXPLORE },
              icon = {
                Icon(
                  if (currentTab == VidoTab.EXPLORE) Icons.Rounded.Explore else Icons.Outlined.Explore,
                  contentDescription = stringResource(R.string.vido_nav_explore),
                )
              },
              label = { Text(stringResource(R.string.vido_nav_explore), maxLines = 1) },
              colors = vidoNavColors(),
              modifier = Modifier.testTag("vido_nav_explore"),
            )
            NavigationBarItem(
              selected = currentTab == VidoTab.LIBRARY,
              onClick = { currentTab = VidoTab.LIBRARY },
              icon = {
                Icon(
                  if (currentTab == VidoTab.LIBRARY) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary,
                  contentDescription = stringResource(R.string.vido_nav_library),
                )
              },
              label = { Text(stringResource(R.string.vido_nav_library), maxLines = 1) },
              colors = vidoNavColors(),
              modifier = Modifier.testTag("vido_nav_library"),
            )
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(CinemaBg)
        .padding(bottom = if (watchExpanded) 0.dp else innerPadding.calculateBottomPadding()),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .imePadding(),
      ) {
        if (watchExpanded && activeVideo != null) {
          val current = activeVideo!!
          val upNext = remember(feedVideos, current.videoId) {
            feedVideos.filterNot { it.videoId == current.videoId }.take(12)
          }
          VidoWatchView(
            video = current,
            loadingMeta = loadingMeta,
            upNext = upNext,
            onMinimize = { watchExpanded = false },
            onClose = {
              activeVideo = null
              watchExpanded = false
            },
            onToggleLike = { toggleLikeFor(current.videoId, current.title, current.channel, current.viewsText, current.publishedText) },
            onToggleWatchLater = { toggleLaterFor(current.videoId, current.title, current.channel, current.viewsText, current.publishedText) },
            onShare = { shareVideo(current.title, current.videoId) },
            onOpenExternal = { VideoRepository.openExternalVideo(context, current.videoId) },
            onSelectUpNext = { openWatch(it.toSavedVideo(it.videoId in likedIds, it.videoId in laterIds)) },
            onEnterFullscreen = { v, cb ->
              fullscreenView = v
              fullscreenCallback = cb
            },
            onExitFullscreen = { exitFullscreen() },
            modifier = Modifier
              .fillMaxSize()
              .navigationBarsPadding(),
          )
        } else {
          if (currentTab != VidoTab.SHORTS) {
            VidoBrandHeader(
              searchExpanded = searchExpanded,
              searchQuery = searchText,
              onSearchQueryChange = { searchText = it },
              onSearchSubmit = { submitSearch() },
              onToggleSearch = { expand ->
                searchExpanded = expand
                if (!expand) searchText = ""
              },
              onPasteClick = { pasteIntoSearch() },
              onRefresh = {
                if (currentTab == VidoTab.EXPLORE) {
                  webController.reload()
                } else {
                  loadCategoryFeed(selectedCategory, force = true)
                }
              },
              onOpenAccount = {
                try {
                  val url = if (currentTab == VidoTab.EXPLORE) webController.currentUrl() else "https://m.youtube.com"
                  context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                } catch (_: Exception) {
                }
              },
              onPinShortcut = { pinShortcutToHome() },
              onOpenHub = onOpenHub,
            )
          }

          when (currentTab) {
            VidoTab.HOME -> {
              VidoCategoryStrip(
                selected = selectedCategory,
                onSelect = { selectedCategory = it },
              )
              LazyColumn(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth()
                  .testTag("vido_home_feed"),
                contentPadding = PaddingValues(bottom = 16.dp),
              ) {
                if (isLoadingFeed && feedVideos.isEmpty()) {
                  items(4) { VidoFeedSkeletonCard() }
                } else if (feedError && feedVideos.isEmpty()) {
                  item {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      Surface(
                        shape = CircleShape,
                        color = CinemaRed.copy(alpha = 0.16f),
                        modifier = Modifier.size(64.dp),
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(Icons.Rounded.SmartDisplay, null, tint = CinemaRed, modifier = Modifier.size(32.dp))
                        }
                      }
                      Text(
                        text = stringResource(R.string.vido_feed_error),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                      )
                      Button(
                        onClick = { loadCategoryFeed(selectedCategory, force = true) },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaRed),
                      ) {
                        Text(stringResource(R.string.video_retry))
                      }
                    }
                  }
                } else {
                  items(feedVideos, key = { it.videoId }) { video ->
                    VidoFeedVideoCard(
                      video = video,
                      isLiked = video.videoId in likedIds,
                      isWatchLater = video.videoId in laterIds,
                      onClick = { openWatch(video.toSavedVideo(video.videoId in likedIds, video.videoId in laterIds)) },
                      onToggleLike = {
                        toggleLikeFor(
                          video.videoId,
                          video.title,
                          video.channel,
                          VideoRepository.formatViewsTr(video.views),
                          VideoRepository.formatRelativeTr(video.publishedMs),
                        )
                      },
                      onToggleLater = {
                        toggleLaterFor(
                          video.videoId,
                          video.title,
                          video.channel,
                          VideoRepository.formatViewsTr(video.views),
                          VideoRepository.formatRelativeTr(video.publishedMs),
                        )
                      },
                      onShare = { shareVideo(video.title, video.videoId) },
                    )
                  }
                }
              }
            }

            VidoTab.SHORTS -> {
              VidoShortsPager(
                videos = shortsVideos.ifEmpty { feedVideos },
                isLoading = isLoadingFeed,
                likedIds = likedIds,
                laterIds = laterIds,
                onWatch = { item -> openWatch(item.toSavedVideo(item.videoId in likedIds, item.videoId in laterIds)) },
                onToggleLike = { item ->
                  toggleLikeFor(
                    item.videoId,
                    item.title,
                    item.channel,
                    VideoRepository.formatViewsTr(item.views),
                    VideoRepository.formatRelativeTr(item.publishedMs),
                  )
                },
                onToggleLater = { item ->
                  toggleLaterFor(
                    item.videoId,
                    item.title,
                    item.channel,
                    VideoRepository.formatViewsTr(item.views),
                    VideoRepository.formatRelativeTr(item.publishedMs),
                  )
                },
                onShare = { item -> shareVideo(item.title, item.videoId) },
                onRetry = { loadCategoryFeed(FeedCategory.ALL, force = true) },
              )
            }

            VidoTab.EXPLORE -> {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(CinemaBg)
                  .horizontalScroll(rememberScrollState())
                  .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                EXPLORE_CHIPS.forEachIndexed { idx, chip ->
                  val sel = idx == selectedExploreChip
                  Surface(
                    onClick = {
                      keyboard?.hide()
                      selectedExploreChip = idx
                      webController.loadSearch(chip.query)
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) Color.White else CinemaSurfaceAlt,
                    modifier = Modifier
                      .height(48.dp)
                      .padding(vertical = 6.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                      Text(
                        text = stringResource(chip.labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (sel) Color.Black else Color.White,
                      )
                    }
                  }
                }
              }
              YouTubeWebFeedView(
                controller = webController,
                onEnterFullscreen = { view, cb ->
                  fullscreenView = view
                  fullscreenCallback = cb
                },
                onExitFullscreen = { exitFullscreen() },
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth()
                  .testTag("video_web_feed"),
              )
            }

            VidoTab.LIBRARY -> {
              val parsedId = remember(linkInput) { VideoRepository.extractVideoId(linkInput) }
              LazyColumn(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                // Quick link paste card
                item {
                  Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CinemaSurface,
                    border = BorderStroke(1.dp, CinemaBorder),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(
                      modifier = Modifier.padding(14.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        text = stringResource(R.string.vido_paste_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                      )
                      Text(
                        text = stringResource(R.string.vido_paste_card_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = CinemaTextMuted,
                      )
                      OutlinedTextField(
                        value = linkInput,
                        onValueChange = { linkInput = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.video_input_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        trailingIcon = {
                          if (linkInput.isNotEmpty()) {
                            IconButton(onClick = { linkInput = "" }) {
                              Icon(Icons.Outlined.Close, stringResource(R.string.cd_video_clear_input), tint = CinemaTextMuted)
                            }
                          }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                          onGo = {
                            val id = VideoRepository.extractVideoId(linkInput)
                            if (id != null) {
                              linkInput = ""
                              playById(id)
                            }
                          },
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                          focusedBorderColor = CinemaRed,
                          unfocusedBorderColor = CinemaBorder,
                          focusedTextColor = Color.White,
                          unfocusedTextColor = Color.White,
                          cursorColor = CinemaRed,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                          .fillMaxWidth()
                          .testTag("video_url_input"),
                      )
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                          onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
                            if (clip.isEmpty()) {
                              scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.video_clipboard_empty)) }
                            } else {
                              val id = VideoRepository.extractVideoId(clip)
                              if (id != null) {
                                linkInput = ""
                                playById(id)
                              } else {
                                linkInput = clip
                              }
                            }
                          },
                          shape = RoundedCornerShape(12.dp),
                          color = CinemaSurfaceAlt,
                          border = BorderStroke(1.dp, CinemaBorder),
                          modifier = Modifier.height(48.dp),
                        ) {
                          Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                          ) {
                            Icon(Icons.Outlined.ContentPaste, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.video_btn_paste), style = MaterialTheme.typography.labelLarge, color = Color.White)
                          }
                        }
                        Button(
                          onClick = {
                            if (parsedId != null) {
                              linkInput = ""
                              playById(parsedId)
                            } else if (linkInput.isNotBlank()) {
                              searchText = linkInput
                              linkInput = ""
                              submitSearch()
                            }
                          },
                          enabled = linkInput.isNotBlank(),
                          shape = RoundedCornerShape(12.dp),
                          colors = ButtonDefaults.buttonColors(containerColor = CinemaRed),
                          modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        ) {
                          Icon(if (parsedId != null) Icons.Rounded.PlayArrow else Icons.Rounded.Search, null, modifier = Modifier.size(18.dp))
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(stringResource(if (parsedId != null) R.string.video_btn_play else R.string.video_btn_search_yt))
                        }
                      }
                    }
                  }
                }

                // Filter chips: Geçmiş / Beğenilenler / Daha Sonra
                item {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    LibraryChip(
                      label = "${stringResource(R.string.video_tab_history)} (${savedVideos.size})",
                      selected = libraryFilter == LibraryFilter.HISTORY,
                      modifier = Modifier.weight(1f),
                      onClick = { libraryFilter = LibraryFilter.HISTORY },
                    )
                    LibraryChip(
                      label = "${stringResource(R.string.vido_tab_liked)} (${likedIds.size})",
                      selected = libraryFilter == LibraryFilter.LIKED,
                      modifier = Modifier.weight(1f),
                      onClick = { libraryFilter = LibraryFilter.LIKED },
                    )
                    LibraryChip(
                      label = "${stringResource(R.string.vido_tab_later)} (${laterIds.size})",
                      selected = libraryFilter == LibraryFilter.LATER,
                      modifier = Modifier.weight(1f),
                      onClick = { libraryFilter = LibraryFilter.LATER },
                    )
                  }
                }

                if (libraryItems.isEmpty()) {
                  item {
                    Surface(
                      shape = RoundedCornerShape(18.dp),
                      color = CinemaSurface,
                      border = BorderStroke(1.dp, CinemaBorder),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        Icon(
                          imageVector = when (libraryFilter) {
                            LibraryFilter.LIKED -> Icons.Outlined.StarOutline
                            LibraryFilter.LATER -> Icons.Outlined.WatchLater
                            LibraryFilter.HISTORY -> Icons.Rounded.SmartDisplay
                          },
                          contentDescription = null,
                          tint = CinemaRed,
                          modifier = Modifier.size(32.dp),
                        )
                        Text(
                          text = when (libraryFilter) {
                            LibraryFilter.LIKED -> stringResource(R.string.vido_feed_empty_liked)
                            LibraryFilter.LATER -> stringResource(R.string.vido_feed_empty_later)
                            LibraryFilter.HISTORY -> stringResource(R.string.video_empty_desc)
                          },
                          style = MaterialTheme.typography.bodyMedium,
                          color = CinemaTextMuted,
                        )
                      }
                    }
                  }
                } else {
                  items(libraryItems, key = { "lib_${it.videoId}" }) { video ->
                    SavedVideoRowCard(
                      video = video,
                      onPlay = { openWatch(video) },
                      onToggleLike = { toggleLikeFor(video.videoId, video.title, video.channel, video.viewsText, video.publishedText) },
                      onRemove = {
                        updateSaved(savedVideos.filterNot { it.videoId == video.videoId })
                        if (activeVideo?.videoId == video.videoId) {
                          activeVideo = null
                          watchExpanded = false
                        }
                      },
                    )
                  }
                }
              }
            }
          }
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
private fun vidoNavColors() = NavigationBarItemDefaults.colors(
  selectedIconColor = Color.White,
  selectedTextColor = Color.White,
  unselectedIconColor = CinemaTextMuted,
  unselectedTextColor = CinemaTextMuted,
  indicatorColor = CinemaSurfaceAlt,
)

@Composable
private fun LibraryChip(
  label: String,
  selected: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = if (selected) CinemaRed.copy(alpha = 0.22f) else CinemaSurface,
    border = BorderStroke(1.dp, if (selected) CinemaRed else CinemaBorder),
    modifier = modifier.height(48.dp),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) Color.White else CinemaTextMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SavedVideoRowCard(
  video: SavedVideo,
  onPlay: () -> Unit,
  onToggleLike: () -> Unit,
  onRemove: () -> Unit,
) {
  val inPreview = LocalInspectionMode.current
  Surface(
    onClick = onPlay,
    shape = RoundedCornerShape(14.dp),
    color = CinemaSurface,
    border = BorderStroke(1.dp, CinemaBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .width(116.dp)
          .aspectRatio(16f / 9f)
          .clip(RoundedCornerShape(8.dp))
          .background(Color.Black),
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
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = video.title,
          style = MaterialTheme.typography.labelLarge,
          color = Color.White,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = video.channel,
          style = MaterialTheme.typography.labelSmall,
          color = CinemaTextMuted,
          maxLines = 1,
        )
      }
      Column {
        IconButton(onClick = onToggleLike) {
          Icon(
            imageVector = if (video.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
            contentDescription = stringResource(R.string.cd_video_favorite),
            tint = if (video.isFavorite) WheatGold else CinemaTextMuted,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onRemove) {
          Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = stringResource(R.string.cd_video_remove),
            tint = CinemaTextMuted,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}
