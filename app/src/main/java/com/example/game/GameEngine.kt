package com.example.game

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin 60fps simulation engine for Tebas Senja.
 * Uses normalized X coordinates (0f..1f) so gameplay scales identically across phones, foldables, and tablets.
 */
class GameEngine(
  private var bestScore: Int,
  private var totalHorns: Int,
  private var soundEnabled: Boolean,
  private val onSoundEvent: (GameSoundEvent) -> Unit,
  private val onBestScoreChanged: (Int) -> Unit,
  private val onTotalHornsChanged: (Int) -> Unit,
  private val onHapticPulse: (isHeavy: Boolean) -> Unit,
) {
  private val _hudState = MutableStateFlow(
    GameHudState(
      phase = GamePhase.TITLE,
      bestScore = bestScore,
      totalHorns = totalHorns,
      soundEnabled = soundEnabled,
    ),
  )
  val hudState: StateFlow<GameHudState> = _hudState.asStateFlow()

  // Live simulation state read directly by the Canvas draw pass for zero-allocation 60fps rendering
  var phase: GamePhase = GamePhase.TITLE
    private set
  var hero: HeroState = HeroState()
    private set
  val enemies = mutableListOf<Enemy>()
  val projectiles = mutableListOf<SwordProjectile>()
  val floatingHorns = mutableListOf<FloatingHorn>()
  val particles = mutableListOf<Particle>()
  val floatingTexts = mutableListOf<FloatingText>()
  val slashArcs = mutableListOf<SlashArc>()
  val targetMarkers = mutableListOf<TargetMarker>()
  val ambientMotes = mutableListOf<AmbientMote>()
  val lightSplashes = mutableListOf<LightSplash>()
  val blinkTrails = mutableListOf<BlinkTrail>()
  val spinningSwords = mutableListOf<SpinningSword>()

  var worldTime: Float = 0f
    private set
  var cameraScroll: Float = 0f
    private set
  var screenShake: Float = 0f
    private set
  var stage: Int = 1
    private set
  var stageProgress: Float = 0f
    private set
  var isBossActive: Boolean = false
    private set
  var score: Int = 0
    private set
  var horns: Int = 0
    private set
  var combo: Int = 0
    private set
  var isNewRecord: Boolean = false
    private set
  var showHowToPlay: Boolean = false
    private set
  var bannerText: String? = null
    private set
  var bannerTimer: Float = 0f
    private set

  // Bump counter observed by Compose Canvas draw pass to ensure immediate frame invalidation
  var frameCounter: Long = 0L
    private set

  private var comboTimer: Float = 0f
  private var spawnTimer: Float = 0.7f
  private var hitStopTimer: Float = 0f
  private var nextEntityId: Long = 1L
  private var stageKills: Int = 0
  private var playerMoveCount: Int = 0
  private var idleHintTimer: Float = 0f
  private var showHint: Boolean = true
  private var hudDirty: Boolean = true

  private val arenaMinX = 0.08f
  private val arenaMaxX = 0.92f
  private val stageKillGoal: Int
    get() = 10 + (stage - 1) * 4

  init {
    seedAmbientMotes()
    seedTitlePreviewEnemy()
  }

  private fun seedAmbientMotes() {
    ambientMotes.clear()
    repeat(26) {
      ambientMotes.add(
        AmbientMote(
          x = Random.nextFloat(),
          y = Random.nextFloat() * 0.74f,
          size = 0.6f + Random.nextFloat() * 1.1f,
          speedX = -0.015f - Random.nextFloat() * 0.025f,
          speedY = 0.008f + Random.nextFloat() * 0.018f,
          phase = Random.nextFloat() * 6.28f,
        ),
      )
    }
  }

  private fun seedTitlePreviewEnemy() {
    enemies.clear()
    enemies.add(
      Enemy(
        id = nextEntityId++,
        type = EnemyType.NORMAL,
        x = 0.74f,
        facingRight = false,
        hp = EnemyType.NORMAL.maxHp,
        maxHp = EnemyType.NORMAL.maxHp,
        walkPhase = 0f,
      ),
    )
    enemies.add(
      Enemy(
        id = nextEntityId++,
        type = EnemyType.RED_DEVIL,
        x = 0.88f,
        facingRight = false,
        hp = EnemyType.RED_DEVIL.maxHp,
        maxHp = EnemyType.RED_DEVIL.maxHp,
        walkPhase = 1.6f,
      ),
    )
  }

  fun startNewGame() {
    phase = GamePhase.PLAYING
    showHowToPlay = false
    hero = HeroState(x = 0.24f, facingRight = true, hp = HeroState.MAX_HP)
    enemies.clear()
    projectiles.clear()
    floatingHorns.clear()
    particles.clear()
    floatingTexts.clear()
    slashArcs.clear()
    targetMarkers.clear()
    lightSplashes.clear()
    blinkTrails.clear()
    spinningSwords.clear()

    score = 0
    horns = 0
    combo = 0
    comboTimer = 0f
    stage = 1
    stageKills = 0
    stageProgress = 0f
    isBossActive = false
    isNewRecord = false
    spawnTimer = 0.55f
    hitStopTimer = 0f
    screenShake = 0f
    playerMoveCount = 0
    idleHintTimer = 0f
    showHint = true
    bannerText = "Babak 1"
    bannerTimer = 1.6f

    // Place one friendly starting monster on the right so action begins immediately
    enemies.add(
      Enemy(
        id = nextEntityId++,
        type = EnemyType.NORMAL,
        x = 0.78f,
        facingRight = false,
        hp = EnemyType.NORMAL.maxHp,
        maxHp = EnemyType.NORMAL.maxHp,
        walkPhase = 0f,
      ),
    )
    onSoundEvent(GameSoundEvent.UI_TAP)
    emitHud(force = true)
  }

  fun pauseGame() {
    if (phase == GamePhase.PLAYING) {
      phase = GamePhase.PAUSED
      onSoundEvent(GameSoundEvent.UI_TAP)
      emitHud(force = true)
    }
  }

  fun resumeGame() {
    if (phase == GamePhase.PAUSED) {
      phase = GamePhase.PLAYING
      onSoundEvent(GameSoundEvent.UI_TAP)
      emitHud(force = true)
    }
  }

  fun returnToTitle() {
    phase = GamePhase.TITLE
    showHowToPlay = false
    hero = HeroState(x = 0.24f, facingRight = true, hp = HeroState.MAX_HP)
    projectiles.clear()
    floatingHorns.clear()
    slashArcs.clear()
    targetMarkers.clear()
    floatingTexts.clear()
    lightSplashes.clear()
    blinkTrails.clear()
    spinningSwords.clear()
    seedTitlePreviewEnemy()
    bannerText = null
    bannerTimer = 0f
    onSoundEvent(GameSoundEvent.UI_TAP)
    emitHud(force = true)
  }

  fun setShowHowToPlay(show: Boolean) {
    showHowToPlay = show
    onSoundEvent(GameSoundEvent.UI_TAP)
    emitHud(force = true)
  }

  fun setSoundEnabled(enabled: Boolean) {
    soundEnabled = enabled
    if (enabled) onSoundEvent(GameSoundEvent.UI_TAP)
    emitHud(force = true)
  }

  /**
   * Handle player touch on the arena.
   * - Tapping directly near a distant enemy throws a glowing cyan energy sword!
   * - Tapping anywhere on the lane dashes the hero smoothly to that X coordinate (auto-slashing enemies in reach).
   */
  fun onArenaTap(normX: Float, normY: Float, isDrag: Boolean = false) {
    if (phase != GamePhase.PLAYING) return
    if (hero.blinkTimer > 0f || hero.pose == HeroPose.HURT) return
    val clampedX = normX.coerceIn(arenaMinX, arenaMaxX)
    idleHintTimer = 0f
    if (!isDrag) {
      playerMoveCount++
      if (playerMoveCount >= 3) showHint = false
    }

    // Check if the tap targeted a monster at range (generous aiming + direction-based shooting!)
    val nearLane = normY >= 0.30f
    val tapRight = clampedX >= hero.x
    val tappedEnemy = if (!isDrag && nearLane) {
      val direct = enemies.minByOrNull { abs(it.x - clampedX) }?.takeIf { enemy ->
        abs(enemy.x - clampedX) <= enemy.type.radiusNorm + 0.19f &&
          abs(enemy.x - hero.x) > 0.10f
      }
      direct ?: enemies
        .filter { enemy -> (enemy.x >= hero.x) == tapRight && abs(enemy.x - hero.x) > 0.12f }
        .minByOrNull { abs(it.x - hero.x) }
        ?.takeIf { enemy -> abs(clampedX - hero.x) >= abs(enemy.x - hero.x) * 0.65f }
    } else {
      null
    }

    if (tappedEnemy != null && hero.throwCooldown <= 0f) {
      val dirRight = tappedEnemy.x >= hero.x
      val launchX = (hero.x + if (dirRight) 0.085f else -0.085f).coerceIn(0.02f, 0.98f)
      hero = hero.copy(
        facingRight = dirRight,
        pose = HeroPose.THROW,
        poseTimer = 0.22f,
        throwCooldown = hero.maxThrowCooldown,
        targetX = null,
      )
      projectiles.add(
        SwordProjectile(
          id = nextEntityId++,
          x = launchX,
          directionRight = dirRight,
        ),
      )
      // Bright muzzle flash / light splash right where the sword launches!
      lightSplashes.add(
        LightSplash(
          x = launchX,
          yHeightScale = 0.96f,
          directionRight = dirRight,
          isImpact = false,
          maxAge = 0.24f,
        ),
      )
      targetMarkers.clear()
      targetMarkers.add(TargetMarker(x = tappedEnemy.x, isEnemyLock = true))
      // Bright golden-cyan stars sparkling right behind the outstretched throwing hand!
      spawnStarBurst(x = hero.x - if (dirRight) 0.04f else -0.04f, y = 0.088f, count = 5)
      spawnBurst(
        x = launchX,
        y = 0.085f,
        count = 10,
        colorArgb = 0xFFC2FBF4,
        speed = 0.42f,
      )
      spawnBurst(
        x = launchX,
        y = 0.085f,
        count = 8,
        colorArgb = 0xFF47DDD0,
        speed = 0.30f,
      )
      screenShake = screenShake.coerceAtLeast(0.16f)
      onSoundEvent(GameSoundEvent.THROW)
      onHapticPulse(false)
      emitHud(force = true)
      return
    }

    // Move / Dash hero to the tapped lane position
    val dirRight = if (abs(clampedX - hero.x) > 0.01f) clampedX > hero.x else hero.facingRight
    hero = hero.copy(
      targetX = clampedX,
      facingRight = dirRight,
    )
    if (!isDrag) {
      targetMarkers.clear()
      targetMarkers.add(TargetMarker(x = clampedX, isEnemyLock = false))
    }
    hudDirty = true
  }

  fun tick(rawDt: Float) {
    val dt = rawDt.coerceIn(0f, 0.05f)
    worldTime += dt
    frameCounter++

    // Always animate ambient drifting motes smoothly
    updateAmbientMotes(dt)

    if (phase == GamePhase.PAUSED) return

    if (phase == GamePhase.TITLE) {
      // Gentle living diorama on the title screen
      hero = hero.copy(
        scarfPhase = hero.scarfPhase + dt * 5.2f,
        runPhase = hero.runPhase + dt * 1.4f,
      )
      for (i in enemies.indices) {
        val e = enemies[i]
        enemies[i] = e.copy(
          walkPhase = e.walkPhase + dt * if (e.type == EnemyType.RED_DEVIL) 5.5f else 3.2f,
          bobOffset = sin(worldTime * 3.0f + i * 1.8f) * 0.008f,
        )
      }
      return
    }

    if (phase == GamePhase.GAME_OVER) {
      hero = hero.copy(scarfPhase = hero.scarfPhase + dt * 3.2f)
      updateParticles(dt)
      updateFloatingTexts(dt)
      screenShake = (screenShake - dt * 2.8f).coerceAtLeast(0f)
      return
    }

    // Decay screen shake & banner regardless of hitstop
    screenShake = (screenShake - dt * 3.6f).coerceAtLeast(0f)
    if (bannerTimer > 0f) {
      bannerTimer = (bannerTimer - dt).coerceAtLeast(0f)
      if (bannerTimer == 0f) bannerText = null
      hudDirty = true
    }

    // Hitstop freeze frame for juicy sword impact feel
    if (hitStopTimer > 0f) {
      hitStopTimer = (hitStopTimer - dt).coerceAtLeast(0f)
      return
    }

    // Hint gently returns if player sits idle for 6 seconds
    if (!showHint) {
      idleHintTimer += dt
      if (idleHintTimer >= 6.5f) {
        showHint = true
        hudDirty = true
      }
    }

    // Combo decay timer
    if (combo > 0) {
      comboTimer -= dt
      if (comboTimer <= 0f) {
        combo = 0
        comboTimer = 0f
        hudDirty = true
      }
    }

    updateHero(dt)
    updateProjectiles(dt)
    updateEnemies(dt)
    updateSpawning(dt)
    updateFloatingHorns(dt)
    updateParticles(dt)
    updateSlashArcs(dt)
    updateTargetMarkers(dt)
    updateFloatingTexts(dt)
    updateLightSplashes(dt)
    updateBlinkTrails(dt)
    updateSpinningSwords(dt)

    if (hudDirty) {
      emitHud(force = false)
      hudDirty = false
    }
  }

  private fun updateAmbientMotes(dt: Float) {
    for (i in ambientMotes.indices) {
      val m = ambientMotes[i]
      var nx = m.x + m.speedX * dt
      var ny = m.y + m.speedY * dt + sin(worldTime * 1.4f + m.phase) * 0.004f * dt
      if (nx < -0.05f) nx = 1.05f
      if (ny > 0.78f) {
        ny = -0.04f
        nx = Random.nextFloat()
      }
      ambientMotes[i] = m.copy(x = nx, y = ny)
    }
  }

  private fun updateHero(dt: Float) {
    var h = hero
    val newCooldown = (h.throwCooldown - dt).coerceAtLeast(0f)
    val newInvuln = (h.invulnTimer - dt).coerceAtLeast(0f)
    val newHurt = (h.hurtFlash - dt * 3.5f).coerceAtLeast(0f)
    val newSlashFlash = (h.slashFlash - dt * 4.2f).coerceAtLeast(0f)
    val newBlinkGlow = (h.blinkGlow - dt * 3.2f).coerceAtLeast(0f)
    var newPoseTimer = (h.poseTimer - dt).coerceAtLeast(0f)

    // Ultra-fast blink-dash following the thrown sword!
    if (h.blinkTimer > 0f) {
      val safeDuration = h.blinkDuration.coerceAtLeast(0.01f)
      val nextBlink = (h.blinkTimer - dt).coerceAtLeast(0f)
      val t = 1f - (nextBlink / safeDuration).coerceIn(0f, 1f)
      // Sharp cubic ease-out so the hero snaps across the arena almost instantaneously
      val eased = 1f - (1f - t) * (1f - t) * (1f - t)
      val nx = (h.blinkStartX + (h.blinkEndX - h.blinkStartX) * eased).coerceIn(arenaMinX, arenaMaxX)
      val prevX = h.x
      cameraScroll += (nx - prevX) * 0.55f

      val arrived = nextBlink <= 0f
      if (arrived) {
        slashArcs.add(
          SlashArc(
            x = nx + if (h.blinkEndFacingRight) 0.045f else -0.045f,
            facingRight = h.blinkEndFacingRight,
          ),
        )
        spawnBurst(x = nx, y = 0.075f, count = 8, colorArgb = 0xFF47DDD0, speed = 0.30f)
      }

      hero = h.copy(
        x = nx,
        vx = if (arrived) 0f else (h.blinkEndX - h.blinkStartX) / h.blinkDuration,
        yOffset = if (arrived) 0f else 0.018f,
        facingRight = if (arrived) h.blinkEndFacingRight else h.facingRight,
        pose = if (arrived) HeroPose.SLASH else HeroPose.BLINK,
        poseTimer = if (arrived) 0.16f else nextBlink,
        invulnTimer = newInvuln.coerceAtLeast(if (arrived) 0.22f else 0.35f),
        throwCooldown = newCooldown,
        slashFlash = if (arrived) 1f else newSlashFlash,
        slashDirectionRight = h.blinkEndFacingRight,
        scarfPhase = h.scarfPhase + dt * 26f,
        hurtFlash = newHurt,
        blinkTimer = nextBlink,
        blinkGlow = if (arrived) 0.75f else 1f,
      )
      return
    }

    var newPose = h.pose
    var newX = h.x
    var newVx = h.vx
    var newTargetX = h.targetX
    var newRunPhase = h.runPhase
    var newFacing = h.facingRight
    var newYOffset = h.yOffset

    val target = newTargetX
    if (target != null && newPose != HeroPose.HURT) {
      val diff = target - newX
      val dist = abs(diff)
      val moveSpeed = 1.38f
      if (dist <= 0.015f) {
        newX = target
        newVx = 0f
        newTargetX = null
        newYOffset = 0f
      } else {
        val dir = if (diff > 0f) 1f else -1f
        newFacing = dir > 0f
        val step = (moveSpeed * dt).coerceAtMost(dist)
        newX = (newX + dir * step).coerceIn(arenaMinX, arenaMaxX)
        newVx = dir * moveSpeed
        newRunPhase += dt * 20f
        newYOffset = abs(sin(newRunPhase)) * 0.018f
        if (newPoseTimer <= 0f) {
          newPose = HeroPose.RUN
        }
        // Crisp light puff trail at feet while zipping rapidly
        if (Random.nextFloat() < 0.55f) {
          particles.add(
            Particle(
              x = newX - dir * 0.03f,
              y = 0.010f,
              vx = -dir * (0.06f + Random.nextFloat() * 0.08f),
              vy = 0.03f + Random.nextFloat() * 0.05f,
              size = 3.5f + Random.nextFloat() * 4.5f,
              colorArgb = 0xFFF6ECD1,
              life = 0.24f,
              maxLife = 0.24f,
              gravity = 0.1f,
            ),
          )
        }
      }
      cameraScroll += newVx * dt * 0.45f
    } else if (newPose == HeroPose.HURT) {
      newX = (newX + newVx * dt).coerceIn(arenaMinX, arenaMaxX)
      newVx *= 0.88f
      newYOffset = 0f
    } else {
      newVx = 0f
      newYOffset = 0f
      if (newPoseTimer <= 0f) {
        newPose = HeroPose.IDLE
      }
    }

    if (newPoseTimer <= 0f && newPose != HeroPose.RUN) {
      newPose = HeroPose.IDLE
    }

    hero = h.copy(
      x = newX,
      yOffset = newYOffset,
      vx = newVx,
      facingRight = newFacing,
      targetX = newTargetX,
      pose = newPose,
      poseTimer = newPoseTimer,
      runPhase = newRunPhase,
      invulnTimer = newInvuln,
      throwCooldown = newCooldown,
      slashFlash = newSlashFlash,
      scarfPhase = h.scarfPhase + dt * (5.5f + abs(newVx) * 14f),
      hurtFlash = newHurt,
      blinkGlow = newBlinkGlow,
    )

    // Auto melee slash when hero reaches an enemy while moving or slashing (do not interrupt a ranged THROW!)
    if (hero.pose != HeroPose.HURT && hero.pose != HeroPose.THROW) {
      val isMovingOrActing = abs(hero.vx) > 0.08f || hero.pose == HeroPose.SLASH
      val meleeReach = if (isMovingOrActing) 0.135f else 0.095f
      val meleeTarget = enemies.firstOrNull { enemy ->
        abs(enemy.x - hero.x) <= enemy.type.radiusNorm + meleeReach &&
          enemy.knockbackVx == 0f
      }
      if (meleeTarget != null && isMovingOrActing) {
        performMeleeSlash(meleeTarget)
      }
    }
  }

  private fun performMeleeSlash(enemy: Enemy) {
    val slashRight = enemy.x >= hero.x
    hero = hero.copy(
      facingRight = slashRight,
      pose = HeroPose.SLASH,
      poseTimer = 0.22f,
      slashFlash = 1f,
      slashDirectionRight = slashRight,
    )
    slashArcs.add(SlashArc(x = hero.x + if (slashRight) 0.055f else -0.055f, facingRight = slashRight))
    onSoundEvent(GameSoundEvent.SLASH)
    damageEnemy(enemyId = enemy.id, hitFromRight = !slashRight, isProjectile = false)
  }

  private fun updateProjectiles(dt: Float) {
    val updatedProjectiles = mutableListOf<SwordProjectile>()
    for (p in projectiles) {
      val dir = if (p.directionRight) 1f else -1f
      val nextX = p.x + dir * p.speed * dt
      val nextLife = p.life - dt
      var triggeredBlink = p.hasTriggeredBlink

      // Swept X interval prevents fast sword shots from tunneling past tiny monsters on frame drops
      val minSweepX = minOf(p.x, nextX)
      val maxSweepX = maxOf(p.x, nextX)
      val hitEnemies = enemies
        .filter { enemy ->
          enemy.id !in p.piercedEnemyIds &&
            enemy.x >= minSweepX - (enemy.type.radiusNorm + 0.075f) &&
            enemy.x <= maxSweepX + (enemy.type.radiusNorm + 0.075f)
        }
        .sortedBy { abs(it.x - p.x) }

      var keepSword = nextLife > 0f && nextX > -0.15f && nextX < 1.15f
      val hitEnemy = hitEnemies.firstOrNull()
      if (hitEnemy != null) {
        p.piercedEnemyIds.add(hitEnemy.id)
        val enemyX = hitEnemy.x
        val enemyWillSurvive = hitEnemy.hp > 1

        // Bright impact light splash right on the enemy!
        lightSplashes.add(
          LightSplash(
            x = enemyX,
            yHeightScale = 0.96f,
            directionRight = p.directionRight,
            isImpact = true,
            maxAge = 0.30f,
          ),
        )

        // The instant the sword reaches the enemy, hero blinks swiftly following the sword direction!
        if (!triggeredBlink) {
          triggeredBlink = true
          triggerHeroBlinkStrike(
            enemyX = enemyX,
            enemyRadius = hitEnemy.type.radiusNorm,
            directionRight = p.directionRight,
            faceBackAtEnemy = enemyWillSurvive,
          )
        }

        damageEnemy(enemyId = hitEnemy.id, hitFromRight = !p.directionRight, isProjectile = true)
        keepSword = false
      }

      if (keepSword) {
        updatedProjectiles.add(p.copy(x = nextX, life = nextLife, hasTriggeredBlink = triggeredBlink))
      }
    }
    projectiles.clear()
    projectiles.addAll(updatedProjectiles)
  }

  private fun triggerHeroBlinkStrike(
    enemyX: Float,
    enemyRadius: Float,
    directionRight: Boolean,
    faceBackAtEnemy: Boolean,
  ) {
    val dir = if (directionRight) 1f else -1f
    val fromX = hero.x
    // Snap cleanly across the enemy in the sword's direction (like a samurai flash-step!)
    val pastOffset = enemyRadius + 0.09f
    val targetX = (enemyX + dir * pastOffset).coerceIn(arenaMinX, arenaMaxX)
    val endFacingRight = if (faceBackAtEnemy) !directionRight else directionRight

    blinkTrails.add(
      BlinkTrail(
        fromX = fromX,
        toX = targetX,
        directionRight = directionRight,
        maxAge = 0.34f,
      ),
    )

    // Sparkling 4-pt gold stars at departure ghost point just like the video!
    spawnStarBurst(x = fromX, y = 0.088f, count = 6)

    hero = hero.copy(
      blinkStartX = fromX,
      blinkEndX = targetX,
      blinkTimer = hero.blinkDuration,
      blinkEndFacingRight = endFacingRight,
      facingRight = directionRight,
      pose = HeroPose.BLINK,
      poseTimer = hero.blinkDuration,
      invulnTimer = hero.invulnTimer.coerceAtLeast(0.38f),
      targetX = null,
      blinkGlow = 1f,
    )
    onSoundEvent(GameSoundEvent.BLINK_DASH)
  }

  private fun damageEnemy(enemyId: Long, hitFromRight: Boolean, isProjectile: Boolean) {
    val idx = enemies.indexOfFirst { it.id == enemyId }
    if (idx < 0) return
    val e = enemies[idx]
    val newHp = e.hp - 1
    val pushDir = if (hitFromRight) -1f else 1f

    if (newHp <= 0) {
      enemies.removeAt(idx)
      combo++
      comboTimer = 2.65f
      val pointsGained = e.type.basePoints * combo.coerceAtMost(8)
      score += pointsGained
      if (score > bestScore) {
        bestScore = score
        isNewRecord = true
        onBestScoreChanged(bestScore)
      }

      // Track heal streak — every 14 kills restores 1 lost red dot!
      var healed = false
      var newHealStreak = hero.healStreak + 1
      var newHeroHp = hero.hp
      if (newHealStreak >= 14 && newHeroHp < hero.maxHp) {
        newHeroHp++
        newHealStreak = 0
        healed = true
      }
      hero = hero.copy(hp = newHeroHp, healStreak = newHealStreak)

      // Spawn sharp triangular debris shards & twinkling gold stars (exact video feel!)
      val dropColor = when (e.type) {
        EnemyType.RED_DEVIL, EnemyType.BOSS_DEVIL -> 0xFFDC2E2A
        EnemyType.BIG -> 0xFF7B3222
        else -> 0xFF9C422B
      }
      spawnShardBurst(x = e.x, y = e.type.radiusNorm + 0.02f, count = if (e.type == EnemyType.BOSS_DEVIL) 16 else 8, colorArgb = dropColor)
      spawnStarBurst(x = e.x, y = e.type.radiusNorm + 0.05f, count = if (e.type == EnemyType.BOSS_DEVIL) 9 else 5)
      spawnBurst(x = e.x, y = e.type.radiusNorm, count = 6, colorArgb = if (isProjectile) 0xFF47DDD0 else 0xFFF8ECD4, speed = 0.38f)

      // Launch spinning cyan sword upward on blink-strike kill (just like 00:10 in the video!)
      if (isProjectile) {
        val dirSign = if (hitFromRight) -1f else 1f
        spinningSwords.add(
          SpinningSword(
            x = e.x,
            y = 0.11f,
            vx = dirSign * 0.14f,
            vy = 0.62f,
            rotation = if (dirSign > 0f) -25f else 205f,
            rotSpeed = dirSign * 640f,
          ),
        )
      }

      repeat(e.type.hornDrop) { i ->
        floatingHorns.add(
          FloatingHorn(
            id = nextEntityId++,
            x = e.x,
            y = e.type.radiusNorm + 0.02f,
            vx = (Random.nextFloat() - 0.5f) * 0.28f + i * 0.03f,
            vy = 0.28f + Random.nextFloat() * 0.20f,
            rotation = Random.nextFloat() * 360f,
          ),
        )
      }

      // Punchy Indonesian perfect-timing callout matching "في اللحظة!"
      if (isProjectile || combo >= 2) {
        val calloutText = if (isProjectile) "Sekejap!" else "Tepat!"
        floatingTexts.add(
          FloatingText(
            id = nextEntityId++,
            text = calloutText,
            x = e.x.coerceIn(0.18f, 0.82f),
            y = e.type.radiusNorm * 2.5f + 0.11f,
            maxAge = 0.62f,
            isCallout = true,
          ),
        )
      }

      floatingTexts.add(
        FloatingText(
          id = nextEntityId++,
          text = "+$pointsGained",
          x = e.x,
          y = e.type.radiusNorm * 1.9f + 0.04f,
          isCombo = combo >= 3,
        ),
      )
      if (healed) {
        floatingTexts.add(
          FloatingText(
            id = nextEntityId++,
            text = "+1 ♥",
            x = hero.x,
            y = 0.22f,
            isHealing = true,
          ),
        )
      }

      screenShake = if (e.type == EnemyType.BOSS_DEVIL) 0.9f else if (e.type == EnemyType.RED_DEVIL || e.type == EnemyType.BIG) 0.45f else 0.26f
      hitStopTimer = if (e.type == EnemyType.BOSS_DEVIL) 0.09f else 0.032f
      onSoundEvent(GameSoundEvent.ENEMY_DEFEAT)
      onHapticPulse(e.type == EnemyType.BOSS_DEVIL || e.type == EnemyType.RED_DEVIL)

      if (e.type == EnemyType.BOSS_DEVIL) {
        advanceToNextStage()
      } else if (!isBossActive) {
        stageKills++
        stageProgress = (stageKills.toFloat() / stageKillGoal.toFloat()).coerceIn(0f, 1f)
        if (stageProgress >= 1f) {
          spawnBossDevil()
        }
      }
      hudDirty = true
    } else {
      enemies[idx] = e.copy(
        hp = newHp,
        hitFlash = 1f,
        squash = 0.38f,
        knockbackVx = pushDir * (if (e.type == EnemyType.BOSS_DEVIL) 0.32f else 0.55f),
      )
      spawnBurst(x = e.x, y = e.type.radiusNorm, count = 6, colorArgb = 0xFFFDF3E1, speed = 0.32f)
      screenShake = 0.22f
      hitStopTimer = 0.025f
      onHapticPulse(false)
    }
  }

  private fun spawnBossDevil() {
    isBossActive = true
    val spawnRight = hero.x < 0.5f
    val bossHp = 4 + stage * 2
    enemies.add(
      Enemy(
        id = nextEntityId++,
        type = EnemyType.BOSS_DEVIL,
        x = if (spawnRight) 1.08f else -0.08f,
        facingRight = !spawnRight,
        hp = bossHp,
        maxHp = bossHp,
        walkPhase = 0f,
      ),
    )
    bannerText = "Bos Red Devil!"
    bannerTimer = 2.0f
    screenShake = 0.55f
    onSoundEvent(GameSoundEvent.BOSS_SPAWN)
    hudDirty = true
  }

  private fun advanceToNextStage() {
    stage++
    stageKills = 0
    stageProgress = 0f
    isBossActive = false
    val bonus = stage * 50
    score += bonus
    if (score > bestScore) {
      bestScore = score
      isNewRecord = true
      onBestScoreChanged(bestScore)
    }
    if (hero.hp < hero.maxHp) {
      hero = hero.copy(hp = hero.hp + 1)
    }
    bannerText = "Babak $stage!"
    bannerTimer = 2.0f
    onSoundEvent(GameSoundEvent.STAGE_CLEAR)
    spawnBurst(x = hero.x, y = 0.14f, count = 20, colorArgb = 0xFFF5B742, speed = 0.52f)
    hudDirty = true
  }

  private fun updateEnemies(dt: Float) {
    val iter = enemies.iterator()
    val updated = mutableListOf<Enemy>()
    var heroWasHit = false
    var hitFromRight = true

    while (iter.hasNext()) {
      var e = iter.next()
      val stageSpeedScale = 1f + (stage - 1) * 0.09f
      var nextX = e.x
      var nextKnock = e.knockbackVx
      var nextFacing = hero.x > e.x

      if (abs(nextKnock) > 0.02f) {
        nextX += nextKnock * dt
        nextKnock *= 0.86f
      } else {
        nextKnock = 0f
        val dir = if (hero.x > e.x) 1f else -1f
        val redDevilSurge = if (e.type == EnemyType.RED_DEVIL && sin(worldTime * 4f + e.id) > 0.65f) 1.45f else 1f
        nextX += dir * e.type.baseSpeed * stageSpeedScale * redDevilSurge * dt
      }

      val walkRate = when (e.type) {
        EnemyType.TINY -> 14f
        EnemyType.RED_DEVIL -> 10f
        EnemyType.BIG -> 5.2f
        EnemyType.BOSS_DEVIL -> 4.6f
        EnemyType.NORMAL -> 7.5f
      }
      val nextPhase = e.walkPhase + dt * walkRate
      val bob = when (e.type) {
        EnemyType.TINY -> abs(sin(nextPhase)) * 0.026f
        EnemyType.RED_DEVIL -> sin(nextPhase * 0.8f) * 0.018f + 0.024f // slight floating hover!
        EnemyType.BOSS_DEVIL -> abs(sin(nextPhase)) * 0.016f + 0.012f
        else -> abs(sin(nextPhase)) * 0.014f
      }

      e = e.copy(
        x = nextX.coerceIn(-0.18f, 1.18f),
        facingRight = nextFacing,
        walkPhase = nextPhase,
        hitFlash = (e.hitFlash - dt * 5f).coerceAtLeast(0f),
        squash = (e.squash - dt * 3f).coerceAtLeast(0f),
        knockbackVx = nextKnock,
        bobOffset = bob,
      )

      // Check collision damage with hero when hero is vulnerable & not actively slashing
      val dist = abs(e.x - hero.x)
      val touchRadius = e.type.radiusNorm + 0.042f
      if (!heroWasHit && dist < touchRadius && hero.invulnTimer <= 0f && hero.pose != HeroPose.SLASH && e.knockbackVx == 0f) {
        heroWasHit = true
        hitFromRight = e.x >= hero.x
        // Bump enemy slightly backward so player has clean recovery room
        e = e.copy(knockbackVx = if (hitFromRight) 0.36f else -0.36f)
      }

      updated.add(e)
    }

    enemies.clear()
    enemies.addAll(updated)

    if (heroWasHit) {
      applyHeroDamage(hitFromRight)
    }
  }

  private fun applyHeroDamage(hitFromRight: Boolean) {
    val newHp = (hero.hp - 1).coerceAtLeast(0)
    val knockDir = if (hitFromRight) -1f else 1f
    combo = 0
    comboTimer = 0f
    hero = hero.copy(
      hp = newHp,
      invulnTimer = 1.35f,
      hurtFlash = 1f,
      pose = HeroPose.HURT,
      poseTimer = 0.28f,
      vx = knockDir * 0.38f,
      targetX = null,
      healStreak = 0,
    )
    screenShake = 0.65f
    spawnBurst(x = hero.x, y = 0.08f, count = 12, colorArgb = 0xFFE04536, speed = 0.42f)
    onSoundEvent(GameSoundEvent.HERO_HURT)
    onHapticPulse(true)

    if (newHp <= 0) {
      phase = GamePhase.GAME_OVER
      onSoundEvent(GameSoundEvent.GAME_OVER)
    }
    hudDirty = true
  }

  private fun updateSpawning(dt: Float) {
    val maxEnemies = if (isBossActive) 2 else (4 + stage).coerceAtMost(8)
    if (enemies.size >= maxEnemies) return

    spawnTimer -= dt
    if (spawnTimer > 0f) return

    val baseInterval = (1.65f - (stage - 1) * 0.14f).coerceAtLeast(0.72f)
    spawnTimer = if (isBossActive) 2.9f else baseInterval + Random.nextFloat() * 0.5f

    // Pick enemy type mixing small, normal, big, and Red Devil!
    val roll = Random.nextFloat()
    val chosenType = when {
      isBossActive -> if (roll < 0.5f) EnemyType.TINY else EnemyType.NORMAL
      stage == 1 && stageKills < 2 -> EnemyType.NORMAL
      roll < 0.28f -> EnemyType.TINY
      roll < 0.58f -> EnemyType.NORMAL
      roll < 0.78f -> EnemyType.BIG
      else -> EnemyType.RED_DEVIL
    }

    val fromRight = if (stage == 1 && stageKills < 3) true else Random.nextFloat() < 0.62f
    val spawnX = if (fromRight) 1.07f else -0.07f
    enemies.add(
      Enemy(
        id = nextEntityId++,
        type = chosenType,
        x = spawnX,
        facingRight = !fromRight,
        hp = chosenType.maxHp,
        maxHp = chosenType.maxHp,
        walkPhase = Random.nextFloat() * 6.28f,
      ),
    )

    // Tiny monsters love to appear in a cheeky pair!
    if (chosenType == EnemyType.TINY && enemies.size < maxEnemies && Random.nextFloat() < 0.65f) {
      enemies.add(
        Enemy(
          id = nextEntityId++,
          type = EnemyType.TINY,
          x = if (fromRight) 1.15f else -0.15f,
          facingRight = !fromRight,
          hp = EnemyType.TINY.maxHp,
          maxHp = EnemyType.TINY.maxHp,
          walkPhase = Random.nextFloat() * 6.28f,
        ),
      )
    }
  }

  private fun updateFloatingHorns(dt: Float) {
    val iter = floatingHorns.iterator()
    val updated = mutableListOf<FloatingHorn>()
    while (iter.hasNext()) {
      var fh = iter.next()
      val age = fh.age + dt
      if (age < 0.36f) {
        fh = fh.copy(
          x = fh.x + fh.vx * dt,
          y = (fh.y + fh.vy * dt).coerceAtLeast(0.02f),
          vy = fh.vy - 1.05f * dt,
          age = age,
          rotation = fh.rotation + dt * 360f,
        )
        updated.add(fh)
      } else {
        // Magnetize smoothly up toward the top-right horn counter!
        val dx = 0.88f - fh.x
        val dy = 0.86f - fh.y
        val dist = kotlin.math.sqrt(dx * dx + dy * dy)
        if (dist < 0.06f || age > 1.4f) {
          horns++
          totalHorns++
          onTotalHornsChanged(totalHorns)
          onSoundEvent(GameSoundEvent.HORN_PICKUP)
          hudDirty = true
        } else {
          val pull = 1.65f * dt
          fh = fh.copy(
            x = fh.x + (dx / dist) * pull,
            y = fh.y + (dy / dist) * pull,
            age = age,
            rotation = fh.rotation + dt * 420f,
          )
          updated.add(fh)
        }
      }
    }
    floatingHorns.clear()
    floatingHorns.addAll(updated)
  }

  private fun updateParticles(dt: Float) {
    val iter = particles.iterator()
    val updated = mutableListOf<Particle>()
    while (iter.hasNext()) {
      val p = iter.next()
      val nextLife = p.life - dt
      if (nextLife > 0f) {
        updated.add(
          p.copy(
            x = p.x + p.vx * dt,
            y = (p.y + p.vy * dt).coerceAtLeast(0f),
            vy = p.vy - p.gravity * dt,
            life = nextLife,
            rotation = p.rotation + p.rotSpeed * dt,
          ),
        )
      }
    }
    particles.clear()
    particles.addAll(if (updated.size > 140) updated.takeLast(140) else updated)
  }

  private fun updateSlashArcs(dt: Float) {
    val updated = slashArcs.mapNotNull { arc ->
      val nextAge = arc.age + dt
      if (nextAge < arc.maxAge) arc.copy(age = nextAge) else null
    }
    slashArcs.clear()
    slashArcs.addAll(if (updated.size > 10) updated.takeLast(10) else updated)
  }

  private fun updateTargetMarkers(dt: Float) {
    val updated = targetMarkers.mapNotNull { m ->
      val nextAge = m.age + dt
      if (nextAge < m.maxAge) m.copy(age = nextAge) else null
    }
    targetMarkers.clear()
    targetMarkers.addAll(if (updated.size > 6) updated.takeLast(6) else updated)
  }

  private fun updateFloatingTexts(dt: Float) {
    val updated = floatingTexts.mapNotNull { t ->
      val nextAge = t.age + dt
      if (nextAge < t.maxAge) t.copy(age = nextAge, y = t.y + dt * 0.14f) else null
    }
    floatingTexts.clear()
    floatingTexts.addAll(if (updated.size > 18) updated.takeLast(18) else updated)
  }

  private fun updateLightSplashes(dt: Float) {
    val updated = lightSplashes.mapNotNull { s ->
      val nextAge = s.age + dt
      if (nextAge < s.maxAge) s.copy(age = nextAge) else null
    }
    lightSplashes.clear()
    lightSplashes.addAll(if (updated.size > 10) updated.takeLast(10) else updated)
  }

  private fun updateBlinkTrails(dt: Float) {
    val updated = blinkTrails.mapNotNull { b ->
      val nextAge = b.age + dt
      if (nextAge < b.maxAge) b.copy(age = nextAge) else null
    }
    blinkTrails.clear()
    blinkTrails.addAll(if (updated.size > 8) updated.takeLast(8) else updated)
  }

  private fun updateSpinningSwords(dt: Float) {
    val updated = spinningSwords.mapNotNull { s ->
      val nextAge = s.age + dt
      if (nextAge < s.maxAge) {
        s.copy(
          x = s.x + s.vx * dt,
          y = s.y + s.vy * dt,
          vy = s.vy - 1.55f * dt,
          rotation = s.rotation + s.rotSpeed * dt,
          age = nextAge,
        )
      } else {
        null
      }
    }
    spinningSwords.clear()
    spinningSwords.addAll(if (updated.size > 6) updated.takeLast(6) else updated)
  }

  private fun spawnShardBurst(x: Float, y: Float, count: Int, colorArgb: Long) {
    repeat(count) {
      val angle = Random.nextFloat() * 6.28318f
      val mag = 0.25f + Random.nextFloat() * 0.42f
      particles.add(
        Particle(
          x = x,
          y = y,
          vx = cos(angle) * mag,
          vy = abs(sin(angle)) * mag + 0.16f,
          size = 7f + Random.nextFloat() * 6f,
          colorArgb = colorArgb,
          life = 0.42f + Random.nextFloat() * 0.28f,
          maxLife = 0.70f,
          gravity = 1.15f,
          shape = ParticleShape.TRIANGLE_SHARD,
          rotation = Random.nextFloat() * 360f,
          rotSpeed = (Random.nextFloat() - 0.5f) * 680f,
        ),
      )
    }
  }

  private fun spawnStarBurst(x: Float, y: Float, count: Int) {
    repeat(count) {
      val spreadX = (Random.nextFloat() - 0.5f) * 0.24f
      val spreadY = (Random.nextFloat() - 0.2f) * 0.22f
      particles.add(
        Particle(
          x = x + spreadX * 0.45f,
          y = y + spreadY * 0.35f,
          vx = spreadX * 0.5f,
          vy = 0.08f + Random.nextFloat() * 0.16f,
          size = 8f + Random.nextFloat() * 8f,
          colorArgb = if (it % 2 == 0) 0xFFF8C64B else 0xFFFDF3E1,
          life = 0.36f + Random.nextFloat() * 0.26f,
          maxLife = 0.62f,
          gravity = 0.08f,
          shape = ParticleShape.STAR_4PT,
          rotation = Random.nextFloat() * 45f,
          rotSpeed = 90f,
        ),
      )
    }
  }

  private fun spawnBurst(x: Float, y: Float, count: Int, colorArgb: Long, speed: Float) {
    repeat(count) {
      val angle = Random.nextFloat() * 6.28318f
      val mag = speed * (0.35f + Random.nextFloat() * 0.85f)
      particles.add(
        Particle(
          x = x,
          y = y,
          vx = cos(angle) * mag,
          vy = abs(sin(angle)) * mag + 0.12f,
          size = 3f + Random.nextFloat() * 4.5f,
          colorArgb = colorArgb,
          life = 0.28f + Random.nextFloat() * 0.28f,
          maxLife = 0.56f,
        ),
      )
    }
  }

  private fun emitHud(force: Boolean) {
    val snapshot = GameHudState(
      phase = phase,
      score = score,
      bestScore = bestScore,
      horns = horns,
      totalHorns = totalHorns,
      combo = combo,
      stage = stage,
      stageProgress = stageProgress,
      isBossActive = isBossActive,
      isNewRecord = isNewRecord,
      soundEnabled = soundEnabled,
      showHint = showHint,
      showHowToPlay = showHowToPlay,
      bannerText = bannerText,
      bannerAlpha = (bannerTimer / 0.5f).coerceIn(0f, 1f),
      hp = hero.hp,
      maxHp = hero.maxHp,
    )
    if (force || snapshot != _hudState.value) {
      _hudState.value = snapshot
    }
  }
}
