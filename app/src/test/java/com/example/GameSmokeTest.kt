package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.game.Enemy
import com.example.game.EnemyType
import com.example.game.GameEngine
import com.example.game.GamePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameSmokeTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun launchStartPauseResumeFlow() {
    composeRule.mainClock.autoAdvance = false
    composeRule.mainClock.advanceTimeByFrame()
    composeRule.onNodeWithTag("start_game_button").assertIsDisplayed()
    composeRule.onNodeWithTag("start_game_button").performClick()
    composeRule.mainClock.advanceTimeBy(120L)
    composeRule.onNodeWithTag("pause_button").assertIsDisplayed()
    composeRule.onNodeWithTag("pause_button").performClick()
    composeRule.mainClock.advanceTimeBy(120L)
    composeRule.onNodeWithTag("resume_button").assertIsDisplayed()
    composeRule.onNodeWithTag("resume_button").performClick()
    composeRule.mainClock.advanceTimeBy(120L)
    composeRule.onNodeWithTag("pause_button").assertIsDisplayed()
  }

  @Test
  fun swordShotTriggersLightSplashAndBlinkFollowThrough() {
    val events = mutableListOf<String>()
    val engine = GameEngine(
      bestScore = 0,
      totalHorns = 0,
      soundEnabled = false,
      onSoundEvent = { events.add(it.name) },
      onBestScoreChanged = {},
      onTotalHornsChanged = {},
      onHapticPulse = {},
    )
    engine.startNewGame()
    assertEquals(GamePhase.PLAYING, engine.phase)
    engine.enemies.clear()
    engine.enemies.add(
      Enemy(
        id = 99L,
        type = EnemyType.NORMAL,
        x = 0.78f,
        facingRight = false,
        hp = 1,
        maxHp = 1,
        walkPhase = 0f,
      ),
    )

    // Tap directly on the distant monster -> shoots sword + spawns muzzle light splash
    engine.onArenaTap(normX = 0.78f, normY = 0.72f, isDrag = false)
    assertTrue("Expected sword projectile to launch", engine.projectiles.isNotEmpty())
    assertTrue("Expected muzzle light splash", engine.lightSplashes.isNotEmpty())

    // Advance frames until sword hits monster and hero blinks across
    repeat(30) {
      engine.tick(0.016f)
    }

    assertTrue("Expected hero to blink toward enemy X", engine.hero.x > 0.6f)
    assertTrue("Expected score increase after blink strike", engine.score > 0)
    assertTrue("Expected BLINK_DASH sound event", "BLINK_DASH" in events)
  }
}
