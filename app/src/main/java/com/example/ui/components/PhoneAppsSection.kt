package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.ForestPanelBorder
import com.example.ui.theme.ForestSurface
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SageMuted
import com.example.ui.theme.TileCalcGreen
import com.example.ui.theme.TileCalendarTeal
import com.example.ui.theme.TileCameraRed
import com.example.ui.theme.TileClockPurple
import com.example.ui.theme.TileContactsOrange
import com.example.ui.theme.TileFacebook
import com.example.ui.theme.TileFolderBg
import com.example.ui.theme.TileGalaxyStore
import com.example.ui.theme.TileGalleryPink
import com.example.ui.theme.TileGoogleBlue
import com.example.ui.theme.TileMessagesBlue
import com.example.ui.theme.TileMessenger
import com.example.ui.theme.TileMicrosoft
import com.example.ui.theme.TileNetflixBg
import com.example.ui.theme.TileNetflixRed
import com.example.ui.theme.TilePhoneGreen
import com.example.ui.theme.TilePlayStore
import com.example.ui.theme.TileRecorderCrimson
import com.example.ui.theme.TileSamsungBlue
import com.example.ui.theme.TileSettingsSlate
import com.example.ui.theme.TileYtMusicRed

private data class PhoneAppShortcut(
  val id: String,
  @StringRes val labelRes: Int,
  val icon: ImageVector,
  val tileColor: Color,
  val iconTint: Color = Color.White,
  val packages: List<String> = emptyList(),
  val actionFallback: String? = null,
  val categoryFallback: String? = null,
  val dataUriFallback: String? = null,
  val webFallback: String? = null,
  val folderItems: List<PhoneAppShortcut> = emptyList(),
)

private val samsungFolderApps = listOf(
  PhoneAppShortcut(
    id = "samsung_members_in_folder",
    labelRes = R.string.shortcut_samsung_members,
    icon = Icons.Rounded.Star,
    tileColor = TileSamsungBlue,
    packages = listOf("com.samsung.android.voc", "com.samsung.android.members"),
  ),
  PhoneAppShortcut(
    id = "galaxy_store_in_folder",
    labelRes = R.string.shortcut_galaxy_store,
    icon = Icons.Rounded.ShoppingBag,
    tileColor = TileGalaxyStore,
    packages = listOf("com.sec.android.app.samsungapps"),
  ),
  PhoneAppShortcut(
    id = "samsung_internet",
    labelRes = R.string.shortcut_samsung_internet,
    icon = Icons.Rounded.Language,
    tileColor = TileClockPurple,
    packages = listOf("com.sec.android.app.sbrowser"),
    webFallback = "https://www.samsung.com",
  ),
  PhoneAppShortcut(
    id = "samsung_notes",
    labelRes = R.string.shortcut_samsung_notes,
    icon = Icons.Rounded.NoteAlt,
    tileColor = TileContactsOrange,
    packages = listOf("com.samsung.android.app.notes"),
  ),
  PhoneAppShortcut(
    id = "samsung_shop",
    labelRes = R.string.shortcut_samsung_shop,
    icon = Icons.Rounded.Storefront,
    tileColor = TileSamsungBlue,
    packages = listOf("com.samsung.ecomm.global.in", "com.samsung.ecomm"),
    webFallback = "https://www.samsung.com/tr/",
  ),
)

private val googleFolderApps = listOf(
  PhoneAppShortcut(
    id = "google_search",
    labelRes = R.string.shortcut_google_search,
    icon = Icons.Rounded.Search,
    tileColor = TileGoogleBlue,
    packages = listOf("com.google.android.googlequicksearchbox"),
    webFallback = "https://www.google.com",
  ),
  PhoneAppShortcut(
    id = "chrome",
    labelRes = R.string.shortcut_chrome,
    icon = Icons.Rounded.Public,
    tileColor = TilePlayStore,
    packages = listOf("com.android.chrome"),
    webFallback = "https://www.google.com",
  ),
  PhoneAppShortcut(
    id = "youtube",
    labelRes = R.string.shortcut_youtube,
    icon = Icons.Rounded.SmartDisplay,
    tileColor = TileYtMusicRed,
    packages = listOf("com.google.android.youtube"),
    webFallback = "https://m.youtube.com",
  ),
  PhoneAppShortcut(
    id = "gmail",
    labelRes = R.string.shortcut_gmail,
    icon = Icons.Rounded.Email,
    tileColor = TileCameraRed,
    packages = listOf("com.google.android.gm"),
    webFallback = "https://mail.google.com",
  ),
  PhoneAppShortcut(
    id = "maps",
    labelRes = R.string.shortcut_maps,
    icon = Icons.Rounded.Map,
    tileColor = TilePhoneGreen,
    packages = listOf("com.google.android.apps.maps"),
    webFallback = "https://maps.google.com",
  ),
  PhoneAppShortcut(
    id = "drive",
    labelRes = R.string.shortcut_drive,
    icon = Icons.Rounded.CloudDone,
    tileColor = TileGoogleBlue,
    packages = listOf("com.google.android.apps.docs"),
    webFallback = "https://drive.google.com",
  ),
  PhoneAppShortcut(
    id = "photos",
    labelRes = R.string.shortcut_photos,
    icon = Icons.Rounded.PhotoLibrary,
    tileColor = TileContactsOrange,
    packages = listOf("com.google.android.apps.photos"),
    webFallback = "https://photos.google.com",
  ),
  PhoneAppShortcut(
    id = "meet",
    labelRes = R.string.shortcut_meet,
    icon = Icons.Rounded.VideoCall,
    tileColor = TileCalendarTeal,
    packages = listOf("com.google.android.apps.tachyon"),
    webFallback = "https://meet.google.com",
  ),
)

