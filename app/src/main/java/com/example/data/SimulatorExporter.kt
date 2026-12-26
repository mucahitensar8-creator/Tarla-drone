package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.IOException

object SimulatorExporter {
  const val ASSET_FILE_NAME = "tarla_otomasyonu_webgl_bugday.html"
  const val POCKET_CRAFT_FILE_NAME = "pocket_craft_3d.html"

  fun readStandaloneHtml(context: Context, fileName: String = ASSET_FILE_NAME): String {
    return context.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
  }

  /**
   * Generates a Pydroid 3 compatible Python script that writes the exact
   * standalone HTML file into Android's Download folder.
   */
  fun buildPydroidScript(context: Context, fileName: String = ASSET_FILE_NAME): String {
    val html = readStandaloneHtml(context, fileName)
    val safeHtml = html.replace("\\", "\\\\").replace("\"\"\"", "\\\"\\\"\\\"")
    return buildString {
      appendLine("import os")
      appendLine("from pathlib import Path")
      appendLine()
      appendLine("HEDEF = Path(\"/storage/emulated/0/Download/$fileName\")")
      appendLine("HEDEF.parent.mkdir(parents=True, exist_ok=True)")
      appendLine()
      appendLine("HTML = \"\"\"$safeHtml\"\"\"")
      appendLine()
      appendLine("HEDEF.write_text(HTML, encoding=\"utf-8\")")
      appendLine("print(f\"Kaydedildi: {HEDEF} ({os.path.getsize(HEDEF)} bayt)\")")
    }
  }

  /**
   * Returns a concise preview snippet for the modal sheet so rendering stays snappy.
   */
  fun buildPydroidPreview(fileName: String = ASSET_FILE_NAME): String {
    return """
      import os
      from pathlib import Path

      HEDEF = Path("/storage/emulated/0/Download/$fileName")
      HEDEF.parent.mkdir(parents=True, exist_ok=True)
      HTML = \"\"\"<!DOCTYPE html>... (tam dosya kopyalanır) ...\"\"\"
      HEDEF.write_text(HTML, encoding="utf-8")
      print(f"Kaydedildi: {HEDEF} ({os.path.getsize(HEDEF)} bayt)")
    """.trimIndent()
  }

  /**
   * Saves the standalone HTML into Downloads using MediaStore (zero storage permissions on API 29+).
   */
  fun saveToDownloadsApi29Plus(
    context: Context,
    fileName: String = ASSET_FILE_NAME,
  ): Result<Uri> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
      return Result.failure(UnsupportedOperationException("Use CreateDocument on API < 29"))
    }
    return runCatching {
      val htmlBytes = readStandaloneHtml(context, fileName).toByteArray(Charsets.UTF_8)
      val values = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
        put(MediaStore.Downloads.MIME_TYPE, "text/html")
        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        put(MediaStore.Downloads.IS_PENDING, 1)
      }
      val resolver = context.contentResolver
      val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        ?: throw IOException("Download kaydı oluşturulamadı")
      resolver.openOutputStream(uri)?.use { out ->
        out.write(htmlBytes)
      } ?: throw IOException("Çıkış akışı açılamadı")

      values.clear()
      values.put(MediaStore.Downloads.IS_PENDING, 0)
      resolver.update(uri, values, null, null)
      uri
    }
  }

  fun writeHtmlToUri(
    context: Context,
    uri: Uri,
    fileName: String = ASSET_FILE_NAME,
  ): Result<Unit> {
    return runCatching {
      val htmlBytes = readStandaloneHtml(context, fileName).toByteArray(Charsets.UTF_8)
      context.contentResolver.openOutputStream(uri)?.use { out ->
        out.write(htmlBytes)
      } ?: throw IOException("Dosya yazılamadı")
    }
  }

  fun buildShareIntent(context: Context, fileName: String = ASSET_FILE_NAME): Intent {
    val html = readStandaloneHtml(context, fileName)
    return Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, fileName)
      putExtra(Intent.EXTRA_TEXT, html)
    }
  }
}
