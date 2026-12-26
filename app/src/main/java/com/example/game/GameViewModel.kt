package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.StateFlow

class GameViewModel(application: Application) : AndroidViewModel(application) {
  private val prefs = GamePreferences(application)
  private var hapticCallback: ((Boolean) -> Unit)? = null

  private val soundEffects = SoundEffects(
    isEnabledProvider = { prefs.soundEnabled },
  )

  val engine: GameEngine = GameEngine(
    bestScore = prefs.bestScore,
    garageBarrels = prefs.garageBarrels,
    soundEnabled = prefs.soundEnabled,
    upgrades = prefs.upgrades,
    onSoundEvent = { event -> soundEffects.play(event) },
    onBestScoreChanged = { prefs.bestScore = it },
    onGarageBarrelsChanged = { prefs.garageBarrels = it },
    onUpgradesChanged = { prefs.upgrades = it },
    onHapticPulse = { isHeavy -> hapticCallback?.invoke(isHeavy) },
  )

  val hudState: StateFlow<GameHudState> = engine.hudState

  fun attachHapticCallback(callback: ((Boolean) -> Unit)?) {
    hapticCallback = callback
  }

  fun startRace() = engine.startNewRace()

  fun pauseGame() = engine.pauseGame()

  fun resumeGame() = engine.resumeGame()

  fun returnToTitle() = engine.returnToTitle()

  fun toggleSound() {
    val next = !prefs.soundEnabled
    prefs.soundEnabled = next
    engine.setSoundEnabled(next)
  }

  fun steerTo(normX: Float) = engine.setSteerTargetX(normX)

  fun onArenaTap(normX: Float, normY: Float) = engine.onArenaTap(normX, normY)

  fun onFinishScoreSideTap(isLeft: Boolean) = engine.onFinishScoreSideTap(isLeft)

  fun setSprayingOil(active: Boolean) = engine.setSprayingOil(active)

  fun buyUpgrade(type: UpgradeType) = engine.buyUpgrade(type)

  fun tick(dt: Float) = engine.tick(dt)
}
