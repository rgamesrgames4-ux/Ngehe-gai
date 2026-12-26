package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GamePhase
import com.example.game.GameViewModel

@Composable
fun GameScreen(
  viewModel: GameViewModel,
  modifier: Modifier = Modifier,
) {
  val hud by viewModel.hudState.collectAsStateWithLifecycle()
  val haptics = LocalHapticFeedback.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val frameTickState = remember { mutableLongStateOf(0L) }

  // Attach haptics cleanly
  DisposableEffect(haptics) {
    viewModel.attachHapticCallback { isHeavy ->
      haptics.performHapticFeedback(
        if (isHeavy) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
      )
    }
    onDispose {
      viewModel.attachHapticCallback(null)
    }
  }

  // Auto-pause when the app leaves foreground
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_PAUSE) {
        viewModel.pauseGame()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  // System back button handling for sub-states
  BackHandler(enabled = hud.showHowToPlay) {
    viewModel.setShowHowToPlay(false)
  }
  BackHandler(enabled = !hud.showHowToPlay && hud.phase == GamePhase.PLAYING) {
    viewModel.pauseGame()
  }
  BackHandler(enabled = !hud.showHowToPlay && hud.phase == GamePhase.PAUSED) {
    viewModel.resumeGame()
  }
  BackHandler(enabled = !hud.showHowToPlay && hud.phase == GamePhase.GAME_OVER) {
    viewModel.returnToTitle()
  }

  // Display-synced 60fps+ simulation loop; stops cleanly while paused to save CPU & battery
  LaunchedEffect(hud.phase) {
    if (hud.phase == GamePhase.PAUSED) return@LaunchedEffect
    var lastFrameNanos = withFrameNanos { it }
    while (true) {
      val nowNanos = withFrameNanos { it }
      val dt = ((nowNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
      lastFrameNanos = nowNanos
      viewModel.tick(dt)
      frameTickState.longValue = viewModel.engine.frameCounter
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .testTag("game_arena")
      .pointerInput(hud.phase) {
        if (hud.phase == GamePhase.PLAYING) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = true)
            val normX = (down.position.x / size.width.toFloat()).coerceIn(0f, 1f)
            val normY = (down.position.y / size.height.toFloat()).coerceIn(0f, 1f)
            viewModel.onArenaTap(normX = normX, normY = normY, isDrag = false)
            down.consume()

            var dragging = true
            while (dragging) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == down.id }
              if (change == null || !change.pressed) {
                dragging = false
              } else {
                val dx = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                val dy = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                viewModel.onArenaTap(normX = dx, normY = dy, isDrag = true)
                change.consume()
              }
            }
          }
        }
      },
  ) {
    // Full-screen animated cel-shaded world canvas (invalidates draw pass only!)
    GameWorldCanvas(
      engine = viewModel.engine,
      frameTickProvider = { frameTickState.longValue },
    )

    // In-game HUD visible while playing or paused
    if (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED) {
      PlayingHudOverlay(
        hud = hud,
        onPause = viewModel::pauseGame,
        onToggleSound = viewModel::toggleSound,
      )
    }

    // Live-world Title Overlay
    AnimatedVisibility(
      visible = hud.phase == GamePhase.TITLE,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      TitleOverlay(
        hud = hud,
        onStart = viewModel::startGame,
        onToggleSound = viewModel::toggleSound,
        onShowHelp = { viewModel.setShowHowToPlay(true) },
      )
    }

    // Pause Modal
    AnimatedVisibility(
      visible = hud.phase == GamePhase.PAUSED,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      PauseOverlay(
        onResume = viewModel::resumeGame,
        onRestart = viewModel::startGame,
        onMenu = viewModel::returnToTitle,
      )
    }

    // Game Over Modal
    AnimatedVisibility(
      visible = hud.phase == GamePhase.GAME_OVER,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      GameOverOverlay(
        hud = hud,
        onPlayAgain = viewModel::startGame,
        onMenu = viewModel::returnToTitle,
      )
    }

    // How to Play Modal
    AnimatedVisibility(
      visible = hud.showHowToPlay,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      HowToPlayDialog(
        onDismiss = { viewModel.setShowHowToPlay(false) },
      )
    }
  }
}
