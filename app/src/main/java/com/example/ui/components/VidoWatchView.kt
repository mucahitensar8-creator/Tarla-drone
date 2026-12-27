package com.example.ui.components

import android.view.View
import android.webkit.WebChromeClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.FeedVideo
import com.example.data.SavedVideo
import com.example.data.VideoRepository
import com.example.ui.theme.CinemaBg
import com.example.ui.theme.CinemaBorder
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinemaSurface
import com.example.ui.theme.CinemaSurfaceAlt
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.WheatGold

@Composable
fun VidoWatchView(
  video: SavedVideo,
  loadingMeta: Boolean,
  upNext: List<FeedVideo>,
  onMinimize: () -> Unit,
  onClose: () -> Unit,
  onToggleLike: () -> Unit,
  onToggleWatchLater: () -> Unit,
  onShare: () -> Unit,
  onOpenExternal: () -> Unit,
  onSelectUpNext: (FeedVideo) -> Unit,
  onEnterFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit,
  onExitFullscreen: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val inPreview = LocalInspectionMode.current
  val statsLine = buildList {
    if (video.viewsText.isNotBlank()) add("${video.viewsText} izlenme")
    if (video.publishedText.isNotBlank()) add(video.publishedText)
  }.joinToString(" • ")

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(CinemaBg),
  ) {
    // Pinned 16:9 hardware-accelerated player with minimize/close bar overlay controls
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(16f / 9f)
        .background(Color.Black),
    ) {
      YouTubeEmbedPlayer(
        videoId = video.videoId,
        onEnterFullscreen = onEnterFullscreen,
        onExitFullscreen = onExitFullscreen,
        modifier = Modifier
          .fillMaxSize()
          .testTag("video_iframe_player"),
      )

      // Top-left minimize & top-right close floating buttons (clean touch targets)
      Row(
        modifier = Modifier
          .align(Alignment.TopStart)
          .fillMaxWidth()
          .padding(6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          onClick = onMinimize,
          shape = RoundedCornerShape(24.dp),
          color = Color.Black.copy(alpha = 0.56f),
          modifier = Modifier
            .size(48.dp)
            .testTag("vido_watch_minimize"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.KeyboardArrowDown,
              contentDescription = stringResource(R.string.vido_action_minimize),
              tint = Color.White,
              modifier = Modifier.size(26.dp),
            )
          }
        }
        Surface(
          onClick = onClose,
          shape = RoundedCornerShape(24.dp),
          color = Color.Black.copy(alpha = 0.56f),
          modifier = Modifier
            .size(48.dp)
            .testTag("video_close_player_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = stringResource(R.string.video_btn_close_player),
              tint = Color.White,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      // Title, stats, channel row & action pills
      item(key = "watch_header") {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = if (loadingMeta && video.title.startsWith("Video (")) {
              stringResource(R.string.video_loading_title)
            } else {
              video.title
            },
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              lineHeight = 23.sp,
            ),
            color = Color.White,
          )

          if (statsLine.isNotEmpty()) {
            Text(
              text = statsLine,
              style = MaterialTheme.typography.bodySmall,
              color = CinemaTextMuted,
            )
          }

          // Channel row
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            VidoChannelAvatar(channel = video.channel, sizeDp = 40)
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = video.channel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = stringResource(R.string.mode_video_player),
                style = MaterialTheme.typography.labelSmall,
                color = CinemaTextMuted,
              )
            }
            Surface(
              onClick = onToggleLike,
              shape = RoundedCornerShape(22.dp),
              color = if (video.isFavorite) CinemaSurfaceAlt else Color.White,
              modifier = Modifier
                .height(48.dp)
                .padding(vertical = 4.dp)
                .testTag("video_active_fav_button"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 14.dp),
              ) {
                Icon(
                  imageVector = if (video.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                  contentDescription = null,
                  tint = if (video.isFavorite) WheatGold else Color.Black,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = stringResource(if (video.isFavorite) R.string.vido_action_liked else R.string.vido_action_like),
                  style = MaterialTheme.typography.labelLarge,
                  color = if (video.isFavorite) Color.White else Color.Black,
                )
              }
            }
          }

          // Flagship horizontal action pill bar
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            WatchActionPill(
              icon = if (video.isWatchLater) Icons.Rounded.WatchLater else Icons.Outlined.WatchLater,
              label = stringResource(if (video.isWatchLater) R.string.vido_action_saved else R.string.vido_action_later),
              tint = if (video.isWatchLater) CinemaRed else Color.White,
              testTag = "vido_watch_later_button",
              onClick = onToggleWatchLater,
            )
            WatchActionPill(
              icon = Icons.Outlined.Share,
              label = stringResource(R.string.video_btn_share),
              tint = Color.White,
              testTag = "video_active_share_button",
              onClick = onShare,
            )
            WatchActionPill(
              icon = Icons.AutoMirrored.Rounded.OpenInNew,
              label = stringResource(R.string.video_btn_open_yt),
              tint = CinemaRed,
              testTag = "video_open_external_button",
              onClick = onOpenExternal,
            )
            WatchActionPill(
              icon = Icons.Rounded.KeyboardArrowDown,
              label = stringResource(R.string.vido_action_minimize),
              tint = Color.White,
              testTag = "vido_watch_minimize_pill",
              onClick = onMinimize,
            )
          }

          Text(
            text = stringResource(R.string.video_embed_hint),
            style = MaterialTheme.typography.labelSmall,
            color = CinemaTextMuted.copy(alpha = 0.78f),
          )
        }
      }

      if (upNext.isNotEmpty()) {
        item(key = "up_next_header") {
          HorizontalDivider(color = CinemaBorder)
          Text(
            text = stringResource(R.string.vido_up_next),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          )
        }

        items(upNext, key = { "next_${it.videoId}" }) { item ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onSelectUpNext(item) }
              .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Box(
              modifier = Modifier
                .width(136.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(CinemaSurface),
              contentAlignment = Alignment.Center,
            ) {
              if (!inPreview) {
                AsyncImage(
                  model = item.thumbnailUrl,
                  contentDescription = item.title,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              val sub = buildList {
                add(item.channel)
                val v = VideoRepository.formatViewsTr(item.views)
                if (v.isNotEmpty()) add(v)
              }.joinToString(" • ")
              Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = CinemaTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WatchActionPill(
  icon: ImageVector,
  label: String,
  tint: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(22.dp),
    color = CinemaSurfaceAlt,
    border = BorderStroke(1.dp, CinemaBorder),
    modifier = Modifier
      .height(48.dp)
      .padding(vertical = 4.dp)
      .testTag(testTag),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.padding(horizontal = 14.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun VidoMiniPlayerBar(
  video: SavedVideo,
  onExpand: () -> Unit,
  onClose: () -> Unit,
) {
  val inPreview = LocalInspectionMode.current
  Surface(
    onClick = onExpand,
    color = CinemaSurface,
    border = BorderStroke(1.dp, CinemaBorder),
    modifier = Modifier
      .fillMaxWidth()
      .height(62.dp)
      .testTag("vido_mini_player"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(start = 8.dp, end = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .width(82.dp)
          .height(46.dp)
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

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(1.dp),
      ) {
        Text(
          text = video.title,
          style = MaterialTheme.typography.labelLarge,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = video.channel,
          style = MaterialTheme.typography.labelSmall,
          color = CinemaTextMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      IconButton(onClick = onExpand) {
        Icon(
          imageVector = Icons.Rounded.PlayArrow,
          contentDescription = stringResource(R.string.vido_mini_expand),
          tint = Color.White,
          modifier = Modifier.size(26.dp),
        )
      }
      IconButton(onClick = onClose) {
        Icon(
          imageVector = Icons.Outlined.Close,
          contentDescription = stringResource(R.string.vido_mini_close),
          tint = CinemaTextMuted,
          modifier = Modifier.size(22.dp),
        )
      }
    }
  }
}
