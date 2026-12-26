package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.game.CoinItem
import com.example.game.FloatingCallout
import com.example.game.GameEngine
import com.example.game.OilPuddle
import com.example.game.Particle
import com.example.game.SideProp
import com.example.ui.theme.AsphaltBase
import com.example.ui.theme.AsphaltDarkSpeck
import com.example.ui.theme.AsphaltLightSpeck
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.CurbCream
import com.example.ui.theme.CurbRed
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.GoldCoinShade
import com.example.ui.theme.GrassBushRim
import com.example.ui.theme.GrassDarkBush
import com.example.ui.theme.GrassMint
import com.example.ui.theme.GrassMintDot
import com.example.ui.theme.GrassOrbAmber
import com.example.ui.theme.GrassOrbHighlight
import com.example.ui.theme.HeadlightCore
import com.example.ui.theme.HeadlightGlow
import com.example.ui.theme.HotPink
import com.example.ui.theme.LaneDashCream
import com.example.ui.theme.OutlineNavy
import com.example.ui.theme.PlayerFairing
import com.example.ui.theme.PlayerHelmet
import com.example.ui.theme.PlayerSuit
import com.example.ui.theme.RivalCream
import com.example.ui.theme.RivalGreen
import com.example.ui.theme.RivalLavender
import com.example.ui.theme.RivalOlive
import com.example.ui.theme.RivalPlum
import com.example.ui.theme.RivalRose
import com.example.ui.theme.RivalSky
import com.example.ui.theme.RivalTeal
import com.example.ui.theme.TealOil
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val rivalColors = listOf(
  RivalGreen,
  RivalRose,
  RivalTeal,
  RivalLavender,
  RivalCream,
  RivalPlum,
  RivalOlive,
  RivalSky,
)

