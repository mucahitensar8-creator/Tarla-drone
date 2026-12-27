package com.example.ui.toolbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.ForestPanel
import com.example.ui.theme.ForestPanelBorder
import com.example.ui.theme.ForestSurface
import com.example.ui.theme.HarvestAmber
import com.example.ui.theme.InkDark
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SageMuted
import com.example.ui.theme.VisorSky
import com.example.ui.theme.WheatGold
import kotlin.random.Random
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun ToolsTab() {
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    ConverterCard()
    StopwatchCard()
    CalculatorCard()
    RandomHelperCard()
  }
}

private enum class ConvCategory(val label: String) {
  LENGTH("Uzunluk"),
  AREA("Alan"),
  WEIGHT("Ağırlık"),
  TEMP("Sıcaklık"),
  SPEED("Hız"),
  DATA("Veri"),
}

@Composable
private fun ConverterCard() {
  var category by remember { mutableStateOf(ConvCategory.LENGTH) }
  var rawInput by remember { mutableStateOf("100") }
  val num = rawInput.replace(',', '.').toDoubleOrNull() ?: 0.0

  val results = remember(category, num) {
    when (category) {
      ConvCategory.LENGTH -> listOf(
        "Metre" to fmt(num),
        "Kilometre" to fmt(num / 1000.0),
        "Santimetre" to fmt(num * 100.0),
        "Mil" to fmt(num / 1609.344),
      )
      ConvCategory.AREA -> listOf(
        "Metrekare (m²)" to fmt(num),
        "Dönüm (dekar)" to fmt(num / 1000.0),
        "Hektar" to fmt(num / 10000.0),
        "Kilometrekare" to fmt(num / 1_000_000.0),
      )
      ConvCategory.WEIGHT -> listOf(
        "Kilogram" to fmt(num),
        "Gram" to fmt(num * 1000.0),
        "Pound (lb)" to fmt(num * 2.20462),
        "Ons (oz)" to fmt(num * 35.274),
      )
      ConvCategory.TEMP -> listOf(
        "°C" to fmt(num),
        "°F" to fmt(num * 9.0 / 5.0 + 32.0),
        "Kelvin" to fmt(num + 273.15),
      )
      ConvCategory.SPEED -> listOf(
        "km/s" to fmt(num),
        "m/s" to fmt(num / 3.6),
        "mil/s" to fmt(num / 1.609344),
      )
      ConvCategory.DATA -> listOf(
        "Megabayt (MB)" to fmt(num),
        "Gigabayt (GB)" to fmt(num / 1024.0),
        "Terabayt (TB)" to fmt(num / (1024.0 * 1024.0)),
        "Kilobayt (KB)" to fmt(num * 1024.0),
      )
    }
  }

  ToolCardShell(
    title = stringResource(R.string.tool_converter),
    icon = Icons.Outlined.SwapHoriz,
    accent = VisorSky,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      ConvCategory.entries.forEach { cat ->
        val selected = cat == category
        Surface(
          onClick = { category = cat },
          shape = RoundedCornerShape(12.dp),
          color = if (selected) VisorSky.copy(alpha = 0.24f) else ForestDeep,
          border = BorderStroke(1.dp, if (selected) VisorSky else ForestPanelBorder),
          modifier = Modifier.height(48.dp),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
          ) {
            Text(
              text = cat.label,
              style = MaterialTheme.typography.labelMedium,
              color = if (selected) VisorSky else SageMuted,
            )
          }
        }
      }
    }

    OutlinedTextField(
      value = rawInput,
      onValueChange = { rawInput = it.take(14) },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = VisorSky,
        unfocusedBorderColor = ForestPanelBorder,
        focusedTextColor = ParchmentText,
        unfocusedTextColor = ParchmentText,
        focusedContainerColor = ForestDeep,
        unfocusedContainerColor = ForestDeep,
      ),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("converter_input"),
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      results.forEach { (unit, value) ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(text = unit, style = MaterialTheme.typography.bodyMedium, color = SageMuted)
          Text(text = value, style = MaterialTheme.typography.labelSmall, color = ParchmentText)
        }
      }
    }
  }
}

