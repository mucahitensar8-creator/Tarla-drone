package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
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
import com.example.data.VideoRepository
import com.example.ui.theme.CinemaBg
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.WheatGold

@Composable
fun VidoShortsPager(
  videos: List<FeedVideo>,
  isLoading: Boolean,
  likedIds: Set<String>,
  laterIds: Set<String>,
  onWatch: (FeedVideo) -> Unit,
  onToggleLike: (FeedVideo) -> Unit,
  onToggleLater: (FeedVideo) -> Unit,
  onShare: (FeedVideo) -> Unit,
  onRetry: () -> Unit,
) {
  val inPreview = LocalInspectionMode.current

  if (videos.isEmpty()) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(CinemaBg),
      contentAlignment = Alignment.Center,
    ) {
      if (isLoading) {
        CircularProgressIndicator(color = CinemaRed)
      } else {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.padding(24.dp),
        ) {
          Text(
            text = stringResource(R.string.vido_feed_error),
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
          )
          Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = CinemaRed),
          ) {
            Text(stringResource(R.string.video_retry))
          }
        }
      }
    }
    return
  }

  val pagerState = rememberPagerState(pageCount = { videos.size })

  VerticalPager(
    state = pagerState,
    beyondViewportPageCount = 0,
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black)
      .testTag("vido_shorts_pager"),
  ) { page ->
    val item = videos[page]
    val liked = item.videoId in likedIds
    val saved = item.videoId in laterIds

    Box(modifier = Modifier.fillMaxSize()) {
      // Full-bleed atmospheric thumbnail backdrop
      if (!inPreview) {
        AsyncImage(
          model = item.thumbnailUrl,
          contentDescription = item.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }

      // Rich cinematic gradient scrim
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              0f to Color.Black.copy(alpha = 0.55f),
              0.38f to Color.Black.copy(alpha = 0.25f),
              0.68f to Color.Black.copy(alpha = 0.72f),
              1f to Color.Black.copy(alpha = 0.94f),
            ),
          ),
      )

      // Top reel pill indicator
      Row(
        modifier = Modifier
          .align(Alignment.TopStart)
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = CinemaRed.copy(alpha = 0.90f),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Rounded.Bolt, null, tint = Color.White, modifier = Modifier.size(14.dp))
            Text(
              text = stringResource(R.string.vido_nav_shorts),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
            )
          }
        }
        Text(
          text = stringResource(R.string.vido_swipe_hint),
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.78f),
        )
      }

      // Centered play button
      Surface(
        onClick = { onWatch(item) },
        shape = CircleShape,
        color = CinemaRed.copy(alpha = 0.92f),
        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.75f)),
        modifier = Modifier
          .align(Alignment.Center)
          .size(72.dp)
          .testTag("vido_short_play_$page"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = stringResource(R.string.vido_watch_now),
            tint = Color.White,
            modifier = Modifier.size(40.dp),
          )
        }
      }

      // Right floating action rail
      Column(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(end = 12.dp, bottom = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        ShortRailAction(
          icon = if (liked) Icons.Rounded.Star else Icons.Outlined.StarOutline,
          label = stringResource(R.string.vido_action_like),
          tint = if (liked) WheatGold else Color.White,
          onClick = { onToggleLike(item) },
        )
        ShortRailAction(
          icon = if (saved) Icons.Rounded.WatchLater else Icons.Outlined.WatchLater,
          label = stringResource(R.string.vido_action_later),
          tint = if (saved) CinemaRed else Color.White,
          onClick = { onToggleLater(item) },
        )
        ShortRailAction(
          icon = Icons.Outlined.Share,
          label = stringResource(R.string.video_btn_share),
          tint = Color.White,
          onClick = { onShare(item) },
        )
      }

      // Bottom-left metadata & Watch button
      Column(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .fillMaxWidth()
          .padding(start = 16.dp, end = 82.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          VidoChannelAvatar(channel = item.channel, sizeDp = 38)
          Column {
            Text(
              text = item.channel,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              maxLines = 1,
            )
            val meta = remember(item.videoId, item.views, item.publishedMs) {
              buildList {
                val v = VideoRepository.formatViewsTr(item.views)
                if (v.isNotEmpty()) add("$v izlenme")
                val d = VideoRepository.formatRelativeTr(item.publishedMs)
                if (d.isNotEmpty()) add(d)
              }.joinToString(" • ")
            }
            if (meta.isNotEmpty()) {
              Text(text = meta, style = MaterialTheme.typography.labelSmall, color = CinemaTextMuted)
            }
          }
        }
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            lineHeight = 22.sp,
          ),
          color = Color.White,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Button(
          onClick = { onWatch(item) },
          shape = RoundedCornerShape(22.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
          modifier = Modifier.height(48.dp),
        ) {
          Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
          Text(
            text = stringResource(R.string.vido_watch_now),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = 4.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ShortRailAction(
  icon: ImageVector,
  label: String,
  tint: Color,
  onClick: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Surface(
      onClick = onClick,
      shape = CircleShape,
      color = Color.Black.copy(alpha = 0.52f),
      modifier = Modifier.size(48.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
      }
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = Color.White,
      maxLines = 1,
    )
  }
}