@Composable
fun GameWorldCanvas(
  engine: GameEngine,
  frameTickProvider: () -> Long,
  modifier: Modifier = Modifier,
) {
  val textMeasurer = rememberTextMeasurer()

  Canvas(modifier = modifier.fillMaxSize()) {
    val unusedTick = frameTickProvider()
    if (unusedTick < 0L) return@Canvas

    val w = size.width
    val h = size.height
    val roadLeftPx = GameEngine.ROAD_LEFT * w
    val roadRightPx = GameEngine.ROAD_RIGHT * w
    val roadW = roadRightPx - roadLeftPx
    val pxPerMeter = h / (GameEngine.VISIBLE_METERS_AHEAD + GameEngine.VISIBLE_METERS_BEHIND)
    val scrollPx = engine.player.distance * pxPerMeter
    val bikeUnit = (w.coerceAtMost(h * 0.65f) * 0.088f).coerceIn(26f, 54f)

    // Subtle impact screen shake
    val shakeAmp = engine.screenShake * 14f
    val shakeX = if (shakeAmp > 0.2f) sin(engine.worldTime * 88f) * shakeAmp else 0f
    val shakeY = if (shakeAmp > 0.2f) cos(engine.worldTime * 103f) * shakeAmp * 0.7f else 0f

    withTransform({
      translate(left = shakeX, top = shakeY)
    }) {
      // 1. Mint sage grass shoulders with halftone polka dots
      drawGrassShoulders(scrollPx = scrollPx, roadLeftPx = roadLeftPx, roadRightPx = roadRightPx)

      // 2. Side scenery props (bushes & golden orbs)
      engine.sideProps.forEach { prop ->
        val sy = engine.distanceToScreenY(prop.distance) * h
        if (sy > -120f && sy < h + 120f) {
          drawSideProp(prop = prop, sy = sy, w = w)
        }
      }

      // 3. Textured asphalt track + alternating red/cream curbs + dashed lane lines
      drawRoadSurface(
        scrollPx = scrollPx,
        roadLeftPx = roadLeftPx,
        roadRightPx = roadRightPx,
        roadW = roadW,
      )

      // 4. Checkered FINIS line banner across the road
      val finishY = engine.distanceToScreenY(GameEngine.RACE_LENGTH) * h
      if (finishY > -120f && finishY < h + 120f) {
        drawFinishLine(
          y = finishY,
          roadLeftPx = roadLeftPx,
          roadW = roadW,
          textMeasurer = textMeasurer,
        )
      }

      // 5. Iconic overlapping scaly turquoise & hot-pink oil slick trail!
      engine.oilPuddles.forEach { puddle ->
        val sy = engine.distanceToScreenY(puddle.distance) * h
        if (sy > -80f && sy < h + 80f) {
          drawOilPuddle(puddle = puddle, sy = sy, w = w)
        }
      }

      // 5.5 Scorched craters left where rival motorcycles exploded
      engine.wreckMarks.forEach { mark ->
        val sy = engine.distanceToScreenY(mark.distance) * h
        if (sy > -100f && sy < h + 100f) {
          drawWreckMark(cx = mark.x * w, cy = sy, unit = bikeUnit)
        }
      }

      // 6. Flipping golden coins
      engine.coins.forEach { coin ->
        val sy = engine.distanceToScreenY(coin.distance) * h
        if (sy > -80f && sy < h + 80f) {
          drawCoin(coin = coin, sy = sy, w = w, radius = bikeUnit * 0.44f)
        }
      }

      // 7. Rival bikes (drawn with spin-out rotation if slipping on oil!)
      engine.rivals.forEach { rival ->
        val sy = engine.distanceToScreenY(rival.distance) * h
        if (sy > -bikeUnit * 3f && sy < h + bikeUnit * 3f) {
          val fairing = rivalColors[rival.colorIndex % rivalColors.size]
          val suit = if (rival.colorIndex % 2 == 0) PlayerSuit else Color(0xFF4A2E50)
          val helmet = if (rival.colorIndex % 3 == 0) RivalCream else GoldCoin
          drawMotorcycle(
            cx = rival.x * w,
            cy = sy,
            unit = bikeUnit,
            fairingColor = fairing,
            suitColor = suit,
            helmetColor = helmet,
            tiltDeg = rival.tiltDeg,
            spinAngleDeg = rival.spinAngle,
            hasHeadlight = false,
          )
        }
      }

      // 8. Player bike with coral fairing, golden helmet, optional headlight, and Turbo/Boost effects!
      val px = engine.player.x * w
      val py = engine.player.screenY * h
      val hasSpeedBoost = engine.turboStabilActive || engine.speedBoostMultiplier > 1
      if (hasSpeedBoost) {
        drawTurboSpeedLines(worldTime = engine.worldTime, roadLeftPx = roadLeftPx, roadRightPx = roadRightPx)
        if (engine.turboStabilActive) {
          val pulse = 1f + sin(engine.worldTime * 18f) * 0.10f
          val shieldR = bikeUnit * 1.56f * pulse
          drawCircle(
            color = TealOil.copy(alpha = 0.25f),
            radius = shieldR,
            center = Offset(px, py),
          )
          drawCircle(
            color = GoldCoin.copy(alpha = 0.90f),
            radius = shieldR,
            center = Offset(px, py),
            style = Stroke(width = 5f),
          )
        }
        // Twin blazing exhaust flames behind rear tire
        val flameScale = if (engine.turboStabilActive) 1.8f else 1.1f
        val flameLen = bikeUnit * (flameScale + 0.45f * abs(sin(engine.worldTime * 42f)))
        drawOval(
          color = GoldCoin,
          topLeft = Offset(px - bikeUnit * 0.30f, py + bikeUnit * 0.84f),
          size = Size(bikeUnit * 0.26f, flameLen),
        )
        drawOval(
          color = if (engine.turboStabilActive) TealOil else CoralAccent,
          topLeft = Offset(px + bikeUnit * 0.04f, py + bikeUnit * 0.84f),
          size = Size(bikeUnit * 0.26f, flameLen),
        )
      }
      val blinkSkip = !engine.turboStabilActive && engine.player.bumpTimer > 0f && ((engine.worldTime * 18f).toInt() % 2 == 0)
      if (!blinkSkip) {
        drawMotorcycle(
          cx = px,
          cy = py,
          unit = bikeUnit * 1.05f,
          fairingColor = PlayerFairing,
          suitColor = PlayerSuit,
          helmetColor = PlayerHelmet,
          tiltDeg = engine.player.tiltDeg,
          spinAngleDeg = 0f,
          hasHeadlight = engine.hudState.value.upgrades.lights > 0,
        )
      }

      // 9. Sparks, oil droplets, and floating retro callouts
      engine.particles.forEach { pt ->
        drawParticle(pt = pt, w = w, h = h)
      }
      engine.callouts.forEach { callout ->
        drawCallout(callout = callout, w = w, h = h, textMeasurer = textMeasurer)
      }
    }
  }
}

