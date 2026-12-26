package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.rememberTextMeasurer
import com.example.game.GameEngine
import kotlin.math.sin

@Composable
fun GameWorldCanvas(
  engine: GameEngine,
  frameTickProvider: () -> Long,
  modifier: Modifier = Modifier,
) {
  val textMeasurer = rememberTextMeasurer()

  Canvas(modifier = modifier.fillMaxSize()) {
    // Observe frame tick strictly inside the draw pass so UI overlays never recompose 60x/sec
    val unusedTick = frameTickProvider()
    if (unusedTick < 0L) return@Canvas

    val w = size.width
    val h = size.height
    val groundY = h * 0.78f
    val scaleUnit = (w.coerceAtMost(h * 0.65f) * 0.088f).coerceIn(28f, 62f)

    // Screen shake offset on impacts
    val shakeAmp = engine.screenShake * 18f
    val shakeX = if (shakeAmp > 0.2f) sin(engine.worldTime * 95f) * shakeAmp else 0f
    val shakeY = if (shakeAmp > 0.2f) sin(engine.worldTime * 117f) * shakeAmp * 0.7f else 0f

    withTransform({
      translate(left = shakeX, top = shakeY)
    }) {
      drawBackgroundWorld(
        stage = engine.stage,
        worldTime = engine.worldTime,
        cameraScroll = engine.cameraScroll,
        groundY = groundY,
        ambientMotes = engine.ambientMotes,
      )

      // Dashed cyan reticle sits behind characters for clean depth
      drawTargetMarkers(
        markers = engine.targetMarkers,
        groundY = groundY,
        scaleUnit = scaleUnit,
      )

      // Monsters drawn before hero so melee slash overlaps cleanly
      engine.enemies.forEach { enemy ->
        drawEnemy(
          enemy = enemy,
          groundY = groundY,
          worldTime = engine.worldTime,
        )
      }

      // Blink-dash speed beam & ghost afterimages behind hero
      drawBlinkTrails(
        trails = engine.blinkTrails,
        groundY = groundY,
        scaleUnit = scaleUnit,
      )

      // Articulated hero with 3 health dots
      drawHero(
        hero = engine.hero,
        groundY = groundY,
        worldTime = engine.worldTime,
        scaleUnit = scaleUnit,
      )

      // Slash crescent arcs
      drawSlashArcs(
        arcs = engine.slashArcs,
        groundY = groundY,
        scaleUnit = scaleUnit,
      )

      // Glowing cyan energy swords flying through the air
      engine.projectiles.forEach { proj ->
        drawSwordProjectile(
          proj = proj,
          groundY = groundY,
          scaleUnit = scaleUnit,
        )
      }

      // Bright muzzle flash & impact light splashes!
      drawLightSplashes(
        splashes = engine.lightSplashes,
        groundY = groundY,
        scaleUnit = scaleUnit,
      )

      // Collectibles, spinning sword flairs, particles, and floating outlined score popups
      drawFloatingHorns(
        horns = engine.floatingHorns,
        groundY = groundY,
        scaleUnit = scaleUnit,
      )
      drawSpinningSwords(
        swords = engine.spinningSwords,
        groundY = groundY,
        scaleUnit = scaleUnit,
      )
      drawParticles(
        particles = engine.particles,
        groundY = groundY,
      )
      drawFloatingTexts(
        texts = engine.floatingTexts,
        textMeasurer = textMeasurer,
        groundY = groundY,
      )
    }
  }
}
