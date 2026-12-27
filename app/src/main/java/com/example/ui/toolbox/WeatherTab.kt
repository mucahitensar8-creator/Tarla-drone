package com.example.ui.toolbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.WeatherCity
import com.example.data.WeatherReport
import com.example.data.WeatherRepository
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.ForestPanel
import com.example.ui.theme.ForestPanelBorder
import com.example.ui.theme.ForestSurface
import com.example.ui.theme.HarvestAmber
import com.example.ui.theme.InkDark
import com.example.ui.theme.OceanCardTop
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SageMuted
import com.example.ui.theme.VisorSky
import com.example.ui.theme.WheatGold

sealed interface WeatherUiState {
  data object Loading : WeatherUiState
  data class Success(val report: WeatherReport) : WeatherUiState
  data class Error(val message: String) : WeatherUiState
}

private val QuickCities = listOf(
  WeatherCity("İstanbul", "Türkiye", 41.0082, 28.9784),
  WeatherCity("Ankara", "Türkiye", 39.9334, 32.8597),
  WeatherCity("İzmir", "Türkiye", 38.4237, 27.1428),
  WeatherCity("Bursa", "Türkiye", 40.1885, 29.0610),
  WeatherCity("Antalya", "Türkiye", 36.8969, 30.7133),
  WeatherCity("Trabzon", "Türkiye", 41.0027, 39.7168),
  WeatherCity("Konya", "Türkiye", 37.8746, 32.4932),
  WeatherCity("Adana", "Türkiye", 37.0000, 35.3213),
)

private fun weatherIconFor(code: Int): ImageVector = when (code) {
  0 -> Icons.Outlined.WbSunny
  1, 2 -> Icons.Outlined.WbCloudy
  3 -> Icons.Outlined.Cloud
  45, 48 -> Icons.Outlined.Cloud
  51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Outlined.Grain
  71, 73, 75, 77, 85, 86 -> Icons.Rounded.AcUnit
  95, 96, 99 -> Icons.Outlined.Thunderstorm
  else -> Icons.Outlined.WbCloudy
}

private fun weatherTintFor(code: Int): Color = when (code) {
  0, 1 -> WheatGold
  51, 53, 55, 61, 63, 65, 80, 81, 82 -> VisorSky
  95, 96, 99 -> HarvestAmber
  else -> ParchmentText
}