private fun DrawScope.drawGrassShoulders(
  scrollPx: Float,
  roadLeftPx: Float,
  roadRightPx: Float,
) {
  val w = size.width
  val h = size.height
  drawRect(color = GrassMint, size = Size(w, h))

  // Playful scrolling halftone polka dots on grass shoulders
  val spacing = 28f
  val offsetY = ((scrollPx % spacing) + spacing) % spacing
  val dotR = 4.6f
  var row = -1
  var y = offsetY - spacing
  while (y < h + spacing) {
    val shift = if (row % 2 == 0) 0f else spacing * 0.5f
    var x = shift
    while (x < roadLeftPx) {
      drawCircle(color = GrassMintDot, radius = dotR, center = Offset(x, y))
      x += spacing
    }
    x = roadRightPx + shift * 0.5f
    while (x < w + spacing) {
      drawCircle(color = GrassMintDot, radius = dotR, center = Offset(x, y))
      x += spacing
    }
    y += spacing
    row++
  }
}

private fun DrawScope.drawSideProp(
  prop: SideProp,
  sy: Float,
  w: Float,
) {
  val cx = prop.x * w
  val r = prop.radiusNorm * w
  // Grounded shadow
  drawCircle(color = OutlineNavy.copy(alpha = 0.22f), radius = r, center = Offset(cx + 5f, sy + 7f))
  if (prop.isAmberOrb) {
    drawCircle(color = GrassOrbAmber, radius = r, center = Offset(cx, sy))
    drawCircle(color = GrassOrbHighlight, radius = r * 0.36f, center = Offset(cx - r * 0.28f, sy - r * 0.28f))
    drawCircle(color = OutlineNavy, radius = r, center = Offset(cx, sy), style = Stroke(width = 3.5f))
  } else {
    drawCircle(color = GrassDarkBush, radius = r, center = Offset(cx, sy))
    drawCircle(color = GrassBushRim, radius = r, center = Offset(cx, sy), style = Stroke(width = 4.5f))
    drawCircle(color = GrassMintDot.copy(alpha = 0.5f), radius = r * 0.34f, center = Offset(cx - r * 0.22f, sy - r * 0.22f))
  }
}

