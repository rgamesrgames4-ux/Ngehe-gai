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

  BackHandler(enabled = hud.phase == GamePhase.PLAYING) {
    viewModel.pauseGame()
  }
  BackHandler(enabled = hud.phase == GamePhase.PAUSED) {
    viewModel.resumeGame()
  }
  BackHandler(enabled = hud.phase == GamePhase.FINISHED) {
    viewModel.returnToTitle()
  }

  // Zero-recomposition 60fps+ simulation loop; stops cleanly while paused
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
            viewModel.steerTo((down.position.x / size.width.toFloat()).coerceIn(0f, 1f))
            down.consume()

            var active = true
            while (active) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == down.id }
              if (change == null || !change.pressed) {
                active = false
              } else {
                viewModel.steerTo((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                change.consume()
              }
            }
          }
        }
      },
  ) {
    GameWorldCanvas(
      engine = viewModel.engine,
      frameTickProvider = { frameTickState.longValue },
    )

    if (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED) {
      PlayingHudOverlay(
        hud = hud,
        onPause = viewModel::pauseGame,
        onToggleSound = viewModel::toggleSound,
        onOilPressChanged = viewModel::setSprayingOil,
      )
    }

    AnimatedVisibility(
      visible = hud.phase == GamePhase.TITLE,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      TitleOverlay(
        hud = hud,
        onStart = viewModel::startRace,
        onToggleSound = viewModel::toggleSound,
      )
    }

    AnimatedVisibility(
      visible = hud.phase == GamePhase.PAUSED,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      PauseOverlay(
        onResume = viewModel::resumeGame,
        onRestart = viewModel::startRace,
        onMenu = viewModel::returnToTitle,
      )
    }

    AnimatedVisibility(
      visible = hud.phase == GamePhase.FINISHED,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      FinishGarageOverlay(
        hud = hud,
        onBuyUpgrade = viewModel::buyUpgrade,
        onPlayAgain = viewModel::startRace,
      )
    }
  }
}
