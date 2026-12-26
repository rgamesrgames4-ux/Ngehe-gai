package com.example.game

import androidx.compose.runtime.Immutable

enum class GamePhase {
  TITLE,
  PLAYING,
  PAUSED,
  FINISHED,
}

enum class UpgradeType(
  val maxLevel: Int,
  val costs: List<Int>,
) {
  TANK(maxLevel = 5, costs = listOf(30, 75, 140, 240, 380)),
  THICK(maxLevel = 4, costs = listOf(80, 160, 280, 420)),
  STICKY(maxLevel = 4, costs = listOf(160, 280, 440, 620)),
  MAGNET(maxLevel = 3, costs = listOf(280, 440, 650)),
  LIGHTS(maxLevel = 1, costs = listOf(450));

  fun costForNextLevel(currentLevel: Int): Int? =
    if (currentLevel < maxLevel && currentLevel < costs.size) costs[currentLevel] else null
}

enum class GameSoundEvent {
  COIN,
  OIL_SPRAY,
  RIVAL_SLIP,
  BUMP,
  FINISH,
  UPGRADE,
  UI_TAP,
}

@Immutable
data class UpgradeLevels(
  val tank: Int = 0,
  val thick: Int = 0,
  val sticky: Int = 0,
  val magnet: Int = 0,
  val lights: Int = 0,
) {
  fun levelOf(type: UpgradeType): Int = when (type) {
    UpgradeType.TANK -> tank
    UpgradeType.THICK -> thick
    UpgradeType.STICKY -> sticky
    UpgradeType.MAGNET -> magnet
    UpgradeType.LIGHTS -> lights
  }

  fun withIncrement(type: UpgradeType): UpgradeLevels = when (type) {
    UpgradeType.TANK -> copy(tank = (tank + 1).coerceAtMost(type.maxLevel))
    UpgradeType.THICK -> copy(thick = (thick + 1).coerceAtMost(type.maxLevel))
    UpgradeType.STICKY -> copy(sticky = (sticky + 1).coerceAtMost(type.maxLevel))
    UpgradeType.MAGNET -> copy(magnet = (magnet + 1).coerceAtMost(type.maxLevel))
    UpgradeType.LIGHTS -> copy(lights = (lights + 1).coerceAtMost(type.maxLevel))
  }
}

data class PlayerBike(
  val x: Float = 0.72f,
  val targetX: Float = 0.72f,
  val screenY: Float = 0.72f,
  val tiltDeg: Float = 0f,
  val distance: Float = 0f,
  val speed: Float = 0f,
  val oil: Float = 1f,
  val maxOil: Float = 1f,
  val isSprayingOil: Boolean = false,
  val bumpTimer: Float = 0f,
  val wobblePhase: Float = 0f,
  val isWrecked: Boolean = false,
)

data class RivalBike(
  val id: Int,
  val colorIndex: Int,
  val x: Float,
  val targetX: Float,
  val distance: Float,
  val baseSpeed: Float,
  val aiTimer: Float = 1.2f,
  val tiltDeg: Float = 0f,
  val spinTimer: Float = 0f,
  val spinAngle: Float = 0f,
  val oilHitCooldown: Float = 0f,
)

data class OilPuddle(
  val id: Long,
  val x: Float,
  val distance: Float,
  val radiusNorm: Float,
  val isPink: Boolean,
  val age: Float = 0f,
)

data class CoinItem(
  val id: Long,
  val x: Float,
  val distance: Float,
  val phase: Float = 0f,
  val valueBarrels: Int = 5,
  val valueScore: Int = 40,
)

data class SideProp(
  val x: Float,
  val distance: Float,
  val radiusNorm: Float,
  val isAmberOrb: Boolean,
  val seed: Float,
)

data class Particle(
  val x: Float,
  val screenY: Float,
  val vx: Float,
  val vy: Float,
  val size: Float,
  val colorArgb: Long,
  val life: Float,
  val maxLife: Float,
)

data class FloatingCallout(
  val id: Long,
  val text: String,
  val x: Float,
  val screenY: Float,
  val age: Float = 0f,
  val maxAge: Float = 0.75f,
  val isPink: Boolean = false,
)

data class WreckMark(
  val x: Float,
  val distance: Float,
)

@Immutable
data class GameHudState(
  val phase: GamePhase = GamePhase.TITLE,
  val score: Int = 0,
  val bestScore: Int = 0,
  val raceBarrels: Int = 0,
  val garageBarrels: Int = 0,
  val position: Int = 8,
  val totalRacers: Int = 9,
  val progress: Float = 0f,
  val oilFraction: Float = 1f,
  val isSprayingOil: Boolean = false,
  val isNewRecord: Boolean = false,
  val finishBonusBarrels: Int = 0,
  val soundEnabled: Boolean = true,
  val turboStabilActive: Boolean = false,
  val turboArmed: Boolean = false,
  val speedBoostMultiplier: Int = 1,
  val isWrecked: Boolean = false,
  val upgrades: UpgradeLevels = UpgradeLevels(),
)
