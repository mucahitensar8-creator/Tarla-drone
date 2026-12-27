package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Xml
import androidx.compose.ui.graphics.Color
import java.io.StringReader
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser

enum class FeedCategory(val labelKey: String) {
  ALL("all"),
  SCIENCE("science"),
  TECH("tech"),
  DOC("doc"),
  NEWS("news"),
  MUSIC("music"),
  EDU("edu"),
}

data class ChannelSource(
  val id: String,
  val displayName: String,
  val category: FeedCategory,
)

data class FeedVideo(
  val videoId: String,
  val title: String,
  val channel: String,
  val publishedMs: Long,
  val views: Long,
  val category: FeedCategory,
) {
  val thumbnailUrl: String
    get() = "https://img.youtube.com/vi/$videoId/mqdefault.jpg"

  val isNew: Boolean
    get() = publishedMs > 0L && (System.currentTimeMillis() - publishedMs) < 36L * 3600L * 1000L

  fun toSavedVideo(
    isFavorite: Boolean = false,
    isWatchLater: Boolean = false,
  ): SavedVideo = SavedVideo(
    videoId = videoId,
    title = title,
    channel = channel,
    isFavorite = isFavorite,
    isWatchLater = isWatchLater,
    viewsText = VideoRepository.formatViewsTr(views),
    publishedText = VideoRepository.formatRelativeTr(publishedMs),
    addedAtMs = System.currentTimeMillis(),
  )
}

data class SavedVideo(
  val videoId: String,
  val title: String,
  val channel: String,
  val isFavorite: Boolean = false,
  val isWatchLater: Boolean = false,
  val viewsText: String = "",
  val publishedText: String = "",
  val addedAtMs: Long = System.currentTimeMillis(),
) {
  val thumbnailUrl: String
    get() = "https://img.youtube.com/vi/$videoId/mqdefault.jpg"

  val watchUrl: String
    get() = "https://www.youtube.com/watch?v=$videoId"
}

object VideoRepository {
  private const val PREFS_NAME = "video_player_prefs"
  private const val KEY_HISTORY = "history_json"
  private const val MAX_HISTORY = 40

  private val rawIdRegex = Regex("^[A-Za-z0-9_-]{11}$")
  private val urlIdPatterns = listOf(
    Regex("(?:youtube\\.com/watch\\?(?:.*&)?v=)([A-Za-z0-9_-]{11})"),
    Regex("(?:youtu\\.be/)([A-Za-z0-9_-]{11})"),
    Regex("(?:youtube\\.com/shorts/)([A-Za-z0-9_-]{11})"),
    Regex("(?:youtube\\.com/live/)([A-Za-z0-9_-]{11})"),
    Regex("(?:youtube\\.com/embed/)([A-Za-z0-9_-]{11})"),
    Regex("(?:youtube-nocookie\\.com/embed/)([A-Za-z0-9_-]{11})"),
  )

  // Verified active public YouTube channel IDs serving official Atom XML RSS feeds (zero API key)
  val VERIFIED_CHANNELS = listOf(
    ChannelSource("UCv6jcPwFujuTIwFQ11jt1Yw", "Barış Özcan", FeedCategory.SCIENCE),
    ChannelSource("UCqw-iqD0gEs-V7nMQGFWgJw", "Evrim Ağacı", FeedCategory.SCIENCE),
    ChannelSource("UCDTSUkdlbcgEU-IGH_mHgmw", "Bebar Bilim", FeedCategory.EDU),
    ChannelSource("UCuc935elNjV0vjASg5T47-w", "TRT Belgesel", FeedCategory.DOC),
    ChannelSource("UCWpk9PSGHoJW1hZT4egxTNQ", "Ruhi Çenet", FeedCategory.DOC),
    ChannelSource("UC-gs6ml23jQKvLC86LzpQ0g", "Technopat", FeedCategory.TECH),
    ChannelSource("UC9TDTjbOjFB9jADmPhSAPsw", "NTV", FeedCategory.NEWS),
    ChannelSource("UCR5wZcXtOUka8jTA57flzMg", "netd müzik", FeedCategory.MUSIC),
    ChannelSource("UCsXVk37bltHxD1rDPwtNM8Q", "Kurzgesagt", FeedCategory.EDU),
    ChannelSource("UCHnyfMqiRRG1u-2MsSQLbXA", "Veritasium", FeedCategory.SCIENCE),
    ChannelSource("UCYO_jab_esuFRV4b17AJtAw", "3Blue1Brown", FeedCategory.EDU),
  )

  private val feedCache = mutableMapOf<FeedCategory, Pair<Long, List<FeedVideo>>>()
  private const val CACHE_TTL_MS = 10L * 60L * 1000L

  private val httpClient = OkHttpClient.Builder()
    .connectTimeout(7, TimeUnit.SECONDS)
    .readTimeout(8, TimeUnit.SECONDS)
    .build()

  private val avatarPalette = listOf(
    Color(0xFFE53935),
    Color(0xFF1E88E5),
    Color(0xFF43A047),
    Color(0xFFFB8C00),
    Color(0xFF8E24AA),
    Color(0xFF00ACC1),
    Color(0xFFD81B60),
    Color(0xFF5E35B1),
  )

