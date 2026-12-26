package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.RivalBike
import com.example.game.UpgradeLevels
import com.example.game.UpgradeType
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
    composeRule.onNodeWithTag("oil_spray_button").assertIsDisplayed()
    composeRule.onNodeWithTag("pause_button").performClick()
    composeRule.mainClock.advanceTimeBy(120L)
    composeRule.onNodeWithTag("resume_button").assertIsDisplayed()
    composeRule.onNodeWithTag("resume_button").performClick()
    composeRule.mainClock.advanceTimeBy(120L)
    composeRule.onNodeWithTag("pause_button").assertIsDisplayed()
  }

  @Test
  fun oilSlickSlipsRivalAndUpgradePurchases() {
    val events = mutableListOf<String>()
    var savedBarrels = 100
    var savedUpgrades = UpgradeLevels()

    val engine = GameEngine(
      bestScore = 0,
      garageBarrels = savedBarrels,
      soundEnabled = false,
      upgrades = savedUpgrades,
      onSoundEvent = { events.add(it.name) },
      onBestScoreChanged = {},
      onGarageBarrelsChanged = { savedBarrels = it },
      onUpgradesChanged = { savedUpgrades = it },
      onHapticPulse = {},
    )

    engine.startNewRace()
    assertEquals(GamePhase.PLAYING, engine.phase)

    // Place a single rival slightly behind the player in the same lane
    engine.rivals.clear()
    engine.rivals.add(
      RivalBike(
        id = 77,
        colorIndex = 0,
        x = engine.player.x,
        targetX = engine.player.x,
        distance = engine.player.distance - 18f,
        baseSpeed = 160f,
      ),
    )

    // Spray oil behind the player and step the simulation until the rival hits it
    engine.setSprayingOil(true)
    repeat(30) {
      engine.tick(0.016f)
    }

    assertTrue("Expected oil puddles to spawn", engine.oilPuddles.isNotEmpty())
    assertTrue("Expected rival to slip on oil", engine.rivals.any { it.spinTimer > 0f })
    assertTrue("Expected score increase after rival slip", engine.score >= 150)
    assertTrue("Expected raceBarrels reward from rival slip", engine.raceBarrels > 0)
    assertTrue("Expected RIVAL_SLIP sound event", "RIVAL_SLIP" in events)

    // Purchase Tank upgrade (cost 30 barrels)
    val bought = engine.buyUpgrade(UpgradeType.TANK)
    assertTrue("Expected TANK upgrade purchase to succeed", bought)
    assertEquals(70, savedBarrels)
    assertEquals(1, savedUpgrades.tank)
    assertTrue("Expected UPGRADE sound event", "UPGRADE" in events)
  }

  @Test
  fun finishCardSecretComboArms10xTurboStabilAndDestroysRivals() {
    val engine = GameEngine(
      bestScore = 0,
      garageBarrels = 0,
      soundEnabled = false,
      upgrades = UpgradeLevels(),
      onSoundEvent = {},
      onBestScoreChanged = {},
      onGarageBarrelsChanged = {},
      onUpgradesChanged = {},
      onHapticPulse = {},
    )

    // 1. Normal mode: bumping a rival pushes the player gently, player bike is NOT destroyed
    engine.startNewRace()
    repeat(60) { engine.tick(0.016f) } // > 0.8s spawn protection
    engine.rivals.clear()
    engine.rivals.add(
      RivalBike(
        id = 10,
        colorIndex = 0,
        x = engine.player.x,
        targetX = engine.player.x,
        distance = engine.player.distance,
        baseSpeed = engine.player.speed,
      ),
    )
    engine.tick(0.016f)
    assertTrue("Expected player NOT wrecked on normal bump", !engine.player.isWrecked)
    assertEquals(GamePhase.PLAYING, engine.phase)
    assertEquals(1, engine.rivals.size)

    // 2. Reach finish screen, then tap 3x RIGHT and 2x LEFT beside the final score!
    repeat(1400) {
      if (engine.phase == GamePhase.PLAYING) engine.tick(0.016f)
    }
    assertEquals(GamePhase.FINISHED, engine.phase)
    engine.onFinishScoreSideTap(isLeft = false)
    engine.onFinishScoreSideTap(isLeft = false)
    engine.onFinishScoreSideTap(isLeft = false)
    engine.onFinishScoreSideTap(isLeft = true)
    assertTrue("Expected turbo NOT armed yet with only 1 left tap", !engine.turboArmed)
    engine.onFinishScoreSideTap(isLeft = true)
    assertTrue("Expected turboArmed = true after 3x right + 2x left", engine.turboArmed)

    // 3. Starting next race launches straight into Turbo 10x Stabil!
    val normalTargetSpeed = 188f
    engine.startNewRace()
    assertTrue("Expected Turbo Stabil active immediately", engine.turboStabilActive)

    repeat(20) { engine.tick(0.016f) } // accelerate (~0.32s)
    assertTrue("Expected player speed near 10x normal (${engine.player.speed})", engine.player.speed >= normalTargetSpeed * 9.5f)

    val stableTargetX = engine.player.targetX
    val scoreBeforeSmash = engine.score
    engine.rivals.clear()
    engine.rivals.add(
      RivalBike(
        id = 11,
        colorIndex = 1,
        x = engine.player.x,
        targetX = engine.player.x,
        distance = engine.player.distance + 15f,
        baseSpeed = 120f,
      ),
    )
    engine.tick(0.016f)

    assertEquals(GamePhase.PLAYING, engine.phase)
    assertEquals(stableTargetX, engine.player.targetX, 0.0001f)
    assertTrue("Expected colliding rival motorcycle to be destroyed", engine.rivals.isEmpty())
    assertTrue("Expected wreck mark recorded on track", engine.wreckMarks.isNotEmpty())
    assertTrue("Expected +300 bonus score from destroying rival", engine.score >= scoreBeforeSmash + 300)

    // Finish the race at 10x turbo -> guaranteed 1st place!
    repeat(150) {
      if (engine.phase == GamePhase.PLAYING) engine.tick(0.016f)
    }
    assertEquals(GamePhase.FINISHED, engine.phase)
    assertEquals(1, engine.position)
  }

  @Test
  fun pause4xAndMute3xBoostsPlayerSpeedTo2xRivalsAndStacks() {
    val engine = GameEngine(
      bestScore = 0,
      garageBarrels = 0,
      soundEnabled = true,
      upgrades = UpgradeLevels(),
      onSoundEvent = {},
      onBestScoreChanged = {},
      onGarageBarrelsChanged = {},
      onUpgradesChanged = {},
      onHapticPulse = {},
    )
    engine.startNewRace()
    assertEquals(1, engine.speedBoostMultiplier)

    // Toggle sound 3x + Pause/Resume 4x
    repeat(3) { engine.setSoundEnabled(it % 2 == 1) }
    repeat(4) {
      engine.pauseGame()
      engine.resumeGame()
    }
    assertEquals(2, engine.speedBoostMultiplier)

    repeat(25) { engine.tick(0.016f) }
    val maxRivalSpeed = engine.rivals.maxOfOrNull { it.baseSpeed } ?: 131.5f
    assertTrue("Expected player speed >= 2x rival speed (${engine.player.speed})", engine.player.speed >= maxRivalSpeed * 2f)

    // Repeat another 4x Pause + 3x Mute -> escalates to 4x!
    repeat(3) { engine.setSoundEnabled(it % 2 == 0) }
    repeat(4) {
      engine.pauseGame()
      engine.resumeGame()
    }
    assertEquals(4, engine.speedBoostMultiplier)
  }
}