private fun DrawScope.drawRoadSurface(
  scrollPx: Float,
  roadLeftPx: Float,
  roadRightPx: Float,
  roadW: Float,
) {
  val h = size.height
  val curbW = (roadW * 0.048f).coerceIn(10f, 20f)

  // Asphalt base
  drawRect(
    color = AsphaltBase,
    topLeft = Offset(roadLeftPx, 0f),
    size = Size(roadW, h),
  )

  // Retro subtle speckled asphalt grain
  val tileH = 120f
  val grainOff = ((scrollPx % tileH) + tileH) % tileH
  var baseTileY = grainOff - tileH
  while (baseTileY < h + tileH) {
    for (i in 0 until 14) {
      val rawX = i * 53 + (baseTileY * 0.1f).toInt()
      val modW = roadW.toInt().coerceAtLeast(1)
      val gx = roadLeftPx + ((rawX % modW) + modW) % modW
      val gy = baseTileY + (i * 29) % tileH
      drawRect(
        color = if (i % 2 == 0) AsphaltDarkSpeck else AsphaltLightSpeck,
        topLeft = Offset(gx, gy),
        size = Size(6f, 6f),
      )
    }
    baseTileY += tileH
  }

  // Alternating coral-red & warm-cream rumble curbs along both edges
  val stripeH = 62f
  val curbOff = ((scrollPx % (stripeH * 2f)) + (stripeH * 2f)) % (stripeH * 2f)
  var cy = curbOff - stripeH * 2f
  var idx = 0
  while (cy < h + stripeH) {
    val cColor = if (idx % 2 == 0) CurbRed else CurbCream
    drawRect(color = cColor, topLeft = Offset(roadLeftPx - curbW, cy), size = Size(curbW, stripeH + 1f))
    drawRect(color = cColor, topLeft = Offset(roadRightPx, cy), size = Size(curbW, stripeH + 1f))
    cy += stripeH
    idx++
  }
  drawLine(color = OutlineNavy, start = Offset(roadLeftPx - curbW, 0f), end = Offset(roadLeftPx - curbW, h), strokeWidth = 4f)
  drawLine(color = OutlineNavy, start = Offset(roadRightPx + curbW, 0f), end = Offset(roadRightPx + curbW, h), strokeWidth = 4f)

  // Three dashed off-white lane dividers (4 smooth lanes!)
  val dashH = 74f
  val gapH = 68f
  val period = dashH + gapH
  val dashOff = ((scrollPx % period) + period) % period
  val laneW = roadW / 4f
  for (laneDiv in 1..3) {
    val lx = roadLeftPx + laneW * laneDiv
    var dy = dashOff - period
    while (dy < h + period) {
      drawRect(
        color = LaneDashCream.copy(alpha = 0.85f),
        topLeft = Offset(lx - 4.5f, dy),
        size = Size(9f, dashH),
      )
      dy += period
    }
  }
}

private fun DrawScope.drawFinishLine(
  y: Float,
  roadLeftPx: Float,
  roadW: Float,
  textMeasurer: TextMeasurer,
) {
  val cols = 10
  val sqW = roadW / cols
  val sqH = 22f
  for (r in 0..1) {
    for (c in 0 until cols) {
      val fill = if ((r + c) % 2 == 0) CurbCream else OutlineNavy
      drawRect(color = fill, topLeft = Offset(roadLeftPx + c * sqW, y + r * sqH - sqH), size = Size(sqW + 1f, sqH + 1f))
    }
  }
  // Coral banner across road reading "FINIS"
  val bannerH = 42f
  val bannerTop = y - sqH - bannerH - 6f
  drawRoundRect(
    color = CoralAccent,
    topLeft = Offset(roadLeftPx - 14f, bannerTop),
    size = Size(roadW + 28f, bannerH),
    cornerRadius = CornerRadius(10f, 10f),
  )
  drawRoundRect(
    color = OutlineNavy,
    topLeft = Offset(roadLeftPx - 14f, bannerTop),
    size = Size(roadW + 28f, bannerH),
    cornerRadius = CornerRadius(10f, 10f),
    style = Stroke(width = 4f),
  )
  val textStyle = TextStyle(
    fontFamily = FredokaFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
    color = CreamText,
    letterSpacing = 4.sp,
  )
  val measured = textMeasurer.measure("FINIS", textStyle)
  drawText(
    textLayoutResult = measured,
    topLeft = Offset(roadLeftPx + (roadW - measured.size.width) * 0.5f, bannerTop + (bannerH - measured.size.height) * 0.5f),
  )
}

