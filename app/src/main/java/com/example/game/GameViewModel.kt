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
    totalHorns = prefs.totalHorns,
    soundEnabled = prefs.soundEnabled,
    onSoundEvent = { event -> soundEffects.play(event) },
    onBestScoreChanged = { newBest -> prefs.bestScore = newBest },
    onTotalHornsChanged = { total -> prefs.totalHorns = total },
    onHapticPulse = { isHeavy -> hapticCallback?.invoke(isHeavy) },
  )

  val hudState: StateFlow<GameHudState> = engine.hudState

  fun attachHapticCallback(callback: ((Boolean) -> Unit)?) {
    hapticCallback = callback
  }

  fun startGame() = engine.startNewGame()

  fun pauseGame() = engine.pauseGame()

  fun resumeGame() = engine.resumeGame()

  fun returnToTitle() = engine.returnToTitle()

  fun toggleSound() {
    val next = !prefs.soundEnabled
    prefs.soundEnabled = next
    engine.setSoundEnabled(next)
  }

  fun setShowHowToPlay(show: Boolean) = engine.setShowHowToPlay(show)

  fun onArenaTap(normX: Float, normY: Float, isDrag: Boolean = false) {
    engine.onArenaTap(normX, normY, isDrag)
  }

  fun tick(dt: Float) = engine.tick(dt)
}
