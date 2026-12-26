package com.example.ui

enum class PerfProfile(
  val label: String,
  val glScale: Float,
  val targetFps: Int,
  val webDpr: Float,
  val webModeKey: String,
  val maxChunksPerFrame: Int,
) {
  FAST(
    label = "Hızlı",
    glScale = 0.55f,
    targetFps = 30,
    webDpr = 0.75f,
    webModeKey = "fast",
    maxChunksPerFrame = 1,
  ),
  BALANCED(
    label = "Dengeli",
    glScale = 0.72f,
    targetFps = 45,
    webDpr = 1.0f,
    webModeKey = "balanced",
    maxChunksPerFrame = 2,
  ),
  CRISP(
    label = "Net",
    glScale = 0.90f,
    targetFps = 60,
    webDpr = 1.25f,
    webModeKey = "crisp",
    maxChunksPerFrame = 2,
  );

  fun next(): PerfProfile = when (this) {
    FAST -> BALANCED
    BALANCED -> CRISP
    CRISP -> FAST
  }
}