private fun DrawScope.drawOilPuddle(
  puddle: OilPuddle,
  sy: Float,
  w: Float,
) {
  val cx = puddle.x * w
  val rx = puddle.radiusNorm * w
  val ry = rx * 0.58f
  val fill = if (puddle.isPink) HotPink else TealOil
  drawOval(
    color = fill,
    topLeft = Offset(cx - rx, sy - ry),
    size = Size(rx * 2f, ry * 2f),
  )
  drawOval(
    color = OutlineNavy,
    topLeft = Offset(cx - rx, sy - ry),
    size = Size(rx * 2f, ry * 2f),
    style = Stroke(width = 3.2f),
  )
}

private fun DrawScope.drawCoin(
  coin: CoinItem,
  sy: Float,
  w: Float,
  radius: Float,
) {
  val cx = coin.x * w
  val flipScale = (0.35f + 0.65f * abs(cos(coin.phase))).coerceIn(0.35f, 1f)
  val rx = radius * flipScale
  val ry = radius

  drawOval(
    color = OutlineNavy.copy(alpha = 0.28f),
    topLeft = Offset(cx - rx * 0.9f + 4f, sy - ry * 0.85f + 6f),
    size = Size(rx * 1.8f, ry * 1.7f),
  )
  drawOval(
    color = GoldCoin,
    topLeft = Offset(cx - rx, sy - ry),
    size = Size(rx * 2f, ry * 2f),
  )
  drawOval(
    color = GoldCoinShade,
    topLeft = Offset(cx - rx * 0.72f, sy - ry * 0.72f),
    size = Size(rx * 1.44f, ry * 1.44f),
    style = Stroke(width = 2.6f),
  )
  // Crisp center coin slot mark
  drawLine(
    color = OutlineNavy,
    start = Offset(cx, sy - ry * 0.42f),
    end = Offset(cx, sy + ry * 0.42f),
    strokeWidth = (3.5f * flipScale).coerceAtLeast(1.8f),
    cap = StrokeCap.Round,
  )
  drawOval(
    color = OutlineNavy,
    topLeft = Offset(cx - rx, sy - ry),
    size = Size(rx * 2f, ry * 2f),
    style = Stroke(width = 3.4f),
  )
}

