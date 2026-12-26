package com.example.game

import androidx.compose.runtime.Immutable

enum class GamePhase {
  TITLE,
  PLAYING,
  PAUSED,
  GAME_OVER,
}

enum class EnemyType(
  val maxHp: Int,
  val baseSpeed: Float,
  val hornDrop: Int,
  val basePoints: Int,
  val radiusNorm: Float,
) {
  TINY(maxHp = 1, baseSpeed = 0.215f, hornDrop = 1, basePoints = 12, radiusNorm = 0.036f),
  NORMAL(maxHp = 1, baseSpeed = 0.142f, hornDrop = 1, basePoints = 10, radiusNorm = 0.056f),
  BIG(maxHp = 2, baseSpeed = 0.098f, hornDrop = 2, basePoints = 25, radiusNorm = 0.080f),
  RED_DEVIL(maxHp = 2, baseSpeed = 0.195f, hornDrop = 3, basePoints = 40, radiusNorm = 0.064f),
  BOSS_DEVIL(maxHp = 5, baseSpeed = 0.090f, hornDrop = 5, basePoints = 120, radiusNorm = 0.104f),
}

enum class HeroPose {
  IDLE,
  RUN,
  SLASH,
  THROW,
  BLINK,
  HURT,
}

enum class GameSoundEvent {
  THROW,
  SLASH,
  BLINK_DASH,
  HORN_PICKUP,
  ENEMY_DEFEAT,
  HERO_HURT,
  BOSS_SPAWN,
  STAGE_CLEAR,
  GAME_OVER,
  UI_TAP,
}

data class HeroState(
  val x: Float = 0.24f,
  val yOffset: Float = 0f,
  val vx: Float = 0f,
  val facingRight: Boolean = true,
  val hp: Int = MAX_HP,
  val maxHp: Int = MAX_HP,
  val targetX: Float? = null,
  val pose: HeroPose = HeroPose.IDLE,
  val poseTimer: Float = 0f,
  val runPhase: Float = 0f,
  val invulnTimer: Float = 0f,
  val throwCooldown: Float = 0f,
  val slashFlash: Float = 0f,
  val slashDirectionRight: Boolean = true,
  val scarfPhase: Float = 0f,
  val hurtFlash: Float = 0f,
  val healStreak: Int = 0,
  val blinkStartX: Float = 0f,
  val blinkEndX: Float = 0f,
  val blinkTimer: Float = 0f,
  val blinkDuration: Float = 0.055f,
  val blinkEndFacingRight: Boolean = true,
  val blinkGlow: Float = 0f,
  val maxThrowCooldown: Float = 0.18f,
) {
  companion object {
    const val MAX_HP = 3
  }
}

data class Enemy(
  val id: Long,
  val type: EnemyType,
  val x: Float,
  val facingRight: Boolean,
  val hp: Int,
  val maxHp: Int,
  val walkPhase: Float,
  val hitFlash: Float = 0f,
  val squash: Float = 0f,
  val knockbackVx: Float = 0f,
  val bobOffset: Float = 0f,
)

data class SwordProjectile(
  val id: Long,
  val x: Float,
  val directionRight: Boolean,
  val speed: Float = 2.95f,
  val life: Float = 0.72f,
  val trailAlpha: Float = 1f,
  val piercedEnemyIds: MutableSet<Long> = mutableSetOf(),
  val hasTriggeredBlink: Boolean = false,
)

enum class ParticleShape {
  CIRCLE,
  TRIANGLE_SHARD,
  STAR_4PT,
}

data class FloatingHorn(
  val id: Long,
  val x: Float,
  val y: Float,
  val vx: Float,
  val vy: Float,
  val age: Float = 0f,
  val collected: Boolean = false,
  val rotation: Float = 0f,
)

data class Particle(
  val x: Float,
  val y: Float,
  val vx: Float,
  val vy: Float,
  val size: Float,
  val colorArgb: Long,
  val life: Float,
  val maxLife: Float,
  val gravity: Float = 0.9f,
  val shape: ParticleShape = ParticleShape.CIRCLE,
  val rotation: Float = 0f,
  val rotSpeed: Float = 0f,
)

data class FloatingText(
  val id: Long,
  val text: String,
  val x: Float,
  val y: Float,
  val age: Float = 0f,
  val maxAge: Float = 0.72f,
  val isCombo: Boolean = false,
  val isHealing: Boolean = false,
  val isCallout: Boolean = false,
)

data class TargetMarker(
  val x: Float,
  val age: Float = 0f,
  val maxAge: Float = 0.55f,
  val isEnemyLock: Boolean = false,
)

data class AmbientMote(
  val x: Float,
  val y: Float,
  val size: Float,
  val speedX: Float,
  val speedY: Float,
  val phase: Float,
)

data class SlashArc(
  val x: Float,
  val facingRight: Boolean,
  val age: Float = 0f,
  val maxAge: Float = 0.22f,
)

data class LightSplash(
  val x: Float,
  val yHeightScale: Float = 0.96f,
  val directionRight: Boolean,
  val isImpact: Boolean = false,
  val age: Float = 0f,
  val maxAge: Float = 0.28f,
)

data class BlinkTrail(
  val fromX: Float,
  val toX: Float,
  val directionRight: Boolean,
  val age: Float = 0f,
  val maxAge: Float = 0.34f,
)

data class SpinningSword(
  val x: Float,
  val y: Float,
  val vx: Float,
  val vy: Float,
  val rotation: Float = -35f,
  val rotSpeed: Float = 620f,
  val age: Float = 0f,
  val maxAge: Float = 0.45f,
)

@Immutable
data class GameHudState(
  val phase: GamePhase = GamePhase.TITLE,
  val score: Int = 0,
  val bestScore: Int = 0,
  val horns: Int = 0,
  val totalHorns: Int = 0,
  val combo: Int = 0,
  val stage: Int = 1,
  val stageProgress: Float = 0f,
  val isBossActive: Boolean = false,
  val isNewRecord: Boolean = false,
  val soundEnabled: Boolean = true,
  val showHint: Boolean = true,
  val showHowToPlay: Boolean = false,
  val bannerText: String? = null,
  val bannerAlpha: Float = 0f,
  val hp: Int = HeroState.MAX_HP,
  val maxHp: Int = HeroState.MAX_HP,
)