  fun avatarColorFor(channel: String): Color {
    if (channel.isBlank()) return avatarPalette[0]
    return avatarPalette[abs(channel.hashCode()) % avatarPalette.size]
  }

  fun initialsFor(channel: String): String {
    val words = channel.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return "V"
    if (words.size == 1) return words[0].take(2).uppercase(Locale("tr", "TR"))
    return "${words[0].first()}${words[1].first()}".uppercase(Locale("tr", "TR"))
  }

  fun extractVideoId(rawInput: String): String? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null
    if (rawIdRegex.matches(trimmed)) return trimmed
    for (pattern in urlIdPatterns) {
      val match = pattern.find(trimmed)
      if (match != null) return match.groupValues[1]
    }
    return null
  }

  /**
   * Fetches live videos from official public YouTube Atom XML feeds (zero API key).
   */
  suspend fun fetchFeed(
    category: FeedCategory,
    forceRefresh: Boolean = false,
  ): Result<List<FeedVideo>> = withContext(Dispatchers.IO) {
    val now = System.currentTimeMillis()
    if (!forceRefresh) {
      synchronized(feedCache) {
        val cached = feedCache[category]
        if (cached != null && (now - cached.first) < CACHE_TTL_MS && cached.second.isNotEmpty()) {
          return@withContext Result.success(cached.second)
        }
      }
    }

    val targets = if (category == FeedCategory.ALL) {
      VERIFIED_CHANNELS.take(5)
    } else {
      VERIFIED_CHANNELS.filter { it.category == category }
    }

    val allVideos = coroutineScope {
      targets.map { source ->
        async {
          fetchChannelRss(source, maxItems = if (category == FeedCategory.ALL) 3 else 10)
        }
      }.awaitAll().flatten()
    }

    if (allVideos.isEmpty()) {
      return@withContext Result.failure(IllegalStateException("Akış alınamadı"))
    }

    // Deduplicate and sort newest-first, mixing channels lightly when viewing ALL
    val sorted = allVideos
      .distinctBy { it.videoId }
      .sortedByDescending { it.publishedMs }

    synchronized(feedCache) {
      feedCache[category] = now to sorted
    }
    Result.success(sorted)
  }

  private fun fetchChannelRss(source: ChannelSource, maxItems: Int): List<FeedVideo> {
    return try {
      val url = "https://www.youtube.com/feeds/videos.xml?channel_id=${source.id}"
      val request = Request.Builder()
        .url(url)
        .header("User-Agent", "Mozilla/5.0")
        .build()
      httpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return emptyList()
        val xml = response.body?.string() ?: return emptyList()
        parseAtomFeed(xml, source, maxItems)
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun parseAtomFeed(
    xml: String,
    source: ChannelSource,
    maxItems: Int,
  ): List<FeedVideo> {
    val out = ArrayList<FeedVideo>()
    val parser = Xml.newPullParser()
    parser.setInput(StringReader(xml))

    var inEntry = false
    var currentTag = ""
    var videoId = ""
    var title = ""
    var author = source.displayName
    var publishedMs = 0L
    var views = 0L

    var eventType = parser.eventType
    while (eventType != XmlPullParser.END_DOCUMENT && out.size < maxItems) {
      when (eventType) {
        XmlPullParser.START_TAG -> {
          currentTag = parser.name.orEmpty()
          if (currentTag == "entry") {
            inEntry = true
            videoId = ""
            title = ""
            author = source.displayName
            publishedMs = 0L
            views = 0L
          } else if (inEntry && currentTag == "statistics") {
            views = parser.getAttributeValue(null, "views")?.toLongOrNull() ?: 0L
          }
        }
        XmlPullParser.TEXT -> {
          if (inEntry) {
            val text = parser.text?.trim().orEmpty()
            if (text.isNotEmpty()) {
              when (currentTag) {
                "videoId" -> videoId = text
                "title" -> if (title.isEmpty()) title = text
                "name" -> author = text
                "published" -> publishedMs = parseIsoDate(text)
              }
            }
          }
        }
        XmlPullParser.END_TAG -> {
          val endTag = parser.name.orEmpty()
          if (endTag == "entry" && inEntry) {
            if (rawIdRegex.matches(videoId) && title.isNotBlank()) {
              out.add(
                FeedVideo(
                  videoId = videoId,
                  title = title,
                  channel = author.ifBlank { source.displayName },
                  publishedMs = publishedMs,
                  views = views,
                  category = source.category,
                ),
              )
            }
            inEntry = false
          }
          currentTag = ""
        }
      }
      eventType = parser.next()
    }
    return out
  }

  private fun parseIsoDate(raw: String): Long {
    val clean = raw.replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2")
    val formats = listOf(
      "yyyy-MM-dd'T'HH:mm:ssZ",
      "yyyy-MM-dd'T'HH:mm:ss'Z'",
    )
    for (pattern in formats) {
      try {
        val sdf = SimpleDateFormat(pattern, Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        val parsed = sdf.parse(clean)
        if (parsed != null) return parsed.time
      } catch (_: Exception) {
      }
    }
    return 0L
  }

  fun formatViewsTr(views: Long): String {
    if (views <= 0L) return ""
    return when {
      views >= 1_000_000L -> String.format(Locale("tr", "TR"), "%.1f Mn", views / 1_000_000.0).replace(",0 ", " ")
      views >= 1_000L -> "${views / 1_000L} B"
      else -> views.toString()
    }
  }

  fun formatRelativeTr(publishedMs: Long): String {
    if (publishedMs <= 0L) return ""
    val diffSec = ((System.currentTimeMillis() - publishedMs) / 1000L).coerceAtLeast(0L)
    return when {
      diffSec < 3600L -> {
        val m = (diffSec / 60L).coerceAtLeast(1L)
        "$m dk önce"
      }
      diffSec < 86_400L -> "${diffSec / 3600L} saat önce"
      diffSec < 7L * 86_400L -> "${diffSec / 86_400L} gün önce"
      diffSec < 30L * 86_400L -> "${diffSec / (7L * 86_400L)} hafta önce"
      diffSec < 365L * 86_400L -> "${diffSec / (30L * 86_400L)} ay önce"
      else -> "${diffSec / (365L * 86_400L)} yıl önce"
    }
  }

  /**
   * Fetches real video title & channel name via YouTube's public zero-key oEmbed endpoint.
   */
  suspend fun fetchVideoMetadata(videoId: String): SavedVideo = withContext(Dispatchers.IO) {
    val fallback = SavedVideo(
      videoId = videoId,
      title = "Video ($videoId)",
      channel = "Seyir",
    )
    if (!rawIdRegex.matches(videoId)) return@withContext fallback
    try {
      val encoded = URLEncoder.encode("https://www.youtube.com/watch?v=$videoId", "UTF-8")
      val request = Request.Builder()
        .url("https://www.youtube.com/oembed?url=$encoded&format=json")
        .header("Accept", "application/json")
        .build()
      httpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@withContext fallback
        val body = response.body?.string() ?: return@withContext fallback
        val json = JSONObject(body)
        val title = json.optString("title").trim().ifEmpty { fallback.title }
        val author = json.optString("author_name").trim().ifEmpty { fallback.channel }
        SavedVideo(
          videoId = videoId,
          title = title,
          channel = author,
        )
      }
    } catch (_: Exception) {
      fallback
    }
  }

  fun buildEmbedHtml(videoId: String): String {
    val safeId = if (rawIdRegex.matches(videoId)) videoId else ""
    return """
      <!DOCTYPE html>
      <html>
      <head>
        <meta charset="utf-8" />
        <meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no" />
        <style>
          html, body {
            margin: 0;
            padding: 0;
            width: 100%;
            height: 100%;
            background: #000;
            overflow: hidden;
          }
          iframe {
            border: 0;
            width: 100%;
            height: 100%;
            display: block;
          }
        </style>
      </head>
      <body>
        <iframe
          id="ytplayer"
          src="https://www.youtube.com/embed/$safeId?playsinline=1&amp;rel=0&amp;fs=1&amp;autoplay=1&amp;enablejsapi=1&amp;origin=https://www.youtube.com"
          title="Seyir Player"
          allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; fullscreen"
          referrerpolicy="strict-origin-when-cross-origin"
          allowfullscreen>
        </iframe>
      </body>
      </html>
    """.trimIndent()
  }

  fun openExternalVideo(context: Context, videoId: String) {
    val safeId = if (rawIdRegex.matches(videoId)) videoId else return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$safeId"))
    context.startActivity(intent)
  }

  fun loadHistory(context: Context): List<SavedVideo> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
    return try {
      val arr = JSONArray(raw)
      val out = ArrayList<SavedVideo>(arr.length())
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        val id = obj.optString("id")
        if (!rawIdRegex.matches(id)) continue
        out.add(
          SavedVideo(
            videoId = id,
            title = obj.optString("title", "Video ($id)"),
            channel = obj.optString("channel", "Seyir"),
            isFavorite = obj.optBoolean("fav", false),
            isWatchLater = obj.optBoolean("later", false),
            viewsText = obj.optString("views", ""),
            publishedText = obj.optString("pub", ""),
            addedAtMs = obj.optLong("ts", 0L),
          ),
        )
      }
      out
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun saveHistory(context: Context, videos: List<SavedVideo>) {
    val pinned = videos.filter { it.isFavorite || it.isWatchLater }
    val recents = videos.filterNot { it.isFavorite || it.isWatchLater }.take(MAX_HISTORY)
    val trimmed = (pinned + recents).distinctBy { it.videoId }.sortedByDescending { it.addedAtMs }
    val arr = JSONArray()
    for (v in trimmed) {
      arr.put(
        JSONObject()
          .put("id", v.videoId)
          .put("title", v.title)
          .put("channel", v.channel)
          .put("fav", v.isFavorite)
          .put("later", v.isWatchLater)
          .put("views", v.viewsText)
          .put("pub", v.publishedText)
          .put("ts", v.addedAtMs),
      )
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_HISTORY, arr.toString())
      .apply()
  }
}