@Composable
fun WeatherTab(
  state: WeatherUiState,
  searchQuery: String,
  onQueryChange: (String) -> Unit,
  onSearchSubmit: () -> Unit,
  onSelectQuickCity: (WeatherCity) -> Unit,
  onRetry: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // City search row
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = {
          Text(
            text = stringResource(R.string.weather_search_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = SageMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        leadingIcon = {
          Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = SageMuted,
          )
        },
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = VisorSky,
          unfocusedBorderColor = ForestPanelBorder,
          focusedTextColor = ParchmentText,
          unfocusedTextColor = ParchmentText,
          focusedContainerColor = ForestPanel,
          unfocusedContainerColor = ForestPanel,
        ),
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
        modifier = Modifier
          .weight(1f)
          .testTag("weather_search_input"),
      )

      Button(
        onClick = onSearchSubmit,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = VisorSky, contentColor = InkDark),
        modifier = Modifier
          .height(54.dp)
          .testTag("weather_search_button"),
      ) {
        Text(text = stringResource(R.string.weather_search_btn), style = MaterialTheme.typography.labelLarge)
      }
    }

    // Quick city pills
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      QuickCities.forEach { city ->
        val isActive = state is WeatherUiState.Success && state.report.city.name == city.name
        Surface(
          onClick = { onSelectQuickCity(city) },
          shape = RoundedCornerShape(14.dp),
          color = if (isActive) VisorSky.copy(alpha = 0.24f) else ForestPanel,
          border = BorderStroke(1.dp, if (isActive) VisorSky else ForestPanelBorder),
          modifier = Modifier.height(48.dp),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp),
          ) {
            Text(
              text = city.name,
              style = MaterialTheme.typography.labelMedium,
              color = if (isActive) VisorSky else ParchmentText,
            )
          }
        }
      }
    }

    when (state) {
      is WeatherUiState.Loading -> {
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = ForestSurface,
          border = BorderStroke(1.dp, ForestPanelBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CircularProgressIndicator(color = VisorSky)
            Text(
              text = stringResource(R.string.weather_loading),
              style = MaterialTheme.typography.bodyMedium,
              color = SageMuted,
            )
          }
        }
      }

      is WeatherUiState.Error -> {
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = ForestSurface,
          border = BorderStroke(1.dp, HarvestAmber.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ErrorOutline,
              contentDescription = null,
              tint = HarvestAmber,
              modifier = Modifier.size(36.dp),
            )
            Text(
              text = state.message,
              style = MaterialTheme.typography.bodyLarge,
              color = ParchmentText,
            )
            Button(
              onClick = onRetry,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = VisorSky, contentColor = InkDark),
              modifier = Modifier
                .height(48.dp)
                .testTag("weather_retry_button"),
            ) {
              Text(text = stringResource(R.string.weather_retry), style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }

      is WeatherUiState.Success -> {
        val report = state.report
        // Hero current weather card
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = Color.Transparent,
          border = BorderStroke(1.dp, VisorSky.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                Brush.linearGradient(
                  colors = listOf(OceanCardTop, ForestSurface),
                ),
              )
              .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.LocationOn,
                contentDescription = null,
                tint = VisorSky,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (report.city.country.isNotBlank()) {
                  "${report.city.name}, ${report.city.country}"
                } else {
                  report.city.name
                },
                style = MaterialTheme.typography.titleMedium,
                color = ParchmentText,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              IconButton(
                onClick = onRetry,
                modifier = Modifier.testTag("weather_refresh_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Refresh,
                  contentDescription = stringResource(R.string.weather_retry),
                  tint = ParchmentText,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(
                  text = "${report.tempC}°C",
                  style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                  color = ParchmentText,
                )
                Text(
                  text = WeatherRepository.codeToLabelTr(report.weatherCode),
                  style = MaterialTheme.typography.titleMedium,
                  color = WheatGold,
                )
              }
              Icon(
                imageVector = weatherIconFor(report.weatherCode),
                contentDescription = WeatherRepository.codeToLabelTr(report.weatherCode),
                tint = weatherTintFor(report.weatherCode),
                modifier = Modifier.size(62.dp),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              WeatherMetricPill(
                icon = Icons.Outlined.Thermostat,
                label = stringResource(R.string.weather_feels_like),
                value = "${report.feelsLikeC}°",
                modifier = Modifier.weight(1f),
              )
              WeatherMetricPill(
                icon = Icons.Outlined.WaterDrop,
                label = stringResource(R.string.weather_humidity),
                value = "%${report.humidity}",
                modifier = Modifier.weight(1f),
              )
              WeatherMetricPill(
                icon = Icons.Outlined.Air,
                label = stringResource(R.string.weather_wind),
                value = "${report.windKmh} km/s",
                modifier = Modifier.weight(1f),
              )
              WeatherMetricPill(
                icon = Icons.Outlined.Grain,
                label = stringResource(R.string.weather_precip),
                value = "${report.precipMm} mm",
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        // Hourly strip
        Text(
          text = stringResource(R.string.weather_hourly),
          style = MaterialTheme.typography.titleMedium,
          color = ParchmentText,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          report.hourly.forEach { h ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = ForestSurface,
              border = BorderStroke(1.dp, ForestPanelBorder),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(text = h.timeLabel, style = MaterialTheme.typography.labelSmall, color = SageMuted)
                Icon(
                  imageVector = weatherIconFor(h.weatherCode),
                  contentDescription = null,
                  tint = weatherTintFor(h.weatherCode),
                  modifier = Modifier.size(22.dp),
                )
                Text(text = "${h.tempC}°", style = MaterialTheme.typography.labelLarge, color = ParchmentText)
                Text(text = "%${h.precipChance}", style = MaterialTheme.typography.labelSmall, color = VisorSky)
              }
            }
          }
        }

        // 7-day forecast card
        Text(
          text = stringResource(R.string.weather_daily),
          style = MaterialTheme.typography.titleMedium,
          color = ParchmentText,
        )
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = ForestSurface,
          border = BorderStroke(1.dp, ForestPanelBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val globalMin = report.daily.minOfOrNull { it.minC } ?: 0
            val globalMax = report.daily.maxOfOrNull { it.maxC } ?: 30
            val span = (globalMax - globalMin).coerceAtLeast(1).toFloat()
            report.daily.forEach { d ->
              val startFrac = ((d.minC - globalMin) / span).coerceIn(0f, 1f)
              val endFrac = ((d.maxC - globalMin) / span).coerceIn(startFrac + 0.08f, 1f)
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = d.dayLabel,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = if (d.dayLabel == "Bugün") FontWeight.Bold else FontWeight.Normal,
                  color = ParchmentText,
                  modifier = Modifier.width(56.dp),
                )
                Icon(
                  imageVector = weatherIconFor(d.weatherCode),
                  contentDescription = null,
                  tint = weatherTintFor(d.weatherCode),
                  modifier = Modifier.size(22.dp),
                )
                Text(
                  text = "${d.minC}°",
                  style = MaterialTheme.typography.labelSmall,
                  color = SageMuted,
                  modifier = Modifier.width(28.dp),
                )
                // Visual gradient temperature bar
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .background(ForestDeep.copy(alpha = 0.7f), RoundedCornerShape(4.dp)),
                ) {
                  Row(modifier = Modifier.fillMaxWidth()) {
                    if (startFrac > 0.01f) {
                      Spacer(modifier = Modifier.weight(startFrac))
                    }
                    Box(
                      modifier = Modifier
                        .weight((endFrac - startFrac).coerceAtLeast(0.08f))
                        .height(8.dp)
                        .background(
                          Brush.horizontalGradient(listOf(VisorSky, WheatGold)),
                          RoundedCornerShape(4.dp),
                        ),
                    )
                    if (1f - endFrac > 0.01f) {
                      Spacer(modifier = Modifier.weight((1f - endFrac).coerceAtLeast(0.01f)))
                    }
                  }
                }
                Text(
                  text = "${d.maxC}°",
                  style = MaterialTheme.typography.labelLarge,
                  color = WheatGold,
                  modifier = Modifier.width(32.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WeatherMetricPill(
  icon: ImageVector,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = ForestDeep.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, ForestPanelBorder),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Icon(imageVector = icon, contentDescription = label, tint = VisorSky, modifier = Modifier.size(16.dp))
      Text(text = value, style = MaterialTheme.typography.labelLarge, color = ParchmentText, maxLines = 1)
      Text(text = label, style = MaterialTheme.typography.labelSmall, color = SageMuted, maxLines = 1)
    }
  }
}