private fun DrawScope.drawMotorcycle(
  cx: Float,
  cy: Float,
  unit: Float,
  fairingColor: Color,
  suitColor: Color,
  helmetColor: Color,
  tiltDeg: Float,
  spinAngleDeg: Float,
  hasHeadlight: Boolean,
) {
  val outline = (unit * 0.082f).coerceAtLeast(3.2f)

  // Soft tilted drop shadow under the bike
  drawOval(
    color = OutlineNavy.copy(alpha = 0.30f),
    topLeft = Offset(cx - unit * 0.56f + 8f, cy - unit * 0.96f + 10f),
    size = Size(unit * 1.12f, unit * 2.1f),
  )

  withTransform({
    translate(left = cx, top = cy)
    rotate(degrees = tiltDeg + spinAngleDeg, pivot = Offset.Zero)
  }) {
    // Bright headlight beam (Lampu Malam upgrade!)
    if (hasHeadlight) {
      val beam = Path().apply {
        moveTo(-unit * 0.16f, -unit * 1.05f)
        lineTo(-unit * 1.25f, -unit * 4.4f)
        lineTo(unit * 1.25f, -unit * 4.4f)
        lineTo(unit * 0.16f, -unit * 1.05f)
        close()
      }
      drawPath(path = beam, color = HeadlightGlow)
      val core = Path().apply {
        moveTo(-unit * 0.10f, -unit * 1.05f)
        lineTo(-unit * 0.45f, -unit * 3.1f)
        lineTo(unit * 0.45f, -unit * 3.1f)
        lineTo(unit * 0.10f, -unit * 1.05f)
        close()
      }
      drawPath(path = core, color = HeadlightCore)
    }

    // Rear & front tires
    drawRoundRect(
      color = OutlineNavy,
      topLeft = Offset(-unit * 0.14f, unit * 0.52f),
      size = Size(unit * 0.28f, unit * 0.58f),
      cornerRadius = CornerRadius(8f, 8f),
    )
    drawRoundRect(
      color = OutlineNavy,
      topLeft = Offset(-unit * 0.12f, -unit * 1.16f),
      size = Size(unit * 0.24f, unit * 0.46f),
      cornerRadius = CornerRadius(8f, 8f),
    )

    // Bike body / fairing capsule
    val bodyPath = Path().apply {
      moveTo(0f, -unit * 1.08f)
      cubicTo(unit * 0.46f, -unit * 0.85f, unit * 0.50f, unit * 0.35f, unit * 0.26f, unit * 0.84f)
      lineTo(-unit * 0.26f, unit * 0.84f)
      cubicTo(-unit * 0.50f, unit * 0.35f, -unit * 0.46f, -unit * 0.85f, 0f, -unit * 1.08f)
      close()
    }
    drawPath(path = bodyPath, color = fairingColor)
    // Center racing stripe
    drawLine(
      color = helmetColor,
      start = Offset(0f, -unit * 0.96f),
      end = Offset(0f, unit * 0.72f),
      strokeWidth = unit * 0.12f,
      cap = StrokeCap.Round,
    )
    drawPath(path = bodyPath, color = OutlineNavy, style = Stroke(width = outline, join = StrokeJoin.Round))

    // Rider arms reaching up to handlebars
    drawLine(
      color = OutlineNavy,
      start = Offset(-unit * 0.28f, unit * 0.02f),
      end = Offset(-unit * 0.66f, -unit * 0.56f),
      strokeWidth = unit * 0.24f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = helmetColor,
      start = Offset(-unit * 0.28f, unit * 0.02f),
      end = Offset(-unit * 0.66f, -unit * 0.56f),
      strokeWidth = unit * 0.12f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = OutlineNavy,
      start = Offset(unit * 0.28f, unit * 0.02f),
      end = Offset(unit * 0.66f, -unit * 0.56f),
      strokeWidth = unit * 0.24f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = helmetColor,
      start = Offset(unit * 0.28f, unit * 0.02f),
      end = Offset(unit * 0.66f, -unit * 0.56f),
      strokeWidth = unit * 0.12f,
      cap = StrokeCap.Round,
    )

    // Wide handlebars
    drawLine(
      color = OutlineNavy,
      start = Offset(-unit * 0.70f, -unit * 0.56f),
      end = Offset(unit * 0.70f, -unit * 0.56f),
      strokeWidth = outline * 2.1f,
      cap = StrokeCap.Round,
    )

    // Rider shoulders / racing jacket
    drawOval(
      color = suitColor,
      topLeft = Offset(-unit * 0.42f, -unit * 0.14f),
      size = Size(unit * 0.84f, unit * 0.68f),
    )
    drawOval(
      color = OutlineNavy,
      topLeft = Offset(-unit * 0.42f, -unit * 0.14f),
      size = Size(unit * 0.84f, unit * 0.68f),
      style = Stroke(width = outline),
    )

    // Headlight lens dot at nose
    drawCircle(color = CurbCream, radius = unit * 0.13f, center = Offset(0f, -unit * 0.78f))
    drawCircle(color = OutlineNavy, radius = unit * 0.13f, center = Offset(0f, -unit * 0.78f), style = Stroke(width = outline * 0.7f))

    // Rider retro helmet with visor & racing shine
    val helmCenter = Offset(0f, -unit * 0.10f)
    val helmR = unit * 0.30f
    drawCircle(color = helmetColor, radius = helmR, center = helmCenter)
    // Visor arc facing forward (up)
    drawArc(
      color = OutlineNavy,
      startAngle = 215f,
      sweepAngle = 110f,
      useCenter = false,
      topLeft = Offset(helmCenter.x - helmR * 0.74f, helmCenter.y - helmR * 0.74f),
      size = Size(helmR * 1.48f, helmR * 1.48f),
      style = Stroke(width = unit * 0.11f, cap = StrokeCap.Round),
    )
    drawCircle(color = OutlineNavy, radius = helmR, center = helmCenter, style = Stroke(width = outline))
  }
}

