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
  fun turboStabilComboPreventsWreckAndBoostsSpeedWhileNormalBumpWrecks() {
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

    // 1. Normal mode: bumping a rival after spawn protection destroys the bike
    engine.startNewRace()
    repeat(85) { engine.tick(0.016f) } // > 1.2s spawn protection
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
    assertTrue("Expected motorcycle to be wrecked on normal bump", engine.isWrecked)
    assertEquals(GamePhase.FINISHED, engine.phase)

    // 2. Secret combo: tap 2x empty left, then 3x empty right beside score -> Turbo Stabil!
    engine.startNewRace()
    val normalSpeed = engine.player.speed
    engine.onArenaTap(normX = 0.20f, normY = 0.12f)
    engine.onArenaTap(normX = 0.22f, normY = 0.14f)
    engine.onArenaTap(normX = 0.80f, normY = 0.12f)
    engine.onArenaTap(normX = 0.82f, normY = 0.14f)
    engine.onArenaTap(normX = 0.84f, normY = 0.13f)

    assertTrue("Expected Turbo Stabil to activate", engine.turboStabilActive)

    repeat(90) { engine.tick(0.016f) } // past spawn protection and accelerate
    assertTrue("Expected Turbo Stabil to increase speed", engine.player.speed > normalSpeed * 1.25f)

    val stableTargetX = engine.player.targetX
    engine.rivals.clear()
    engine.rivals.add(
      RivalBike(
        id = 11,
        colorIndex = 1,
        x = engine.player.x,
        targetX = engine.player.x,
        distance = engine.player.distance,
        baseSpeed = engine.player.speed,
      ),
    )
    engine.tick(0.016f)

    assertTrue("Expected bike NOT wrecked during Turbo Stabil", !engine.isWrecked)
    assertEquals(GamePhase.PLAYING, engine.phase)
    assertEquals(stableTargetX, engine.player.targetX, 0.0001f)
    assertTrue("Expected colliding rival to spin out", engine.rivals.any { it.spinTimer > 0f })
  }
}
