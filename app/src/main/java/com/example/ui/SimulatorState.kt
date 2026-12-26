package com.example.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject

data class SimulatorUiState(
  val harvest: Int = 0,
  val cycle: Int = 0,
  val droneX: Int = 0,
  val droneY: Int = 0,
  val isRunning: Boolean = false,
  val speed: Int = 1,
  val statusLog: String = "Hazır. Kareye dokunarak olgun buğday yapabilirsiniz.",
  val engine: String = "webgl",
  val perfProfile: PerfProfile = PerfProfile.FAST,
  val showExportSheet: Boolean = false,
  val showHintBanner: Boolean = true,
)

class SimulatorViewModel : ViewModel() {
  private val _uiState = MutableStateFlow(SimulatorUiState())
  val uiState: StateFlow<SimulatorUiState> = _uiState.asStateFlow()

  fun updateFromWebBridge(json: String) {
    runCatching {
      val obj = JSONObject(json)
      _uiState.update { current ->
        current.copy(
          harvest = obj.optInt("harvest", current.harvest),
          cycle = obj.optInt("cycle", current.cycle),
          droneX = obj.optInt("x", current.droneX),
          droneY = obj.optInt("y", current.droneY),
          isRunning = obj.optBoolean("running", current.isRunning),
          speed = obj.optInt("speed", current.speed),
          statusLog = obj.optString("log", current.statusLog),
          engine = obj.optString("engine", current.engine),
        )
      }
    }
  }

  fun setExportSheetVisible(visible: Boolean) {
    _uiState.update { it.copy(showExportSheet = visible) }
  }

  fun dismissHintBanner() {
    _uiState.update { it.copy(showHintBanner = false) }
  }

  fun toggleHintBanner() {
    _uiState.update { it.copy(showHintBanner = !it.showHintBanner) }
  }

  fun cyclePerfProfile(): PerfProfile {
    val next = _uiState.value.perfProfile.next()
    _uiState.update { it.copy(perfProfile = next) }
    return next
  }
}