private fun DrawScope.drawParticle(
  pt: Particle,
  w: Float,
  h: Float,
) {
  val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
  drawCircle(
    color = Color(pt.colorArgb.toInt()).copy(alpha = alpha),
    radius = pt.size * (0.4f + alpha * 0.65f),
    center = Offset(pt.x * w, pt.screenY * h),
  )
}

private fun DrawScope.drawCallout(
  callout: FloatingCallout,
  w: Float,
  h: Float,
  textMeasurer: TextMeasurer,
) {
  val p = (callout.age / callout.maxAge).coerceIn(0f, 1f)
  val alpha = (1f - p * p).coerceIn(0f, 1f)
  val tx = callout.x * w
  val ty = callout.screenY * h
  val fillColor = (if (callout.isPink) HotPink else CoralAccent).copy(alpha = alpha)
  val outlineStyle = TextStyle(
    fontFamily = FredokaFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 20.sp,
    color = OutlineNavy.copy(alpha = alpha),
    drawStyle = Stroke(width = 7f, join = StrokeJoin.Round),
  )
  val fillStyle = TextStyle(
    fontFamily = FredokaFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 20.sp,
    color = fillColor,
  )
  val mOut = textMeasurer.measure(callout.text, outlineStyle)
  val mFill = textMeasurer.measure(callout.text, fillStyle)
  val topLeft = Offset(tx - mFill.size.width * 0.5f, ty - mFill.size.height * 0.5f)
  drawText(textLayoutResult = mOut, topLeft = topLeft)
  drawText(textLayoutResult = mFill, topLeft = topLeft)
}

private fun DrawScope.drawTurboSpeedLines(
  worldTime: Float,
  roadLeftPx: Float,
  roadRightPx: Float,
) {
  val w = size.width
  val h = size.height
  val count = 22
  for (i in 0 until count) {
    val speed = 2800f + (i % 4) * 750f
    val y = ((worldTime * speed + i * 163f) % (h + 260f)) - 130f
    val x = when (i % 3) {
      0 -> (i * 37f) % (roadLeftPx.coerceAtLeast(10f))
      1 -> roadRightPx + (i * 41f) % ((w - roadRightPx).coerceAtLeast(10f))
      else -> roadLeftPx + 18f + (i * 67f) % ((roadRightPx - roadLeftPx - 36f).coerceAtLeast(20f))
    }
    drawLine(
      color = (if (i % 2 == 0) TealOil else GoldCoin).copy(alpha = 0.65f),
      start = Offset(x, y),
      end = Offset(x, y + 125f),
      strokeWidth = 5f,
      cap = StrokeCap.Round,
    )
  }
}

private fun DrawScope.drawWreckMark(
  cx: Float,
  cy: Float,
  unit: Float,
) {
  // Scorched crater + scattered debris marks where the bike was destroyed
  drawCircle(color = OutlineNavy.copy(alpha = 0.55f), radius = unit * 1.15f, center = Offset(cx, cy))
  drawCircle(color = CoralAccent.copy(alpha = 0.65f), radius = unit * 0.72f, center = Offset(cx, cy))
  drawCircle(color = GoldCoin.copy(alpha = 0.75f), radius = unit * 0.36f, center = Offset(cx - unit * 0.14f, cy - unit * 0.1f))
  drawLine(
    color = OutlineNavy,
    start = Offset(cx - unit * 0.85f, cy - unit * 0.45f),
    end = Offset(cx + unit * 0.85f, cy + unit * 0.55f),
    strokeWidth = unit * 0.18f,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = PlayerFairing,
    start = Offset(cx + unit * 0.72f, cy - unit * 0.6f),
    end = Offset(cx - unit * 0.65f, cy + unit * 0.45f),
    strokeWidth = unit * 0.15f,
    cap = StrokeCap.Round,
  )
}

