package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class SavedVideo(
  val videoId: String,
  val title: String,
  val channel: String,
  val isFavorite: Boolean = false,
  val addedAtMs: Long = System.currentTimeMillis(),
) {
  val thumbnailUrl: String
    get() = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

  val watchUrl: String
    get() = "https://www.youtube.com/watch?v=$videoId"
}

object VideoRepository {
  private const val PREFS_NAME = "video_player_prefs"
  private const val KEY_HISTORY = "history_json"
  private const val MAX_HISTORY = 30

  private val rawIdRegex = Regex("^[A-Za-z0-9_-]{11}$")
  private val urlIdPatterns = listOf(
    Regex("(?:youtube\\.com/watch\\?(?:.*&)?v=)([A-Za-z0-9_-]{11})"),
    Regex("(?:youtu\\.be/)([A-Za-z0-9_-]{11})"),
    Regex("(?:youtube\\.com/shorts/)([A-Za-z0-9_-]{11})"),
    Regex("(?:youtube\\.com/live/)([A-Za-z0-9_-]{11})"),
    Regex("(?:youtube\\.com/embed/)([A-Za-z0-9_-]{11})"),
    Regex("(?:youtube-nocookie\\.com/embed/)([A-Za-z0-9_-]{11})"),
  )

  private val httpClient = OkHttpClient.Builder()
    .connectTimeout(7, TimeUnit.SECONDS)
    .readTimeout(7, TimeUnit.SECONDS)
    .build()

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
   * Fetches real video title & channel name via YouTube's public zero-key oEmbed endpoint.
   */
  suspend fun fetchVideoMetadata(videoId: String): SavedVideo = withContext(Dispatchers.IO) {
    val fallback = SavedVideo(
      videoId = videoId,
      title = "YouTube ($videoId)",
      channel = "YouTube",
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
          title="YouTube video player"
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

  fun openExternalSearch(context: Context, query: String) {
    val encoded = URLEncoder.encode(query.trim(), "UTF-8")
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com/results?search_query=$encoded"))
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
            title = obj.optString("title", "YouTube ($id)"),
            channel = obj.optString("channel", "YouTube"),
            isFavorite = obj.optBoolean("fav", false),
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
    val favorites = videos.filter { it.isFavorite }
    val recents = videos.filterNot { it.isFavorite }.take(MAX_HISTORY)
    val trimmed = (favorites + recents).sortedByDescending { it.addedAtMs }
    val arr = JSONArray()
    for (v in trimmed) {
      arr.put(
        JSONObject()
          .put("id", v.videoId)
          .put("title", v.title)
          .put("channel", v.channel)
          .put("fav", v.isFavorite)
          .put("ts", v.addedAtMs),
      )
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_HISTORY, arr.toString())
      .apply()
  }
}