private val microsoftFolderApps = listOf(
  PhoneAppShortcut(
    id = "outlook",
    labelRes = R.string.shortcut_outlook,
    icon = Icons.Rounded.Email,
    tileColor = TileMicrosoft,
    packages = listOf("com.microsoft.office.outlook"),
    webFallback = "https://outlook.live.com",
  ),
  PhoneAppShortcut(
    id = "onedrive",
    labelRes = R.string.shortcut_onedrive,
    icon = Icons.Rounded.Cloud,
    tileColor = TileMessenger,
    packages = listOf("com.microsoft.skydrive"),
    webFallback = "https://onedrive.live.com",
  ),
  PhoneAppShortcut(
    id = "linkedin",
    labelRes = R.string.shortcut_linkedin,
    icon = Icons.Rounded.Work,
    tileColor = TileSamsungBlue,
    packages = listOf("com.linkedin.android"),
    webFallback = "https://www.linkedin.com",
  ),
  PhoneAppShortcut(
    id = "m365",
    labelRes = R.string.shortcut_m365,
    icon = Icons.Rounded.Description,
    tileColor = TileClockPurple,
    packages = listOf("com.microsoft.office.officehubrow"),
    webFallback = "https://www.office.com",
  ),
)

private val homeScreenShortcuts = listOf(
  PhoneAppShortcut(
    id = "messenger",
    labelRes = R.string.shortcut_messenger,
    icon = Icons.AutoMirrored.Rounded.Chat,
    tileColor = TileMessenger,
    packages = listOf("com.facebook.orca"),
    webFallback = "https://www.messenger.com",
  ),
  PhoneAppShortcut(
    id = "samsung_folder",
    labelRes = R.string.shortcut_samsung,
    icon = Icons.Rounded.Smartphone,
    tileColor = TileFolderBg,
    iconTint = ParchmentText,
    folderItems = samsungFolderApps,
  ),
  PhoneAppShortcut(
    id = "google_folder",
    labelRes = R.string.shortcut_google,
    icon = Icons.Rounded.Apps,
    tileColor = TileFolderBg,
    iconTint = ParchmentText,
    folderItems = googleFolderApps,
  ),
  PhoneAppShortcut(
    id = "microsoft_folder",
    labelRes = R.string.shortcut_microsoft,
    icon = Icons.Rounded.Business,
    tileColor = TileFolderBg,
    iconTint = ParchmentText,
    folderItems = microsoftFolderApps,
  ),
  PhoneAppShortcut(
    id = "play_store",
    labelRes = R.string.shortcut_play_store,
    icon = Icons.Rounded.PlayArrow,
    tileColor = TilePlayStore,
    packages = listOf("com.android.vending"),
    categoryFallback = Intent.CATEGORY_APP_MARKET,
    dataUriFallback = "market://search?q=",
  ),
  PhoneAppShortcut(
    id = "samsung_members",
    labelRes = R.string.shortcut_samsung_members,
    icon = Icons.Rounded.Star,
    tileColor = TileSamsungBlue,
    packages = listOf("com.samsung.android.voc", "com.samsung.android.members"),
    webFallback = "https://www.samsung.com/tr/apps/samsung-members/",
  ),
  PhoneAppShortcut(
    id = "galaxy_store",
    labelRes = R.string.shortcut_galaxy_store,
    icon = Icons.Rounded.ShoppingBag,
    tileColor = TileGalaxyStore,
    packages = listOf("com.sec.android.app.samsungapps"),
    webFallback = "https://galaxystore.samsung.com",
  ),
  PhoneAppShortcut(
    id = "facebook",
    labelRes = R.string.shortcut_facebook,
    icon = Icons.Rounded.Forum,
    tileColor = TileFacebook,
    packages = listOf("com.facebook.katana"),
    webFallback = "https://m.facebook.com",
  ),
  PhoneAppShortcut(
    id = "netflix",
    labelRes = R.string.shortcut_netflix,
    icon = Icons.Rounded.PlayArrow,
    tileColor = TileNetflixBg,
    iconTint = TileNetflixRed,
    packages = listOf("com.netflix.mediaclient"),
    webFallback = "https://www.netflix.com",
  ),
  PhoneAppShortcut(
    id = "phone",
    labelRes = R.string.shortcut_phone,
    icon = Icons.Rounded.Call,
    tileColor = TilePhoneGreen,
    actionFallback = Intent.ACTION_DIAL,
  ),
  PhoneAppShortcut(
    id = "messages",
    labelRes = R.string.shortcut_messages,
    icon = Icons.AutoMirrored.Rounded.Message,
    tileColor = TileMessagesBlue,
    packages = listOf("com.samsung.android.messaging", "com.google.android.apps.messaging"),
    categoryFallback = Intent.CATEGORY_APP_MESSAGING,
    dataUriFallback = "sms:",
  ),
  PhoneAppShortcut(
    id = "camera",
    labelRes = R.string.shortcut_camera,
    icon = Icons.Rounded.CameraAlt,
    tileColor = TileCameraRed,
    actionFallback = MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA,
  ),
  PhoneAppShortcut(
    id = "gallery",
    labelRes = R.string.shortcut_gallery,
    icon = Icons.Rounded.PhotoLibrary,
    tileColor = TileGalleryPink,
    packages = listOf("com.sec.android.gallery3d", "com.google.android.apps.photos"),
    categoryFallback = Intent.CATEGORY_APP_GALLERY,
  ),
  PhoneAppShortcut(
    id = "clock",
    labelRes = R.string.shortcut_clock,
    icon = Icons.Rounded.Schedule,
    tileColor = TileClockPurple,
    packages = listOf("com.sec.android.app.clockpackage", "com.google.android.deskclock"),
    actionFallback = AlarmClock.ACTION_SHOW_ALARMS,
  ),
  PhoneAppShortcut(
    id = "contacts",
    labelRes = R.string.shortcut_contacts,
    icon = Icons.Rounded.Contacts,
    tileColor = TileContactsOrange,
    packages = listOf("com.samsung.android.app.contacts", "com.google.android.contacts"),
    categoryFallback = Intent.CATEGORY_APP_CONTACTS,
  ),
  PhoneAppShortcut(
    id = "settings",
    labelRes = R.string.shortcut_settings,
    icon = Icons.Rounded.Settings,
    tileColor = TileSettingsSlate,
    actionFallback = Settings.ACTION_SETTINGS,
  ),
  PhoneAppShortcut(
    id = "calendar",
    labelRes = R.string.shortcut_calendar,
    icon = Icons.Rounded.CalendarMonth,
    tileColor = TileCalendarTeal,
    packages = listOf("com.samsung.android.calendar", "com.google.android.calendar"),
    categoryFallback = Intent.CATEGORY_APP_CALENDAR,
  ),
  PhoneAppShortcut(
    id = "calculator",
    labelRes = R.string.shortcut_calculator,
    icon = Icons.Rounded.Calculate,
    tileColor = TileCalcGreen,
    packages = listOf("com.sec.android.app.popupcalculator", "com.google.android.calculator"),
    categoryFallback = Intent.CATEGORY_APP_CALCULATOR,
  ),
  PhoneAppShortcut(
    id = "recorder",
    labelRes = R.string.shortcut_recorder,
    icon = Icons.Rounded.Mic,
    tileColor = TileRecorderCrimson,
    packages = listOf("com.sec.android.app.voicenote", "com.google.android.apps.recorder"),
    actionFallback = MediaStore.Audio.Media.RECORD_SOUND_ACTION,
  ),
  PhoneAppShortcut(
    id = "yt_music",
    labelRes = R.string.shortcut_yt_music,
    icon = Icons.Rounded.MusicNote,
    tileColor = TileYtMusicRed,
    packages = listOf("com.google.android.apps.youtube.music"),
    webFallback = "https://music.youtube.com",
  ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneAppsSection(
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var openFolder by remember { mutableStateOf<PhoneAppShortcut?>(null) }

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = ForestSurface,
    border = BorderStroke(1.dp, ForestPanelBorder),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = stringResource(R.string.hub_phone_apps_title),
          style = MaterialTheme.typography.titleLarge,
          color = ParchmentText,
        )
        Text(
          text = stringResource(R.string.hub_phone_apps_subtitle),
          style = MaterialTheme.typography.bodySmall,
          color = SageMuted,
        )
      }

      ShortcutGrid(
        items = homeScreenShortcuts,
        onItemClick = { item ->
          if (item.folderItems.isNotEmpty()) {
            openFolder = item
          } else {
            launchPhoneApp(context, item)
          }
        },
      )
    }
  }

  val activeFolder = openFolder
  if (activeFolder != null) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { openFolder = null },
      sheetState = sheetState,
      containerColor = ForestSurface,
      contentColor = ParchmentText,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Folder,
            contentDescription = null,
            tint = ParchmentText,
            modifier = Modifier.size(24.dp),
          )
          Column {
            Text(
              text = stringResource(activeFolder.labelRes),
              style = MaterialTheme.typography.titleLarge,
              color = ParchmentText,
            )
            Text(
              text = stringResource(R.string.shortcut_folder_hint),
              style = MaterialTheme.typography.bodySmall,
              color = SageMuted,
            )
          }
        }

        ShortcutGrid(
          items = activeFolder.folderItems,
          onItemClick = { subItem ->
            openFolder = null
            launchPhoneApp(context, subItem)
          },
        )
      }
    }
  }
}