@Composable
private fun StopwatchCard() {
  var isTimerMode by remember { mutableStateOf(false) }
  var running by remember { mutableStateOf(false) }
  var elapsedMs by remember { mutableLongStateOf(0L) }
  var timerTotalMs by remember { mutableLongStateOf(25L * 60L * 1000L) }
  var timerLeftMs by remember { mutableLongStateOf(25L * 60L * 1000L) }
  var timerFinished by remember { mutableStateOf(false) }
  val laps = remember { mutableStateListOf<Long>() }

  LaunchedEffect(running, isTimerMode) {
    var last = System.currentTimeMillis()
    while (running) {
      delay(40L)
      val now = System.currentTimeMillis()
      val dt = now - last
      last = now
      if (isTimerMode) {
        timerLeftMs = (timerLeftMs - dt).coerceAtLeast(0L)
        if (timerLeftMs == 0L) {
          running = false
          timerFinished = true
        }
      } else {
        elapsedMs += dt
      }
    }
  }

  ToolCardShell(
    title = if (isTimerMode) stringResource(R.string.tool_timer_mode) else stringResource(R.string.tool_stopwatch),
    icon = Icons.Outlined.Timer,
    accent = MeadowGreen,
  ) {
    // Mode switch: Kronometre / Geri Sayım (Ders)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf(false to R.string.tool_stopwatch_mode, true to R.string.tool_timer_mode).forEach { (timer, labelRes) ->
        val sel = isTimerMode == timer
        Surface(
          onClick = {
            running = false
            timerFinished = false
            isTimerMode = timer
          },
          shape = RoundedCornerShape(12.dp),
          color = if (sel) MeadowGreen.copy(alpha = 0.28f) else ForestDeep,
          border = BorderStroke(1.dp, if (sel) MeadowGreen else ForestPanelBorder),
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = stringResource(labelRes),
              style = MaterialTheme.typography.labelLarge,
              color = if (sel) ParchmentText else SageMuted,
            )
          }
        }
      }
    }

    if (isTimerMode) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        listOf(
          25 to R.string.tool_focus_study,
          5 to R.string.tool_focus_break,
          15 to R.string.tool_focus_long,
        ).forEach { (mins, labelRes) ->
          val targetMs = mins * 60L * 1000L
          val sel = timerTotalMs == targetMs
          Surface(
            onClick = {
              running = false
              timerFinished = false
              timerTotalMs = targetMs
              timerLeftMs = targetMs
            },
            shape = RoundedCornerShape(12.dp),
            color = if (sel) WheatGold.copy(alpha = 0.24f) else ForestDeep,
            border = BorderStroke(1.dp, if (sel) WheatGold else ForestPanelBorder),
            modifier = Modifier.height(48.dp),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
              Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelSmall,
                color = if (sel) WheatGold else SageMuted,
              )
            }
          }
        }
      }
    }

    Text(
      text = if (isTimerMode) formatCountdown(timerLeftMs) else formatElapsed(elapsedMs),
      style = MaterialTheme.typography.displaySmall,
      color = if (timerFinished && isTimerMode) HarvestAmber else WheatGold,
      textAlign = TextAlign.Center,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("stopwatch_display"),
    )

    if (timerFinished && isTimerMode) {
      Text(
        text = stringResource(R.string.tool_timer_done),
        style = MaterialTheme.typography.labelLarge,
        color = HarvestAmber,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Button(
        onClick = {
          if (isTimerMode && timerLeftMs == 0L) {
            timerLeftMs = timerTotalMs
            timerFinished = false
          }
          running = !running
        },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (running) HarvestAmber else MeadowGreen,
          contentColor = ParchmentText,
        ),
        modifier = Modifier
          .weight(1.2f)
          .height(48.dp)
          .testTag("stopwatch_toggle"),
      ) {
        Icon(
          imageVector = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = if (running) "Durdur" else "Başlat", style = MaterialTheme.typography.labelLarge)
      }

      if (!isTimerMode) {
        OutlinedButton(
          onClick = { if (elapsedMs > 0L) laps.add(0, elapsedMs) },
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, ForestPanelBorder),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("stopwatch_lap"),
        ) {
          Text(text = stringResource(R.string.tool_lap), color = ParchmentText)
        }
      }

      OutlinedButton(
        onClick = {
          running = false
          timerFinished = false
          if (isTimerMode) {
            timerLeftMs = timerTotalMs
          } else {
            elapsedMs = 0L
            laps.clear()
          }
        },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ForestPanelBorder),
        modifier = Modifier
          .height(48.dp)
          .testTag("stopwatch_reset"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Refresh,
          contentDescription = stringResource(R.string.btn_reset),
          tint = ParchmentText,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    if (!isTimerMode && laps.isNotEmpty()) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        laps.take(4).forEachIndexed { idx, lapTime ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
              text = "Tur ${laps.size - idx}",
              style = MaterialTheme.typography.labelSmall,
              color = SageMuted,
            )
            Text(
              text = formatElapsed(lapTime),
              style = MaterialTheme.typography.labelSmall,
              color = VisorSky,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CalculatorCard() {
  var expr by remember { mutableStateOf("") }
  var result by remember { mutableStateOf("0") }
  val history = remember { mutableStateListOf<String>() }

  fun onKey(k: String) {
    when (k) {
      "C" -> {
        expr = ""
        result = "0"
      }
      "%" -> {
        val v = evalSafe(expr)
        if (v != null) {
          val pct = v / 100.0
          result = fmt(pct)
          expr = result
        }
      }
      "⌫" -> {
        if (expr.isNotEmpty()) expr = expr.dropLast(1)
        result = evalSafe(expr)?.let(::fmt) ?: if (expr.isEmpty()) "0" else result
      }
      "=" -> {
        val v = evalSafe(expr)
        if (v != null) {
          val formatted = fmt(v)
          if (expr.isNotBlank() && expr != formatted) {
            history.add(0, "$expr = $formatted")
            if (history.size > 3) history.removeAt(history.lastIndex)
          }
          result = formatted
          expr = formatted
        } else {
          result = "Hata"
        }
      }
      else -> {
        expr += k
        evalSafe(expr)?.let { result = fmt(it) }
      }
    }
  }

  val rows = listOf(
    listOf("C", "⌫", "%", "/"),
    listOf("7", "8", "9", "*"),
    listOf("4", "5", "6", "-"),
    listOf("1", "2", "3", "+"),
    listOf("0", ".", "="),
  )

  ToolCardShell(
    title = stringResource(R.string.tool_calculator),
    icon = Icons.Outlined.Calculate,
    accent = WheatGold,
  ) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = ForestDeep,
      border = BorderStroke(1.dp, ForestPanelBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.End,
      ) {
        Text(
          text = expr.ifEmpty { " " },
          style = MaterialTheme.typography.labelSmall,
          color = SageMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = result,
          style = MaterialTheme.typography.titleLarge,
          color = ParchmentText,
          maxLines = 1,
          modifier = Modifier.testTag("calc_result"),
        )
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      rows.forEach { row ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          row.forEach { key ->
            val isEq = key == "="
            val isOp = key in listOf("+", "-", "*", "/", "C", "⌫")
            val bg = when {
              isEq -> MeadowGreen
              isOp -> VisorSky.copy(alpha = 0.22f)
              else -> ForestPanel
            }
            val fg = when {
              isEq -> ParchmentText
              isOp -> VisorSky
              else -> ParchmentText
            }
            Surface(
              onClick = { onKey(key) },
              shape = RoundedCornerShape(12.dp),
              color = bg,
              border = BorderStroke(1.dp, ForestPanelBorder),
              modifier = Modifier
                .weight(if (key == "0") 2f else 1f)
                .height(48.dp)
                .testTag("calc_key_$key"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = key,
                  style = MaterialTheme.typography.labelLarge,
                  color = fg,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    }
    if (history.isNotEmpty()) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = stringResource(R.string.tool_calc_history),
          style = MaterialTheme.typography.labelSmall,
          color = WheatGold,
        )
        history.forEach { entry ->
          Text(
            text = entry,
            style = MaterialTheme.typography.labelSmall,
            color = SageMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun RandomHelperCard() {
  var twoDice by remember { mutableStateOf(false) }
  var diceA by remember { mutableIntStateOf(6) }
  var diceB by remember { mutableIntStateOf(3) }
  var coinIsHeads by remember { mutableStateOf(true) }
  var randNum by remember { mutableIntStateOf(42) }

  ToolCardShell(
    title = stringResource(R.string.tool_random),
    icon = Icons.Outlined.Casino,
    accent = HarvestAmber,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = if (twoDice) "$diceA + $diceB" else diceA.toString(),
          style = MaterialTheme.typography.displaySmall,
          color = WheatGold,
        )
        Button(
          onClick = {
            diceA = Random.nextInt(1, 7)
            diceB = Random.nextInt(1, 7)
          },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = WheatGold, contentColor = InkDark),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("tool_roll_dice_button"),
        ) {
          Text(text = stringResource(R.string.tool_roll_dice), style = MaterialTheme.typography.labelLarge)
        }
        Surface(
          onClick = { twoDice = !twoDice },
          shape = RoundedCornerShape(10.dp),
          color = if (twoDice) WheatGold.copy(alpha = 0.2f) else ForestDeep,
          border = BorderStroke(1.dp, if (twoDice) WheatGold else ForestPanelBorder),
          modifier = Modifier.height(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
              text = stringResource(R.string.tool_dice_toggle),
              style = MaterialTheme.typography.labelSmall,
              color = if (twoDice) WheatGold else SageMuted,
            )
          }
        }
      }

      Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = if (coinIsHeads) stringResource(R.string.tool_heads) else stringResource(R.string.tool_tails),
          style = MaterialTheme.typography.titleLarge,
          color = VisorSky,
          modifier = Modifier.padding(vertical = 3.dp),
        )
        Button(
          onClick = { coinIsHeads = Random.nextBoolean() },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = VisorSky, contentColor = InkDark),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("tool_flip_coin_button"),
        ) {
          Text(text = stringResource(R.string.tool_flip_coin), style = MaterialTheme.typography.labelLarge)
        }
        Surface(
          onClick = { randNum = Random.nextInt(1, 101) },
          shape = RoundedCornerShape(10.dp),
          color = ForestDeep,
          border = BorderStroke(1.dp, ForestPanelBorder),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(
              text = "${stringResource(R.string.tool_random_number)}: $randNum",
              style = MaterialTheme.typography.labelSmall,
              color = ParchmentText,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ToolCardShell(
  title: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accent: androidx.compose.ui.graphics.Color,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = ForestSurface,
    border = BorderStroke(1.dp, ForestPanelBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
      }
      content()
    }
  }
}

private fun formatElapsed(ms: Long): String {
  val totalSec = ms / 1000
  val min = totalSec / 60
  val sec = totalSec % 60
  val cs = (ms % 1000) / 10
  return String.format(Locale.US, "%02d:%02d.%02d", min, sec, cs)
}

private fun formatCountdown(ms: Long): String {
  val totalSec = (ms + 999L) / 1000L
  val min = totalSec / 60
  val sec = totalSec % 60
  return String.format(Locale.US, "%02d:%02d", min, sec)
}

private fun fmt(v: Double): String {
  val clean = if (v == v.toLong().toDouble()) v.toLong().toString()
  else String.format(Locale.US, "%.4f", v).trimEnd('0').trimEnd('.')
  return clean
}

/**
 * Simple recursive-descent arithmetic evaluator (+, -, *, /, unary -).
 * Never uses dynamic script eval.
 */
private fun evalSafe(input: String): Double? {
  val s = input.replace(" ", "")
  if (s.isEmpty()) return null
  return runCatching {
    var pos = 0
    fun peek() = if (pos < s.length) s[pos] else '\u0000'
    fun parseNumber(): Double {
      val start = pos
      while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
      if (start == pos) error("num")
      return s.substring(start, pos).toDouble()
    }
    fun parseFactor(): Double {
      return when (peek()) {
        '+' -> {
          pos++
          parseFactor()
        }
        '-' -> {
          pos++
          -parseFactor()
        }
        else -> parseNumber()
      }
    }
    fun parseTerm(): Double {
      var x = parseFactor()
      while (true) {
        when (peek()) {
          '*' -> {
            pos++
            x *= parseFactor()
          }
          '/' -> {
            pos++
            val d = parseFactor()
            if (d == 0.0) error("div0")
            x /= d
          }
          else -> return x
        }
      }
    }
    fun parseExpr(): Double {
      var x = parseTerm()
      while (true) {
        when (peek()) {
          '+' -> {
            pos++
            x += parseTerm()
          }
          '-' -> {
            pos++
            x -= parseTerm()
          }
          else -> return x
        }
      }
    }
    val out = parseExpr()
    if (pos != s.length || out.isNaN() || out.isInfinite()) null else out
  }.getOrNull()
}
