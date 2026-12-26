package com.example.game

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pure Kotlin 60fps simulation engine for Balap Oli.
 * Uses normalized road coordinates: road spans [ROAD_LEFT, ROAD_RIGHT] across 4 lanes.
 */
class GameEngine(
  private var bestScore: Int,
  private var garageBarrels: Int,
  private var soundEnabled: Boolean,
  private var upgrades: UpgradeLevels,
  private val onSoundEvent: (GameSoundEvent) -> Unit,
  private val onBestScoreChanged: (Int) -> Unit,
  private val onGarageBarrelsChanged: (Int) -> Unit,
  private val onUpgradesChanged: (UpgradeLevels) -> Unit,
  private val onHapticPulse: (isHeavy: Boolean) -> Unit,
) {
  companion object {
    const val ROAD_LEFT = 0.145f
    const val ROAD_RIGHT = 0.855f
    const val ROAD_WIDTH = ROAD_RIGHT - ROAD_LEFT
    const val PLAYER_MIN_X = ROAD_LEFT + 0.055f
    const val PLAYER_MAX_X = ROAD_RIGHT - 0.055f
    const val TOTAL_RACERS = 9
    const val RACE_LENGTH = 3600f
    const val VISIBLE_METERS_AHEAD = 360f
    const val VISIBLE_METERS_BEHIND = 140f
    const val TURBO_SPEED_MULTIPLIER = 10f
  }

  private val _hudState = MutableStateFlow(
    GameHudState(
      phase = GamePhase.TITLE,
      bestScore = bestScore,
      garageBarrels = garageBarrels,
      soundEnabled = soundEnabled,
      upgrades = upgrades,
    ),
  )
  val hudState: StateFlow<GameHudState> = _hudState.asStateFlow()

  // Live simulation collections read directly by Canvas draw pass
  var phase: GamePhase = GamePhase.TITLE
    private set
  var player: PlayerBike = PlayerBike()
    private set
  val rivals = mutableListOf<RivalBike>()
  val oilPuddles = mutableListOf<OilPuddle>()
  val coins = mutableListOf<CoinItem>()
  val sideProps = mutableListOf<SideProp>()
  val particles = mutableListOf<Particle>()
  val callouts = mutableListOf<FloatingCallout>()
  val wreckMarks = mutableListOf<WreckMark>()

  var worldTime: Float = 0f
    private set
  var screenShake: Float = 0f
    private set
  var score: Int = 0
    private set
  var raceBarrels: Int = 0
    private set
  var finishBonusBarrels: Int = 0
    private set
  var position: Int = 8
    private set
  var isNewRecord: Boolean = false
    private set
  var turboStabilActive: Boolean = false
    private set
  var turboArmed: Boolean = false
    private set
  var speedBoostMultiplier: Int = 1
    private set
  var isWrecked: Boolean = false
    private set
  var frameCounter: Long = 0L
    private set

  private var nextId = 1L
  private var oilDropTimer = 0f
  private var oilFlipColor = false
  private var oilSoundTimer = 0f
  private var coinSpawnDistance = 120f
  private var sidePropDistance = 0f
  private var hudDirty = true
  private var finishScrollTimer = 0f
  private var spawnProtectionTimer = 0f
  private var shieldFlashTimer = 0f
  private var leftTapCount = 0
  private var rightTapCount = 0
  private var leftReadyTimer = 0f
  private var tapGapTimer = 0f
  private var prevPlayerDistance = 0f
  private var finishLeftTaps = 0
  private var finishRightTaps = 0
  private var pauseClickCount = 0
  private var muteClickCount = 0
  private var speedBoostLevel = 0

  private val laneCenters = List(4) { i ->
    ROAD_LEFT + ROAD_WIDTH * (0.125f + i * 0.25f)
  }

  init {
    setupTitleDiorama()
  }

  private fun setupTitleDiorama() {
    player = PlayerBike(
      x = laneCenters[3],
      targetX = laneCenters[3],
      distance = 420f,
      speed = 110f,
      oil = 0.85f,
      isSprayingOil = true,
    )
    rivals.clear()
    oilPuddles.clear()
    coins.clear()
    sideProps.clear()
    particles.clear()
    callouts.clear()
    spawnRivals(baseDistance = 420f)
    seedInitialProps(0f)
    // Pre-seed a short vibrant pink-teal oil trail right on the title screen!
    for (i in 0 until 14) {
      oilPuddles.add(
        OilPuddle(
          id = nextId++,
          x = laneCenters[3] + sin(i * 0.7f) * 0.015f,
          distance = 420f - i * 11f,
          radiusNorm = 0.042f,
          isPink = i % 2 == 0,
        ),
      )
    }
    // Tempting coin line down lane 1
    for (i in 0 until 6) {
      coins.add(
        CoinItem(
          id = nextId++,
          x = laneCenters[1],
          distance = 460f + i * 36f,
          phase = i * 0.5f,
        ),
      )
    }
  }

  fun startNewRace() {
    phase = GamePhase.PLAYING
    val maxOilVal = 1f + upgrades.tank * 0.28f
    val startWithTurbo = turboArmed
    turboArmed = false
    finishLeftTaps = 0
    finishRightTaps = 0

    player = PlayerBike(
      x = laneCenters[2],
      targetX = laneCenters[2],
      distance = 0f,
      speed = if (startWithTurbo) 900f else 128f,
      oil = maxOilVal,
      maxOil = maxOilVal,
      isSprayingOil = false,
    )
    rivals.clear()
    oilPuddles.clear()
    coins.clear()
    sideProps.clear()
    particles.clear()
    callouts.clear()
    wreckMarks.clear()

    score = 0
    raceBarrels = 0
    finishBonusBarrels = 0
    isNewRecord = false
    turboStabilActive = startWithTurbo
    isWrecked = false
    screenShake = 0f
    oilDropTimer = 0f
    oilSoundTimer = 0f
    coinSpawnDistance = 110f
    sidePropDistance = 0f
    finishScrollTimer = 0f
    spawnProtectionTimer = 0.8f
    shieldFlashTimer = 0f
    leftTapCount = 0
    rightTapCount = 0
    leftReadyTimer = 0f
    tapGapTimer = 0f
    prevPlayerDistance = 0f

    spawnRivals(baseDistance = 0f)
    seedInitialProps(-120f)
    spawnCoinStrip(startDist = 110f)
    position = computeRank()
    if (startWithTurbo) {
      callouts.add(
        FloatingCallout(
          id = nextId++,
          text = "TURBO 10x!",
          x = player.x.coerceIn(0.26f, 0.74f),
          screenY = player.screenY - 0.10f,
          maxAge = 1.1f,
          isPink = false,
        ),
      )
      onSoundEvent(GameSoundEvent.UPGRADE)
      onHapticPulse(true)
    } else {
      onSoundEvent(GameSoundEvent.UI_TAP)
    }
    emitHud(force = true)
  }

  fun pauseGame() {
    if (phase == GamePhase.PLAYING) {
      phase = GamePhase.PAUSED
      player = player.copy(isSprayingOil = false)
      pauseClickCount++
      checkPauseMuteSpeedCombo()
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
    setupTitleDiorama()
    onSoundEvent(GameSoundEvent.UI_TAP)
    emitHud(force = true)
  }

  fun setSoundEnabled(enabled: Boolean) {
    soundEnabled = enabled
    muteClickCount++
    val triggered = checkPauseMuteSpeedCombo()
    if (enabled && !triggered) onSoundEvent(GameSoundEvent.UI_TAP)
    emitHud(force = true)
  }

  private fun checkPauseMuteSpeedCombo(): Boolean {
    if (pauseClickCount >= 4 && muteClickCount >= 3) {
      pauseClickCount -= 4
      muteClickCount -= 3
      speedBoostLevel++
      val mult = (1 shl speedBoostLevel.coerceAtMost(3)).coerceAtMost(10)
      speedBoostMultiplier = mult
      onSoundEvent(GameSoundEvent.UPGRADE)
      onHapticPulse(true)
      if (phase == GamePhase.PLAYING || phase == GamePhase.PAUSED) {
        callouts.add(
          FloatingCallout(
            id = nextId++,
            text = "KEBUT ${mult}x!",
            x = player.x.coerceIn(0.26f, 0.74f),
            screenY = player.screenY - 0.10f,
            maxAge = 1.0f,
            isPink = false,
          ),
        )
        repeat(18) {
          val angle = Random.nextFloat() * 6.283f
          val spd = 0.12f + Random.nextFloat() * 0.24f
          particles.add(
            Particle(
              x = player.x,
              screenY = player.screenY,
              vx = kotlin.math.cos(angle) * spd,
              vy = kotlin.math.sin(angle) * spd,
              size = 5.5f + Random.nextFloat() * 4f,
              colorArgb = if (it % 2 == 0) 0xFFF6C343 else 0xFFF25C54,
              life = 0.45f,
              maxLife = 0.45f,
            ),
          )
        }
      }
      return true
    }
    return false
  }

  fun setSteerTargetX(normX: Float) {
    if (phase != GamePhase.PLAYING) return
    player = player.copy(targetX = normX.coerceIn(PLAYER_MIN_X, PLAYER_MAX_X))
  }

  fun setSprayingOil(active: Boolean) {
    if (phase != GamePhase.PLAYING) return
    if (player.isSprayingOil != active) {
      player = player.copy(isSprayingOil = active)
      hudDirty = true
    }
  }

  /**
   * Secret combo on the Finish Card: tap the empty polka-dot area on the left of the final
   * score 2x and the right of the final score 3x+ (in any order) to arm Turbo 10x Stabil!
   */
  fun onFinishScoreSideTap(isLeft: Boolean) {
    if (phase != GamePhase.FINISHED || turboArmed) return
    if (isLeft) {
      finishLeftTaps++
    } else {
      finishRightTaps++
    }
    if (finishLeftTaps >= 2 && finishRightTaps >= 3) {
      turboArmed = true
      onSoundEvent(GameSoundEvent.UPGRADE)
      onHapticPulse(true)
      emitHud(force = true)
    } else {
      onSoundEvent(GameSoundEvent.UI_TAP)
      onHapticPulse(false)
    }
  }

  /**
   * Also supports mid-race gesture combo (2x left + 3x right) to enable Turbo 10x Stabil.
   */
  fun onArenaTap(normX: Float, normY: Float) {
    if (phase != GamePhase.PLAYING || turboStabilActive || normY < 0f || normY > 1f) return

    if (normX < 0.50f) {
      leftTapCount = if (leftTapCount == 0 || tapGapTimer <= 0f) 1 else leftTapCount + 1
      tapGapTimer = 2.0f
      rightTapCount = 0
      if (leftTapCount >= 2) {
        leftTapCount = 2
        leftReadyTimer = 5.0f
        onSoundEvent(GameSoundEvent.UI_TAP)
        callouts.add(
          FloatingCallout(
            id = nextId++,
            text = "KIRI OK!",
            x = 0.28f,
            screenY = 0.24f,
            maxAge = 0.75f,
            isPink = false,
          ),
        )
      } else {
        onSoundEvent(GameSoundEvent.UI_TAP)
        callouts.add(
          FloatingCallout(
            id = nextId++,
            text = "KIRI 1/2",
            x = 0.28f,
            screenY = 0.24f,
            maxAge = 0.55f,
            isPink = false,
          ),
        )
      }
    } else {
      if (leftReadyTimer > 0f) {
        rightTapCount = if (rightTapCount == 0 || tapGapTimer <= 0f) 1 else rightTapCount + 1
        tapGapTimer = 2.0f
        leftReadyTimer = 5.0f
        if (rightTapCount >= 3) {
          activateTurboStabil()
        } else {
          onSoundEvent(GameSoundEvent.UI_TAP)
          callouts.add(
            FloatingCallout(
              id = nextId++,
              text = "KANAN $rightTapCount/3",
              x = 0.72f,
              screenY = 0.24f,
              maxAge = 0.65f,
              isPink = false,
            ),
          )
        }
      }
    }
  }

  private fun activateTurboStabil() {
    turboStabilActive = true
    player = player.copy(
      speed = (player.speed * 5f).coerceAtLeast(1000f),
      bumpTimer = 0f,
    )
    leftTapCount = 0
    rightTapCount = 0
    leftReadyTimer = 0f
    tapGapTimer = 0f
    screenShake = screenShake.coerceAtLeast(0.32f)
    onSoundEvent(GameSoundEvent.UPGRADE)
    onHapticPulse(true)
    repeat(24) {
      val angle = Random.nextFloat() * 6.283f
      val spd = 0.14f + Random.nextFloat() * 0.28f
      particles.add(
        Particle(
          x = player.x,
          screenY = player.screenY,
          vx = kotlin.math.cos(angle) * spd,
          vy = kotlin.math.sin(angle) * spd,
          size = 6f + Random.nextFloat() * 4f,
          colorArgb = if (it % 2 == 0) 0xFF3FC5BE else 0xFFF6C343,
          life = 0.48f,
          maxLife = 0.48f,
        ),
      )
    }
    callouts.add(
      FloatingCallout(
        id = nextId++,
        text = "TURBO 10x!",
        x = player.x.coerceIn(0.26f, 0.74f),
        screenY = player.screenY - 0.10f,
        maxAge = 1.05f,
        isPink = false,
      ),
    )
    emitHud(force = true)
  }

  fun buyUpgrade(type: UpgradeType): Boolean {
    val currentLevel = upgrades.levelOf(type)
    val cost = type.costForNextLevel(currentLevel) ?: return false
    if (garageBarrels < cost) return false
    garageBarrels -= cost
    upgrades = upgrades.withIncrement(type)
    onGarageBarrelsChanged(garageBarrels)
    onUpgradesChanged(upgrades)
    onSoundEvent(GameSoundEvent.UPGRADE)
    onHapticPulse(false)
    emitHud(force = true)
    return true
  }

  private fun spawnRivals(baseDistance: Float) {
    // 8 colorful rivals distributed ahead of the player so player starts near 8/9 (matching Screenshot 1!)
    val offsets = listOf(45f, 82f, 128f, 185f, 240f, 300f, 360f, -24f)
    offsets.forEachIndexed { idx, distOff ->
      val lane = idx % 4
      val speedJitter = (idx % 4) * 4.5f
      rivals.add(
        RivalBike(
          id = idx + 1,
          colorIndex = idx,
          x = laneCenters[lane] + (Random.nextFloat() - 0.5f) * 0.04f,
          targetX = laneCenters[lane],
          distance = baseDistance + distOff,
          baseSpeed = 118f + speedJitter,
          aiTimer = 0.6f + Random.nextFloat() * 1.4f,
        ),
      )
    }
  }

  private fun seedInitialProps(startDist: Float) {
    var d = startDist
    while (d < startDist + 650f) {
      spawnSidePropPair(d)
      d += 85f + Random.nextFloat() * 55f
    }
    sidePropDistance = d
  }

  private fun spawnSidePropPair(dist: Float) {
    sideProps.add(
      SideProp(
        x = Random.nextFloat() * (ROAD_LEFT - 0.04f),
        distance = dist + Random.nextFloat() * 25f,
        radiusNorm = 0.036f + Random.nextFloat() * 0.022f,
        isAmberOrb = Random.nextFloat() < 0.25f,
        seed = Random.nextFloat() * 100f,
      ),
    )
    sideProps.add(
      SideProp(
        x = ROAD_RIGHT + 0.04f + Random.nextFloat() * (1f - ROAD_RIGHT - 0.04f),
        distance = dist + Random.nextFloat() * 35f,
        radiusNorm = 0.036f + Random.nextFloat() * 0.024f,
        isAmberOrb = Random.nextFloat() < 0.25f,
        seed = Random.nextFloat() * 100f,
      ),
    )
  }

  private fun spawnCoinStrip(startDist: Float) {
    val lane = Random.nextInt(4)
    val count = 4 + Random.nextInt(3)
    for (i in 0 until count) {
      val d = startDist + i * 32f
      if (d < RACE_LENGTH - 80f) {
        coins.add(
          CoinItem(
            id = nextId++,
            x = laneCenters[lane],
            distance = d,
            phase = i * 0.45f,
          ),
        )
      }
    }
    coinSpawnDistance = startDist + count * 32f + 135f + Random.nextFloat() * 90f
  }

  fun tick(rawDt: Float) {
    val dt = rawDt.coerceIn(0f, 0.05f)
    worldTime += dt
    frameCounter++

    if (phase == GamePhase.PAUSED) return

    if (phase == GamePhase.TITLE) {
      val deltaDist = 115f * dt
      val nextDist = player.distance + deltaDist
      player = player.copy(
        distance = nextDist,
        wobblePhase = player.wobblePhase + dt * 10f,
        x = laneCenters[3] + sin(worldTime * 1.4f) * 0.025f,
      )
      oilDropTimer -= dt
      if (oilDropTimer <= 0f) {
        oilDropTimer = 0.055f
        oilFlipColor = !oilFlipColor
        oilPuddles.add(
          OilPuddle(
            id = nextId++,
            x = player.x,
            distance = nextDist - 14f,
            radiusNorm = 0.044f,
            isPink = oilFlipColor,
          ),
        )
      }
      rivals.indices.forEach { i ->
        val r = rivals[i]
        var nd = r.distance + 112f * dt
        if (nd < nextDist - 110f) nd = nextDist + 340f
        rivals[i] = r.copy(distance = nd)
      }
      trimBehindPlayer(nextDist)
      while (sidePropDistance < nextDist + 520f) {
        spawnSidePropPair(sidePropDistance)
        sidePropDistance += 95f
      }
      if (coins.size < 6) {
        spawnCoinStrip(nextDist + 240f)
      }
      return
    }

    if (phase == GamePhase.FINISHED) {
      finishScrollTimer += dt
      val gentleSpeed = (player.speed * 0.90f).coerceAtLeast(0f)
      player = player.copy(
        distance = player.distance + gentleSpeed * dt,
        speed = gentleSpeed,
      )
      updateParticles(dt)
      updateCallouts(dt)
      screenShake = (screenShake - dt * 3f).coerceAtLeast(0f)
      return
    }

    // Active racing simulation!
    screenShake = (screenShake - dt * 4f).coerceAtLeast(0f)
    spawnProtectionTimer = (spawnProtectionTimer - dt).coerceAtLeast(0f)
    shieldFlashTimer = (shieldFlashTimer - dt).coerceAtLeast(0f)
    if (tapGapTimer > 0f) {
      tapGapTimer = (tapGapTimer - dt).coerceAtLeast(0f)
      if (tapGapTimer <= 0f) {
        if (leftReadyTimer <= 0f) leftTapCount = 0
        rightTapCount = 0
      }
    }
    if (leftReadyTimer > 0f) {
      leftReadyTimer = (leftReadyTimer - dt).coerceAtLeast(0f)
      if (leftReadyTimer <= 0f) {
        leftTapCount = 0
        rightTapCount = 0
      }
    }

    prevPlayerDistance = player.distance
    updatePlayer(dt)
    updateOilSlick(dt)
    updateRivals(dt)
    updateCoins(dt)
    updateParticles(dt)
    updateCallouts(dt)
    trimBehindPlayer(player.distance)

    // Keep side scenery & coins ahead of player (capped per frame for 20x safety)
    var spawnedProps = 0
    while (sidePropDistance < player.distance + 560f && spawnedProps < 20) {
      spawnSidePropPair(sidePropDistance)
      sidePropDistance += 85f + Random.nextFloat() * 55f
      spawnedProps++
    }
    if (sidePropDistance < player.distance - 100f) {
      sidePropDistance = player.distance + 40f
    }
    if (coinSpawnDistance < player.distance + 460f && coinSpawnDistance < RACE_LENGTH - 90f) {
      spawnCoinStrip(coinSpawnDistance)
    }

    // Live distance score increment
    val distanceScore = (player.distance * 1.45f).toInt()
    val candidateBest = maxOf(score, distanceScore + raceBarrels * 8)
    if (candidateBest > score) {
      score = candidateBest
    }

    val newRank = computeRank()
    if (newRank != position) {
      position = newRank
    }

    // Finish line check!
    if (player.distance >= RACE_LENGTH) {
      completeRace()
    }

    hudDirty = true
    if (hudDirty) {
      emitHud(force = false)
      hudDirty = false
    }
  }

  private fun updatePlayer(dt: Float) {
    var p = player
    val bumpDecay = (p.bumpTimer - dt).coerceAtLeast(0f)
    val lightsBoost = if (upgrades.lights > 0) 1.07f else 1.0f
    val turboBoost = if (turboStabilActive) TURBO_SPEED_MULTIPLIER else 1.0f
    val basePlayerSpeed = if (bumpDecay > 0f && !turboStabilActive && speedBoostMultiplier <= 1) 132f else 188f
    val normalOrTurboTarget = basePlayerSpeed * lightsBoost * turboBoost
    val fastestRivalSpeed = 135f
    val pauseMuteBoostTarget = if (speedBoostMultiplier > 1) fastestRivalSpeed * speedBoostMultiplier else 0f
    val targetSpeed = maxOf(normalOrTurboTarget, pauseMuteBoostTarget)
    val accelRate = if (turboStabilActive || speedBoostMultiplier > 1) 12.0f else 5.5f
    val newSpeed = p.speed + (targetSpeed - p.speed) * (dt * accelRate).coerceAtMost(1f)
    val diffX = p.targetX - p.x
    val maxStep = (if (turboStabilActive) 1.25f else 0.92f) * dt
    val dx = diffX.coerceIn(-maxStep, maxStep)
    val nx = (p.x + dx).coerceIn(PLAYER_MIN_X, PLAYER_MAX_X)
    val maxTilt = if (turboStabilActive) 8f else 18f
    val tilt = (diffX * 195f).coerceIn(-maxTilt, maxTilt)

    // Oil consumption & slow automatic refill
    val drainRate = 0.42f / (1f + upgrades.tank * 0.25f)
    val refillRate = 0.14f + upgrades.tank * 0.03f
    var oilVal = p.oil
    var spraying = p.isSprayingOil
    if (spraying && oilVal > 0.01f) {
      oilVal = (oilVal - drainRate * dt).coerceAtLeast(0f)
      if (oilVal <= 0f) spraying = false
    } else {
      oilVal = (oilVal + refillRate * dt).coerceAtMost(p.maxOil)
    }

    player = p.copy(
      x = nx,
      tiltDeg = p.tiltDeg + (tilt - p.tiltDeg) * (dt * 14f).coerceAtMost(1f),
      distance = p.distance + newSpeed * dt,
      speed = newSpeed,
      oil = oilVal,
      isSprayingOil = spraying,
      bumpTimer = bumpDecay,
      wobblePhase = p.wobblePhase + dt * 14f,
    )
  }

  private fun updateOilSlick(dt: Float) {
    if (!player.isSprayingOil) return
    oilDropTimer -= dt
    oilSoundTimer -= dt
    if (oilDropTimer <= 0f) {
      oilDropTimer = 0.048f
      oilFlipColor = !oilFlipColor
      val radius = 0.040f + upgrades.thick * 0.0085f
      oilPuddles.add(
        OilPuddle(
          id = nextId++,
          x = player.x + (Random.nextFloat() - 0.5f) * 0.012f,
          distance = player.distance - 14f,
          radiusNorm = radius,
          isPink = oilFlipColor,
        ),
      )
      if (oilPuddles.size > 95) {
        oilPuddles.removeAt(0)
      }
      if (oilSoundTimer <= 0f) {
        oilSoundTimer = 0.16f
        onSoundEvent(GameSoundEvent.OIL_SPRAY)
      }
    }
  }

  private fun updateRivals(dt: Float) {
    val updated = mutableListOf<RivalBike>()
    val slipDuration = 1.65f + upgrades.sticky * 0.45f
    val slipBonusBarrels = 12 + upgrades.sticky * 4
    val slipBonusScore = 150 + upgrades.sticky * 50

    for (r0 in rivals) {
      var r = r0
      val hitCd = (r.oilHitCooldown - dt).coerceAtLeast(0f)
      var spinT = (r.spinTimer - dt).coerceAtLeast(0f)
      var spinA = r.spinAngle

      val effectiveSpeed: Float
      if (spinT > 0f) {
        // Rival spins out dramatically on your oil slick!
        effectiveSpeed = r.baseSpeed * 0.34f
        spinA += dt * 560f
        if (Random.nextFloat() < 0.38f) {
          val relY = distanceToScreenY(r.distance)
          if (relY in -0.1f..1.1f) {
            particles.add(
              Particle(
                x = r.x + (Random.nextFloat() - 0.5f) * 0.04f,
                screenY = relY,
                vx = (Random.nextFloat() - 0.5f) * 0.18f,
                vy = 0.08f + Random.nextFloat() * 0.12f,
                size = 5f + Random.nextFloat() * 4f,
                colorArgb = if (Random.nextBoolean()) 0xFF3FC5BE else 0xFFE46095,
                life = 0.32f,
                maxLife = 0.32f,
              ),
            )
          }
        }
      } else {
        spinA = 0f
        // Rivals stay at normal speed during Turbo Stabil so player truly zooms 20x faster!
        val distDelta = r.distance - player.distance
        val paceFactor = if (turboStabilActive) {
          1.0f
        } else {
          when {
            distDelta > 420f -> 0.88f
            distDelta < -220f -> 1.04f
            else -> 1.0f
          }
        }
        effectiveSpeed = r.baseSpeed * paceFactor
      }

      var aiT = r.aiTimer - dt
      var nextTargetX = r.targetX
      if (aiT <= 0f && spinT <= 0f) {
        aiT = 1.1f + Random.nextFloat() * 1.8f
        nextTargetX = laneCenters[Random.nextInt(4)]
      }

      val diffX = nextTargetX - r.x
      val stepX = diffX.coerceIn(-0.42f * dt, 0.42f * dt)
      val nx = (r.x + stepX).coerceIn(PLAYER_MIN_X, PLAYER_MAX_X)
      val nd = r.distance + effectiveSpeed * dt
      val tilt = if (spinT > 0f) 0f else (diffX * 140f).coerceIn(-15f, 15f)

      // Check if rival rides onto any player oil puddle!
      var triggeredSlip = false
      if (hitCd <= 0f && spinT <= 0f) {
        val hitPuddle = oilPuddles.firstOrNull { puddle ->
          abs(puddle.distance - nd) < 22f &&
            abs(puddle.x - nx) < puddle.radiusNorm + 0.038f
        }
        if (hitPuddle != null) {
          spinT = slipDuration
          triggeredSlip = true
        }
      }

      if (triggeredSlip) {
        score += slipBonusScore
        raceBarrels += slipBonusBarrels
        val sy = distanceToScreenY(nd).coerceIn(0.18f, 0.84f)
        callouts.add(
          FloatingCallout(
            id = nextId++,
            text = "SELIP! +$slipBonusScore",
            x = nx.coerceIn(0.22f, 0.78f),
            screenY = sy - 0.04f,
            isPink = true,
          ),
        )
        screenShake = screenShake.coerceAtLeast(0.24f)
        onSoundEvent(GameSoundEvent.RIVAL_SLIP)
        onHapticPulse(false)
      }

      // Check rival collision with player bike (swept range prevents tunneling at 20x speed!)
      val minHitDist = minOf(prevPlayerDistance, player.distance) - 42f
      val maxHitDist = maxOf(prevPlayerDistance, player.distance) + 42f
      val hitWidth = if (turboStabilActive) 0.095f else 0.068f
      val collidesWithPlayer = nd in minHitDist..maxHitDist && abs(nx - player.x) < hitWidth
      var rivalDestroyed = false

      if (collidesWithPlayer && (turboStabilActive || (spawnProtectionTimer <= 0f && player.bumpTimer <= 0f && spinT <= 0f))) {
        if (turboStabilActive) {
          // Turbo Stabil: player cannot be pushed — the RIVAL motorcycle gets destroyed!
          rivalDestroyed = true
          wreckMarks.add(WreckMark(x = nx, distance = nd))
          score += 300
          raceBarrels += 25
          screenShake = screenShake.coerceAtLeast(0.55f)
          onSoundEvent(GameSoundEvent.BUMP)
          onHapticPulse(true)
          val sy = distanceToScreenY(nd).coerceIn(0.18f, 0.84f)
          repeat(22) {
            val angle = Random.nextFloat() * 6.283f
            val spd = 0.08f + Random.nextFloat() * 0.34f
            val c = when (it % 4) {
              0 -> 0xFFF25C54
              1 -> 0xFFF6C343
              2 -> 0xFFE46095
              else -> 0xFF1F273B
            }
            particles.add(
              Particle(
                x = nx,
                screenY = sy,
                vx = kotlin.math.cos(angle) * spd,
                vy = kotlin.math.sin(angle) * spd,
                size = 6f + Random.nextFloat() * 6f,
                colorArgb = c,
                life = 0.45f + Random.nextFloat() * 0.25f,
                maxLife = 0.70f,
              ),
            )
          }
          callouts.add(
            FloatingCallout(
              id = nextId++,
              text = "HANCUR! +300",
              x = nx.coerceIn(0.22f, 0.78f),
              screenY = sy - 0.05f,
              maxAge = 0.9f,
              isPink = true,
            ),
          )
        } else {
          // Normal mode: gentle bump/knockback — player motorcycle stays intact!
          player = player.copy(bumpTimer = 0.28f)
          val pushDir = if (player.x >= nx) 1f else -1f
          player = player.copy(targetX = (player.x + pushDir * 0.12f).coerceIn(PLAYER_MIN_X, PLAYER_MAX_X))
          screenShake = screenShake.coerceAtLeast(0.38f)
          onSoundEvent(GameSoundEvent.BUMP)
          onHapticPulse(true)
          callouts.add(
            FloatingCallout(
              id = nextId++,
              text = "NABRAK!",
              x = player.x.coerceIn(0.22f, 0.78f),
              screenY = player.screenY - 0.06f,
              isPink = false,
            ),
          )
        }
      }

      if (!rivalDestroyed) {
        updated.add(
          r.copy(
            x = nx,
            targetX = nextTargetX,
            distance = nd,
            aiTimer = aiT,
            tiltDeg = r.tiltDeg + (tilt - r.tiltDeg) * (dt * 10f).coerceAtMost(1f),
            spinTimer = spinT,
            spinAngle = spinA,
            oilHitCooldown = if (triggeredSlip) slipDuration + 0.8f else hitCd,
          ),
        )
      }
    }
    rivals.clear()
    rivals.addAll(updated)
  }

  private fun updateCoins(dt: Float) {
    val magnetRangeX = 0.085f + upgrades.magnet * 0.095f
    val magnetRangeDist = 42f + upgrades.magnet * 68f
    val updated = mutableListOf<CoinItem>()

    for (c0 in coins) {
      var c = c0.copy(phase = c0.phase + dt * 5.2f)
      val dx = player.x - c.x
      val dd = player.distance - c.distance

      // Magnet gently pulls nearby coins straight toward the player!
      if (upgrades.magnet > 0 && abs(dx) < magnetRangeX && abs(dd) < magnetRangeDist) {
        val distLen = sqrt(dx * dx + (dd / 450f) * (dd / 450f)).coerceAtLeast(0.001f)
        val pull = (0.95f + upgrades.magnet * 0.35f) * dt
        c = c.copy(
          x = c.x + (dx / distLen) * pull * 0.55f,
          distance = c.distance + dd * dt * 6.5f,
        )
      }

      val coinMinDist = minOf(prevPlayerDistance, player.distance) - 36f
      val coinMaxDist = maxOf(prevPlayerDistance, player.distance) + 36f
      if (abs(c.x - player.x) < 0.066f && c.distance in coinMinDist..coinMaxDist) {
        raceBarrels += c.valueBarrels
        score += c.valueScore
        // Small oil sip refill on every coin!
        player = player.copy(oil = (player.oil + 0.04f).coerceAtMost(player.maxOil))
        particles.add(
          Particle(
            x = c.x,
            screenY = player.screenY,
            vx = (Random.nextFloat() - 0.5f) * 0.14f,
            vy = -0.10f - Random.nextFloat() * 0.08f,
            size = 6f,
            colorArgb = 0xFFF6C343,
            life = 0.28f,
            maxLife = 0.28f,
          ),
        )
        onSoundEvent(GameSoundEvent.COIN)
      } else if (c.distance > player.distance - VISIBLE_METERS_BEHIND) {
        updated.add(c)
      }
    }
    coins.clear()
    coins.addAll(updated)
  }

  private fun completeRace() {
    phase = GamePhase.FINISHED
    turboStabilActive = false
    turboArmed = false
    finishLeftTaps = 0
    finishRightTaps = 0
    pauseClickCount = 0
    muteClickCount = 0
    speedBoostLevel = 0
    speedBoostMultiplier = 1
    player = player.copy(isSprayingOil = false)
    position = computeRank()
    val positionBonus = when (position) {
      1 -> 300
      2 -> 210
      3 -> 150
      4 -> 100
      5 -> 70
      else -> 45
    }
    finishBonusBarrels = positionBonus
    val totalEarned = raceBarrels + positionBonus
    raceBarrels = totalEarned
    garageBarrels += totalEarned
    onGarageBarrelsChanged(garageBarrels)

    score += (10 - position) * 180
    if (score > bestScore) {
      bestScore = score
      isNewRecord = true
      onBestScoreChanged(bestScore)
    }
    onSoundEvent(GameSoundEvent.FINISH)
    onHapticPulse(true)
    emitHud(force = true)
  }

  private fun trimBehindPlayer(refDistance: Float) {
    val cutoff = refDistance - VISIBLE_METERS_BEHIND - 40f
    oilPuddles.removeAll { it.distance < cutoff }
    sideProps.removeAll { it.distance < cutoff - 60f }
    coins.removeAll { it.distance < cutoff }
    wreckMarks.removeAll { it.distance < cutoff }
  }

  private fun updateParticles(dt: Float) {
    val updated = particles.mapNotNull { p ->
      val nl = p.life - dt
      if (nl > 0f) p.copy(x = p.x + p.vx * dt, screenY = p.screenY + p.vy * dt, life = nl) else null
    }
    particles.clear()
    particles.addAll(if (updated.size > 90) updated.takeLast(90) else updated)
  }

  private fun updateCallouts(dt: Float) {
    val updated = callouts.mapNotNull { c ->
      val na = c.age + dt
      if (na < c.maxAge) c.copy(age = na, screenY = c.screenY - dt * 0.11f) else null
    }
    callouts.clear()
    callouts.addAll(if (updated.size > 12) updated.takeLast(12) else updated)
  }

  private fun computeRank(): Int {
    val aheadCount = rivals.count { it.distance > player.distance }
    return (aheadCount + 1).coerceIn(1, TOTAL_RACERS)
  }

  fun distanceToScreenY(worldDistance: Float): Float {
    val delta = worldDistance - player.distance
    return player.screenY - delta / (VISIBLE_METERS_AHEAD + VISIBLE_METERS_BEHIND)
  }

  private fun emitHud(force: Boolean) {
    val snapshot = GameHudState(
      phase = phase,
      score = score,
      bestScore = bestScore,
      raceBarrels = raceBarrels,
      garageBarrels = garageBarrels,
      position = position,
      totalRacers = TOTAL_RACERS,
      progress = (player.distance / RACE_LENGTH).coerceIn(0f, 1f),
      oilFraction = (player.oil / player.maxOil.coerceAtLeast(0.01f)).coerceIn(0f, 1f),
      isSprayingOil = player.isSprayingOil,
      isNewRecord = isNewRecord,
      finishBonusBarrels = finishBonusBarrels,
      soundEnabled = soundEnabled,
      turboStabilActive = turboStabilActive,
      turboArmed = turboArmed,
      speedBoostMultiplier = speedBoostMultiplier,
      isWrecked = isWrecked,
      upgrades = upgrades,
    )
    if (force || snapshot != _hudState.value) {
      _hudState.value = snapshot
    }
  }
}