@Composable
private fun ShortcutGrid(
  items: List<PhoneAppShortcut>,
  onItemClick: (PhoneAppShortcut) -> Unit,
) {
  val rows = remember(items) { items.chunked(4) }
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    rows.forEach { rowItems ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        rowItems.forEach { item ->
          ShortcutTile(
            item = item,
            onClick = { onItemClick(item) },
            modifier = Modifier.weight(1f),
          )
        }
        repeat(4 - rowItems.size) {
          Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun ShortcutTile(
  item: PhoneAppShortcut,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val label = stringResource(item.labelRes)
  val isFolder = item.folderItems.isNotEmpty()

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 8.dp, horizontal = 2.dp)
      .testTag("shortcut_${item.id}"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier = Modifier
        .size(54.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(item.tileColor),
      contentAlignment = Alignment.Center,
    ) {
      if (isFolder) {
        FolderMiniPreview(items = item.folderItems)
      } else {
        Icon(
          imageVector = item.icon,
          contentDescription = label,
          tint = item.iconTint,
          modifier = Modifier.size(28.dp),
        )
      }
    }

    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = ParchmentText,
      textAlign = TextAlign.Center,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
private fun FolderMiniPreview(
  items: List<PhoneAppShortcut>,
) {
  val previewItems = remember(items) { items.take(4) }
  Column(
    modifier = Modifier
      .size(40.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(ForestDeep.copy(alpha = 0.35f))
      .padding(5.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    previewItems.chunked(2).forEach { row ->
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        row.forEach { mini ->
          Box(
            modifier = Modifier
              .size(13.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(mini.tileColor),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = mini.icon,
              contentDescription = null,
              tint = mini.iconTint,
              modifier = Modifier.size(9.dp),
            )
          }
        }
      }
    }
  }
}

private fun launchPhoneApp(context: Context, item: PhoneAppShortcut) {
  val pm = context.packageManager

  // 1. Try explicit package names first.
  for (pkg in item.packages) {
    val intent = pm.getLaunchIntentForPackage(pkg)
    if (intent != null) {
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      if (tryStart(context, intent)) return
    }
  }

  // 2. Try standard Android app category selector.
  if (item.categoryFallback != null) {
    val selector = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, item.categoryFallback)
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (tryStart(context, selector)) return
  }

  // 3. Try standard implicit action (Dialer, Camera, Settings, Alarms, Recorder).
  if (item.actionFallback != null) {
    val actionIntent = Intent(item.actionFallback).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (tryStart(context, actionIntent)) return
  }

  // 4. Try URI fallback (sms:, market://).
  if (item.dataUriFallback != null) {
    val uriIntent = Intent(Intent.ACTION_VIEW, Uri.parse(item.dataUriFallback))
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (tryStart(context, uriIntent)) return
  }

  // 5. Try web fallback (Messenger, Facebook, Netflix, YT Music, Google/MS web apps).
  if (item.webFallback != null) {
    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(item.webFallback))
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (tryStart(context, webIntent)) return
  }

  val label = context.getString(item.labelRes)
  Toast.makeText(
    context,
    context.getString(R.string.shortcut_not_found, label),
    Toast.LENGTH_SHORT,
  ).show()
}

private fun tryStart(context: Context, intent: Intent): Boolean {
  return try {
    context.startActivity(intent)
    true
  } catch (_: ActivityNotFoundException) {
    false
  } catch (_: SecurityException) {
    false
  }
}
