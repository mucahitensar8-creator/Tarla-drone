package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.FeedCategory
import com.example.data.FeedVideo
import com.example.data.VideoRepository
import com.example.ui.theme.CinemaBg
import com.example.ui.theme.CinemaBorder
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinemaRedDark
import com.example.ui.theme.CinemaSurface
import com.example.ui.theme.CinemaSurfaceAlt
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.WheatGold

@Composable
fun VidoBrandHeader(
  searchExpanded: Boolean,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  onSearchSubmit: () -> Unit,
  onToggleSearch: (Boolean) -> Unit,
  onPasteClick: () -> Unit,
  onRefresh: () -> Unit,
  onOpenAccount: () -> Unit,
  onPinShortcut: () -> Unit,
  onOpenHub: () -> Unit,
) {
  var showMenu by remember { mutableStateOf(false) }

  Surface(
    color = CinemaBg,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(56.dp)
        .padding(start = 14.dp, end = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (!searchExpanded) {
        // Custom original Seyir rounded-pill emblem + bold wordmark
        Box(
          modifier = Modifier
            .size(width = 34.dp, height = 24.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(
              Brush.linearGradient(listOf(CinemaRed, CinemaRedDark)),
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
        }
        Text(
          text = stringResource(R.string.mode_video_player),
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.5).sp,
          ),
          color = Color.White,
          maxLines = 1,
        )
        Spacer(modifier = Modifier.weight(1f))
      }

      AnimatedVisibility(
        visible = searchExpanded,
        enter = expandHorizontally(),
        exit = shrinkHorizontally(),
        modifier = if (searchExpanded) Modifier.weight(1f) else Modifier,
      ) {
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = CinemaSurfaceAlt,
          border = BorderStroke(1.dp, CinemaBorder),
          modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(start = 12.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            IconButton(
              onClick = { onToggleSearch(false) },
            ) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.cd_video_clear_input),
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
            }
            Box(
              modifier = Modifier.weight(1f),
              contentAlignment = Alignment.CenterStart,
            ) {
              if (searchQuery.isEmpty()) {
                Text(
                  text = stringResource(R.string.vido_search_placeholder),
                  style = MaterialTheme.typography.bodyMedium,
                  color = CinemaTextMuted,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              BasicTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                cursorBrush = SolidColor(CinemaRed),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("video_native_search_input"),
              )
            }
            IconButton(
              onClick = if (searchQuery.isEmpty()) onPasteClick else onSearchSubmit,
              modifier = Modifier.testTag("video_native_paste_button"),
            ) {
              Icon(
                imageVector = if (searchQuery.isEmpty()) Icons.Outlined.ContentPaste else Icons.Rounded.Search,
                contentDescription = stringResource(R.string.video_btn_paste),
                tint = if (searchQuery.isEmpty()) CinemaTextMuted else CinemaRed,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      if (!searchExpanded) {
        IconButton(
          onClick = { onToggleSearch(true) },
          modifier = Modifier.testTag("vido_search_toggle_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = stringResource(R.string.video_btn_search_yt),
            tint = Color.White,
            modifier = Modifier.size(24.dp),
          )
        }
        IconButton(
          onClick = onRefresh,
          modifier = Modifier.testTag("vido_refresh_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Refresh,
            contentDescription = stringResource(R.string.video_btn_refresh),
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Box {
        IconButton(
          onClick = { showMenu = true },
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
          expanded = showMenu,
          onDismissRequest = { showMenu = false },
          containerColor = CinemaSurface,
        ) {
          DropdownMenuItem(
            text = { Text(stringResource(R.string.video_open_with_account), color = ParchmentText) },
            leadingIcon = { Icon(Icons.Outlined.AccountCircle, null, tint = CinemaRed) },
            onClick = {
              showMenu = false
              onOpenAccount()
            },
          )
          DropdownMenuItem(
            text = { Text(stringResource(R.string.video_btn_pin), color = ParchmentText) },
            leadingIcon = { Icon(Icons.Outlined.AddToHomeScreen, null, tint = WheatGold) },
            onClick = {
              showMenu = false
              onPinShortcut()
            },
          )
          HorizontalDivider(color = CinemaBorder)
          DropdownMenuItem(
            text = { Text(stringResource(R.string.btn_hub_back), color = ParchmentText) },
            leadingIcon = { Icon(Icons.Outlined.Apps, null, tint = ParchmentText) },
            onClick = {
              showMenu = false
              onOpenHub()
            },
          )
        }
      }
    }
  }
}

@Composable
fun VidoCategoryStrip(
  selected: FeedCategory,
  onSelect: (FeedCategory) -> Unit,
) {
  val items = listOf(
    FeedCategory.ALL to R.string.vido_cat_all,
    FeedCategory.SCIENCE to R.string.vido_cat_science,
    FeedCategory.TECH to R.string.vido_cat_tech,
    FeedCategory.DOC to R.string.vido_cat_doc,
    FeedCategory.EDU to R.string.vido_cat_edu,
    FeedCategory.NEWS to R.string.vido_cat_news,
    FeedCategory.MUSIC to R.string.vido_cat_music,
  )

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(CinemaBg)
      .horizontalScroll(rememberScrollState())
      .padding(horizontal = 12.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    items.forEach { (cat, labelRes) ->
      val isSelected = cat == selected
      Surface(
        onClick = { onSelect(cat) },
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) Color.White else CinemaSurfaceAlt,
        modifier = Modifier
          .height(48.dp)
          .padding(vertical = 6.dp)
          .testTag("vido_cat_${cat.labelKey}"),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.padding(horizontal = 14.dp),
        ) {
          Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color.Black else Color.White,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
fun VidoChannelAvatar(
  channel: String,
  sizeDp: Int = 38,
) {
  val bg = remember(channel) { VideoRepository.avatarColorFor(channel) }
  val initials = remember(channel) { VideoRepository.initialsFor(channel) }
  Box(
    modifier = Modifier
      .size(sizeDp.dp)
      .clip(CircleShape)
      .background(bg),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = initials,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.ExtraBold,
      color = Color.White,
      maxLines = 1,
    )
  }
}

@Composable
fun VidoFeedVideoCard(
  video: FeedVideo,
  isLiked: Boolean,
  isWatchLater: Boolean,
  onClick: () -> Unit,
  onToggleLike: () -> Unit,
  onToggleLater: () -> Unit,
  onShare: () -> Unit,
) {
  val inPreview = LocalInspectionMode.current
  var showMenu by remember { mutableStateOf(false) }
  val metaParts = remember(video.videoId, video.views, video.publishedMs) {
    buildList {
      add(video.channel)
      val v = VideoRepository.formatViewsTr(video.views)
      if (v.isNotEmpty()) add("$v izlenme")
      val t = VideoRepository.formatRelativeTr(video.publishedMs)
      if (t.isNotEmpty()) add(t)
    }.joinToString(" • ")
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(CinemaBg)
      .clickable(onClick = onClick)
      .padding(bottom = 14.dp)
      .testTag("vido_feed_card_${video.videoId}"),
  ) {
    // Edge-to-edge crisp 16:9 thumbnail like flagship video streaming apps
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(16f / 9f)
        .background(CinemaSurface),
    ) {
      if (!inPreview) {
        AsyncImage(
          model = video.thumbnailUrl,
          contentDescription = video.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      if (video.isNew) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = CinemaRed,
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(8.dp),
        ) {
          Text(
            text = stringResource(R.string.vido_badge_new),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
    }

    // Metadata row: avatar + 2-line title + single-line channel/views/date + 3-dot menu
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 12.dp, end = 2.dp, top = 10.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      VidoChannelAvatar(channel = video.channel, sizeDp = 38)

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = video.title,
          style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.SemiBold,
            lineHeight = 20.sp,
          ),
          color = Color.White,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = metaParts,
          style = MaterialTheme.typography.bodySmall,
          color = CinemaTextMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Box {
        IconButton(onClick = { showMenu = true }) {
          Icon(
            imageVector = Icons.Outlined.MoreVert,
            contentDescription = stringResource(R.string.cd_video_menu),
            tint = CinemaTextMuted,
            modifier = Modifier.size(20.dp),
          )
        }
        DropdownMenu(
          expanded = showMenu,
          onDismissRequest = { showMenu = false },
          containerColor = CinemaSurface,
        ) {
          DropdownMenuItem(
            text = {
              Text(
                stringResource(if (isLiked) R.string.vido_action_liked else R.string.vido_action_like),
                color = ParchmentText,
              )
            },
            leadingIcon = {
              Icon(
                if (isLiked) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                null,
                tint = if (isLiked) WheatGold else ParchmentText,
              )
            },
            onClick = {
              showMenu = false
              onToggleLike()
            },
          )
          DropdownMenuItem(
            text = {
              Text(
                stringResource(if (isWatchLater) R.string.vido_action_saved else R.string.vido_action_later),
                color = ParchmentText,
              )
            },
            leadingIcon = {
              Icon(Icons.Outlined.WatchLater, null, tint = if (isWatchLater) CinemaRed else ParchmentText)
            },
            onClick = {
              showMenu = false
              onToggleLater()
            },
          )
          DropdownMenuItem(
            text = { Text(stringResource(R.string.video_btn_share), color = ParchmentText) },
            leadingIcon = { Icon(Icons.Outlined.Share, null, tint = ParchmentText) },
            onClick = {
              showMenu = false
              onShare()
            },
          )
        }
      }
    }
  }
}

@Composable
fun VidoFeedSkeletonCard() {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(bottom = 16.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(16f / 9f)
        .background(CinemaSurface),
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(CinemaSurfaceAlt),
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(0.92f)
            .height(14.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(CinemaSurfaceAlt),
        )
        Box(
          modifier = Modifier
            .fillMaxWidth(0.55f)
            .height(12.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(CinemaSurface),
        )
      }
    }
  }
}
