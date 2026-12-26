package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.WeatherCity
import com.example.data.WeatherRepository
import com.example.ui.components.SamsungNavBar
import com.example.ui.components.shouldShowInAppNavBar
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.ForestPanel
import com.example.ui.theme.ForestPanelBorder
import com.example.ui.theme.InkDark
import com.example.ui.theme.OceanDeep
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SageMuted
import com.example.ui.theme.VisorSky
import com.example.ui.theme.WheatGold
import com.example.ui.toolbox.ToolsTab
import com.example.ui.toolbox.WeatherTab
import com.example.ui.toolbox.WeatherUiState
import kotlinx.coroutines.launch

@Composable
fun ToolboxScreen(
  onOpenHub: () -> Unit,
) {
  BackHandler(onBack = onOpenHub)

  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var activeTab by remember { mutableIntStateOf(0) } // 0 = Weather, 1 = Tools
  var activeCity by remember { mutableStateOf(WeatherRepository.DEFAULT_CITY) }
  var searchQuery by remember { mutableStateOf("") }
  var weatherState by remember { mutableStateOf<WeatherUiState>(WeatherUiState.Loading) }

  fun loadWeather(city: WeatherCity) {
    activeCity = city
    weatherState = WeatherUiState.Loading
    scope.launch {
      val res = WeatherRepository.fetchForecast(city)
      weatherState = res.fold(
        onSuccess = { WeatherUiState.Success(it) },
        onFailure = { WeatherUiState.Error(context.getString(R.string.weather_error_generic)) },
      )
    }
  }

  LaunchedEffect(Unit) {
    loadWeather(WeatherRepository.DEFAULT_CITY)
  }

  val showNavBar = shouldShowInAppNavBar()
  Scaffold(
    containerColor = ForestDeep,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    bottomBar = {
      if (showNavBar) {
        SamsungNavBar(
          containerColor = ForestDeep,
          onRecents = onOpenHub,
          onHome = { activeTab = 0 },
          onBack = onOpenHub,
        )
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .background(
          Brush.verticalGradient(
            colors = listOf(OceanDeep, ForestDeep),
          ),
        ),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Header bar with Hub button
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = ForestPanel,
            border = BorderStroke(1.dp, ForestPanelBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = onOpenHub,
                modifier = Modifier.testTag("toolbox_hub_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Apps,
                  contentDescription = stringResource(R.string.btn_hub_back),
                  tint = ParchmentText,
                  modifier = Modifier.size(22.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.mode_toolbox),
                  style = MaterialTheme.typography.titleLarge,
                  color = ParchmentText,
                )
                Text(
                  text = if (activeTab == 0) {
                    stringResource(R.string.tab_weather)
                  } else {
                    stringResource(R.string.tab_tools)
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = VisorSky,
                )
              }
            }
          }

          // Two-tab segmented switcher
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = ForestPanel,
            border = BorderStroke(1.dp, ForestPanelBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                onClick = { activeTab = 0 },
                shape = RoundedCornerShape(16.dp),
                color = if (activeTab == 0) VisorSky else Color.Transparent,
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("tab_weather_button"),
              ) {
                Row(
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Cloud,
                    contentDescription = null,
                    tint = if (activeTab == 0) InkDark else SageMuted,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = stringResource(R.string.tab_weather),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (activeTab == 0) InkDark else SageMuted,
                  )
                }
              }

              Surface(
                onClick = { activeTab = 1 },
                shape = RoundedCornerShape(16.dp),
                color = if (activeTab == 1) WheatGold else Color.Transparent,
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("tab_tools_button"),
              ) {
                Row(
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Build,
                    contentDescription = null,
                    tint = if (activeTab == 1) InkDark else SageMuted,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = stringResource(R.string.tab_tools),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (activeTab == 1) InkDark else SageMuted,
                  )
                }
              }
            }
          }

          AnimatedContent(targetState = activeTab, label = "toolboxTabSwitch") { tab ->
            if (tab == 0) {
              WeatherTab(
                state = weatherState,
                searchQuery = searchQuery,
                onQueryChange = { searchQuery = it },
                onSearchSubmit = {
                  val q = searchQuery.trim()
                  if (q.isNotEmpty()) {
                    weatherState = WeatherUiState.Loading
                    scope.launch {
                      val cityRes = WeatherRepository.searchCity(q)
                      cityRes.fold(
                        onSuccess = { found -> loadWeather(found) },
                        onFailure = {
                          weatherState = WeatherUiState.Error(context.getString(R.string.weather_city_not_found))
                        },
                      )
                    }
                  }
                },
                onSelectQuickCity = { city -> loadWeather(city) },
                onRetry = { loadWeather(activeCity) },
              )
            } else {
              ToolsTab()
            }
          }
        }
      }
    }
  }
}
