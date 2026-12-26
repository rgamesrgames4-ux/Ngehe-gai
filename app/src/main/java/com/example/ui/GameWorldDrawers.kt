package com.example.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.AmbientMote
import com.example.game.HeroPose
import com.example.game.HeroState
import com.example.game.SwordProjectile
import com.example.ui.theme.CreamTunic
import com.example.ui.theme.DawnMountainFar
import com.example.ui.theme.DawnMountainNear
import com.example.ui.theme.DawnPineFront
import com.example.ui.theme.DawnSkyHorizon
import com.example.ui.theme.DawnSkyMid
import com.example.ui.theme.DawnSkyTop
import com.example.ui.theme.DotEmpty
import com.example.ui.theme.DuskMountainFar
import com.example.ui.theme.DuskMountainNear
import com.example.ui.theme.DuskPineFront
import com.example.ui.theme.DuskSkyHorizon
import com.example.ui.theme.DuskSkyMid
import com.example.ui.theme.DuskSkyTop
import com.example.ui.theme.GroundBottomSilhouette
import com.example.ui.theme.GroundDeep
import com.example.ui.theme.GroundEdge
import com.example.ui.theme.GroundGridLine
import com.example.ui.theme.GroundTop
import com.example.ui.theme.HeroPants
import com.example.ui.theme.HeroRed
import com.example.ui.theme.HeroRedDark
import com.example.ui.theme.HeroSkin
import com.example.ui.theme.MountainFar
import com.example.ui.theme.MountainFarEdge
import com.example.ui.theme.MountainNear
import com.example.ui.theme.MountainNearEdge
import com.example.ui.theme.OutlineEspresso
import com.example.ui.theme.PineBack
import com.example.ui.theme.PineFront
import com.example.ui.theme.SunsetCloudTint
import com.example.ui.theme.SunsetSkyHorizon
import com.example.ui.theme.SunsetSkyMid
import com.example.ui.theme.SunsetSkyTop
import com.example.ui.theme.SunsetSunCream
import com.example.ui.theme.SwordCyan
import com.example.ui.theme.SwordCyanLight
import com.example.ui.theme.SwordGlow
import com.example.ui.theme.SwordGold
import com.example.ui.theme.TunicTrim
import kotlin.math.abs
import kotlin.math.sin

private data class StagePalette(
  val skyTop: Color,
  val skyMid: Color,
  val skyHorizon: Color,
  val mountainFar: Color,
  val mountainNear: Color,
  val pineFront: Color,
)

private fun paletteForStage(stage: Int): StagePalette = when ((stage - 1) % 3) {
  1 -> StagePalette(DuskSkyTop, DuskSkyMid, DuskSkyHorizon, DuskMountainFar, DuskMountainNear, DuskPineFront)
  2 -> StagePalette(DawnSkyTop, DawnSkyMid, DawnSkyHorizon, DawnMountainFar, DawnMountainNear, DawnPineFront)
  else -> StagePalette(SunsetSkyTop, SunsetSkyMid, SunsetSkyHorizon, MountainFar, MountainNear, PineFront)
}

internal fun DrawScope.drawBackgroundWorld(
  stage: Int,
  worldTime: Float,
  cameraScroll: Float,
  groundY: Float,
  ambientMotes: List<AmbientMote>,
) {
  val w = size.width
  val h = size.height
  val palette = paletteForStage(stage)

  // Sky gradient
  drawRect(
    brush = Brush.verticalGradient(
      colorStops = arrayOf(
        0.0f to palette.skyTop,
        0.46f to palette.skyMid,
        0.78f to palette.skyHorizon,
      ),
      startY = 0f,
      endY = groundY,
    ),
    size = Size(w, groundY + 4f),
  )

  // Large pale cream sun in upper-right sky
  val sunCenter = Offset(w * 0.72f, groundY * 0.42f)
  val sunRadius = (w.coerceAtMost(h) * 0.14f)
  drawCircle(color = SunsetSunCream.copy(alpha = 0.22f), radius = sunRadius * 1.32f, center = sunCenter)
  drawCircle(color = SunsetSunCream, radius = sunRadius, center = sunCenter)

  // Soft drifting clouds
  drawSoftCloud(
    centerX = ((w * 0.42f - worldTime * 11f) % (w + 260f) + (w + 260f)) % (w + 260f) - 130f,
    centerY = groundY * 0.44f,
    width = w * 0.34f,
    height = sunRadius * 0.42f,
  )
  drawSoftCloud(
    centerX = ((w * 0.92f - worldTime * 8f) % (w + 260f) + (w + 260f)) % (w + 260f) - 130f,
    centerY = groundY * 0.22f,
    width = w * 0.28f,
    height = sunRadius * 0.36f,
  )
  drawSoftCloud(
    centerX = ((w * 0.12f - worldTime * 6f) % (w + 260f) + (w + 260f)) % (w + 260f) - 130f,
    centerY = groundY * 0.32f,
    width = w * 0.25f,
    height = sunRadius * 0.30f,
  )

  // Far angular mountain ridge with crisp rim highlight
  val farShift = -(cameraScroll * w * 0.08f)
  drawMountainRange(
    baseY = groundY,
    shiftX = farShift,
    fill = palette.mountainFar,
    edge = MountainFarEdge.copy(alpha = 0.65f),
    strokeWidth = 6f,
    points = listOf(
      -0.25f to 0.30f,
      0.04f to 0.16f,
      0.24f to 0.34f,
      0.44f to 0.68f,
      0.69f to 0.72f,
      0.86f to 0.56f,
      1.08f to 0.64f,
      1.30f to 0.32f,
    ),
    peakScale = groundY * 0.52f,
  )

  // Near terracotta mountain ridge
  val nearShift = -(cameraScroll * w * 0.18f)
  drawMountainRange(
    baseY = groundY,
    shiftX = nearShift,
    fill = palette.mountainNear,
    edge = MountainNearEdge.copy(alpha = 0.5f),
    strokeWidth = 4f,
    points = listOf(
      -0.20f to 0.20f,
      0.08f to 0.38f,
      0.26f to 0.18f,
      0.48f to 0.34f,
      0.72f to 0.14f,
      0.92f to 0.32f,
      1.18f to 0.22f,
      1.38f to 0.30f,
    ),
    peakScale = groundY * 0.48f,
  )

  // Layered maroon pine tree silhouettes
  val treeShift = (cameraScroll * w * 0.32f)
  val pinePositions = listOf(0.06f, 0.16f, 0.24f, 0.38f, 0.52f, 0.61f, 0.77f, 0.86f, 0.94f)
  pinePositions.forEachIndexed { idx, baseNorm ->
    val rawX = ((baseNorm * w - treeShift) % (w + 180f) + (w + 180f)) % (w + 180f) - 90f
    val isBack = idx % 2 == 0
    val treeH = groundY * (if (isBack) 0.16f else 0.19f) * (0.85f + (idx % 3) * 0.14f)
    val treeW = treeH * 0.58f
    drawPineTree(
      centerX = rawX,
      baseY = groundY,
      width = treeW,
      height = treeH,
      color = if (isBack) PineBack else palette.pineFront,
    )
  }

  // Drifting warm dust/pollen motes across the sky
  ambientMotes.forEach { mote ->
    val mx = mote.x * w
    val my = mote.y * groundY
    val r = mote.size * 3.2f
    withTransform({
      rotate(degrees = -28f, pivot = Offset(mx, my))
    }) {
      drawOval(
        color = SunsetSunCream.copy(alpha = 0.65f),
        topLeft = Offset(mx - r * 1.3f, my - r * 0.6f),
        size = Size(r * 2.6f, r * 1.2f),
      )
    }
  }

  // Perspective grid ground floor
  val groundHeight = h - groundY
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(GroundTop, GroundDeep),
      startY = groundY,
      endY = h,
    ),
    topLeft = Offset(0f, groundY),
    size = Size(w, groundHeight),
  )

  // Warm sunlit ground ledge strip + thick espresso outline
  val ledgeH = (h * 0.015f).coerceAtLeast(10f)
  drawRect(
    color = GroundEdge,
    topLeft = Offset(0f, groundY),
    size = Size(w, ledgeH),
  )
  drawLine(
    color = OutlineEspresso,
    start = Offset(0f, groundY),
    end = Offset(w, groundY),
    strokeWidth = 5f,
  )

  // Perspective horizontal & converging grid lines synced to camera movement
  val gridColor = GroundGridLine.copy(alpha = 0.72f)
  val horizonRows = listOf(0.24f, 0.56f)
  horizonRows.forEach { frac ->
    val rowY = groundY + ledgeH + (groundHeight - ledgeH) * frac
    drawLine(
      color = gridColor,
      start = Offset(0f, rowY),
      end = Offset(w, rowY),
      strokeWidth = 3f,
    )
  }

  val colCount = 6
  val colSpacing = w / 3.4f
  val scrollOffset = ((cameraScroll * w * 0.65f) % colSpacing + colSpacing) % colSpacing
  val centerX = w * 0.5f
  for (i in -2..colCount) {
    val topX = i * colSpacing - scrollOffset
    val spread = (topX - centerX) * 0.34f
    val bottomX = topX + spread
    drawLine(
      color = gridColor,
      start = Offset(topX, groundY + ledgeH),
      end = Offset(bottomX, h),
      strokeWidth = 3.5f,
    )
  }

  // Dark rocky foreground framing band at bottom edge
  val ridgePath = Path().apply {
    moveTo(0f, h)
    val steps = 12
    for (i in 0..steps) {
      val rx = (i.toFloat() / steps) * w
      val peak = if (i % 2 == 0) h - groundHeight * 0.14f else h - groundHeight * 0.25f
      lineTo(rx, peak)
    }
    lineTo(w, h)
    close()
  }
  drawPath(path = ridgePath, color = GroundBottomSilhouette)
}

private fun DrawScope.drawSoftCloud(centerX: Float, centerY: Float, width: Float, height: Float) {
  drawOval(
    color = SunsetCloudTint,
    topLeft = Offset(centerX - width * 0.5f, centerY - height * 0.5f),
    size = Size(width, height),
  )
  drawOval(
    color = SunsetCloudTint,
    topLeft = Offset(centerX - width * 0.28f, centerY - height * 0.92f),
    size = Size(width * 0.56f, height * 0.85f),
  )
}

private fun DrawScope.drawMountainRange(
  baseY: Float,
  shiftX: Float,
  fill: Color,
  edge: Color,
  strokeWidth: Float,
  points: List<Pair<Float, Float>>,
  peakScale: Float,
) {
  val w = size.width
  val path = Path()
  val ridge = Path()
  points.forEachIndexed { i, (nx, ny) ->
    val px = nx * w + shiftX * 0.35f
    val py = baseY - ny * peakScale
    if (i == 0) {
      path.moveTo(px, baseY + 6f)
      path.lineTo(px, py)
      ridge.moveTo(px, py)
    } else {
      path.lineTo(px, py)
      ridge.lineTo(px, py)
    }
  }
  val lastX = points.last().first * w + shiftX * 0.35f
  path.lineTo(lastX, baseY + 6f)
  path.close()
  drawPath(path = path, color = fill)
  drawPath(path = ridge, color = edge, style = Stroke(width = strokeWidth, join = StrokeJoin.Round))
}

private fun DrawScope.drawPineTree(
  centerX: Float,
  baseY: Float,
  width: Float,
  height: Float,
  color: Color,
) {
  val path = Path().apply {
    moveTo(centerX, baseY - height)
    lineTo(centerX + width * 0.5f, baseY + 2f)
    lineTo(centerX - width * 0.5f, baseY + 2f)
    close()
  }
  drawPath(path = path, color = color)
}

internal fun DrawScope.drawHero(
  hero: HeroState,
  groundY: Float,
  worldTime: Float,
  scaleUnit: Float,
) {
  // Subtle invulnerability blink after getting hurt (stay crisp and visible during BLINK dash!)
  if (hero.invulnTimer > 0f && hero.pose != HeroPose.BLINK && hero.blinkGlow <= 0.1f && ((worldTime * 18f).toInt() % 2 == 0)) {
    drawHealthDots(hero = hero, centerX = hero.x * size.width, topY = groundY - scaleUnit * 2.55f, scaleUnit = scaleUnit)
    return
  }

  val cx = hero.x * size.width
  val baseY = groundY - hero.yOffset * size.height
  val dir = if (hero.facingRight) 1f else -1f
  val outline = (scaleUnit * 0.068f).coerceAtLeast(3.5f)

  // Glowing cyan energy aura when flash-stepping after a sword shot!
  if (hero.blinkGlow > 0.05f) {
    drawOval(
      color = SwordCyan.copy(alpha = hero.blinkGlow * 0.45f),
      topLeft = Offset(cx - scaleUnit * 0.95f, baseY - scaleUnit * 2.0f),
      size = Size(scaleUnit * 1.90f, scaleUnit * 2.15f),
    )
  }

  // Contact shadow on ground
  drawOval(
    color = OutlineEspresso.copy(alpha = 0.28f),
    topLeft = Offset(cx - scaleUnit * 0.62f, groundY - scaleUnit * 0.10f),
    size = Size(scaleUnit * 1.24f, scaleUnit * 0.20f),
  )

  withTransform({
    translate(left = cx, top = baseY)
    scale(scaleX = dir, scaleY = 1f, pivot = Offset.Zero)
  }) {
    val breathe = sin(worldTime * 3.8f) * scaleUnit * 0.04f
    val isRunning = hero.pose == HeroPose.RUN
    val legSwing = when {
      isRunning -> sin(hero.runPhase) * 28f
      hero.pose == HeroPose.BLINK -> 36f
      hero.pose == HeroPose.THROW -> 24f
      hero.pose == HeroPose.SLASH -> 20f
      else -> 12f
    }

    // Flowing two-tail red scarf behind the hero
    val wave1 = sin(hero.scarfPhase) * scaleUnit * 0.16f
    val wave2 = sin(hero.scarfPhase + 1.4f) * scaleUnit * 0.14f
    val scarfPath = Path().apply {
      moveTo(-scaleUnit * 0.14f, -scaleUnit * 1.18f + breathe)
      lineTo(-scaleUnit * 0.88f, -scaleUnit * 1.28f + wave1)
      lineTo(-scaleUnit * 0.66f, -scaleUnit * 1.06f + wave1 * 0.6f)
      lineTo(-scaleUnit * 0.96f, -scaleUnit * 0.90f + wave2)
      lineTo(-scaleUnit * 0.14f, -scaleUnit * 0.96f + breathe)
      close()
    }
    drawPath(path = scarfPath, color = HeroRed)
    drawPath(
      path = scarfPath,
      color = OutlineEspresso,
      style = Stroke(width = outline, join = StrokeJoin.Round),
    )

    // Back leg
    drawLimb(
      start = Offset(-scaleUnit * 0.08f, -scaleUnit * 0.56f),
      length = scaleUnit * 0.56f,
      angleDeg = -legSwing,
      thickness = scaleUnit * 0.22f,
      fill = HeroPants,
      outline = outline,
    )

    // Front leg
    drawLimb(
      start = Offset(scaleUnit * 0.10f, -scaleUnit * 0.56f),
      length = scaleUnit * 0.56f,
      angleDeg = legSwing,
      thickness = scaleUnit * 0.22f,
      fill = HeroPants,
      outline = outline,
    )

    // Cream tunic torso with warm orange trim
    val torsoLeft = -scaleUnit * 0.28f
    val torsoTop = -scaleUnit * 1.22f + breathe
    val torsoW = scaleUnit * 0.56f
    val torsoH = scaleUnit * 0.68f
    val torsoColor = if (hero.hurtFlash > 0.2f) Color.White else CreamTunic
    drawRoundRect(
      color = torsoColor,
      topLeft = Offset(torsoLeft, torsoTop),
      size = Size(torsoW, torsoH),
      cornerRadius = CornerRadius(scaleUnit * 0.08f, scaleUnit * 0.08f),
    )
    // Waist orange stripe
    drawRect(
      color = TunicTrim,
      topLeft = Offset(torsoLeft, torsoTop + torsoH * 0.72f),
      size = Size(torsoW, torsoH * 0.20f),
    )
    drawRoundRect(
      color = OutlineEspresso,
      topLeft = Offset(torsoLeft, torsoTop),
      size = Size(torsoW, torsoH),
      cornerRadius = CornerRadius(scaleUnit * 0.08f, scaleUnit * 0.08f),
      style = Stroke(width = outline),
    )

    // Front arm & weapon
    val armAngle = when (hero.pose) {
      HeroPose.THROW -> -92f
      HeroPose.BLINK -> -86f
      HeroPose.SLASH -> -48f
      HeroPose.RUN -> -56f + sin(hero.runPhase) * 18f
      HeroPose.HURT -> -135f
      HeroPose.IDLE -> -52f + sin(worldTime * 3.8f) * 5f
    }
    val shoulder = Offset(scaleUnit * 0.08f, torsoTop + scaleUnit * 0.18f)
    drawLimb(
      start = shoulder,
      length = scaleUnit * 0.48f,
      angleDeg = armAngle,
      thickness = scaleUnit * 0.18f,
      fill = HeroSkin,
      outline = outline,
    )

    // Draw held practice sword when not in throw release frame
    if (hero.pose != HeroPose.THROW) {
      val handRad = Math.toRadians((armAngle + 90f).toDouble())
      val handX = shoulder.x + kotlin.math.cos(handRad).toFloat() * scaleUnit * 0.46f
      val handY = shoulder.y + kotlin.math.sin(handRad).toFloat() * scaleUnit * 0.46f
      val bladeAngle = if (hero.pose == HeroPose.SLASH) 22f else -42f
      withTransform({
        translate(left = handX, top = handY)
        rotate(degrees = bladeAngle, pivot = Offset.Zero)
      }) {
        val bladeLen = scaleUnit * 0.68f
        val bladeColor = if (hero.pose == HeroPose.SLASH) SwordCyanLight else CreamTunic
        val bladePath = Path().apply {
          moveTo(0f, -scaleUnit * 0.06f)
          lineTo(bladeLen, -scaleUnit * 0.05f)
          lineTo(bladeLen + scaleUnit * 0.12f, 0f)
          lineTo(bladeLen, scaleUnit * 0.05f)
          lineTo(0f, scaleUnit * 0.06f)
          close()
        }
        drawPath(path = bladePath, color = bladeColor)
        drawPath(path = bladePath, color = OutlineEspresso, style = Stroke(width = outline * 0.85f, join = StrokeJoin.Round))
      }
    }

    // Round smiling warrior head with dark hair cap & red headband
    val headCenter = Offset(0f, torsoTop - scaleUnit * 0.36f)
    val headRadius = scaleUnit * 0.38f
    drawCircle(color = HeroSkin, radius = headRadius, center = headCenter)

    // Dark hair cap covering top/back of head
    drawArc(
      color = HeroRedDark,
      startAngle = 180f,
      sweepAngle = 165f,
      useCenter = false,
      topLeft = Offset(headCenter.x - headRadius * 0.96f, headCenter.y - headRadius * 0.96f),
      size = Size(headRadius * 1.92f, headRadius * 1.92f),
      style = Stroke(width = scaleUnit * 0.24f, cap = StrokeCap.Round),
    )

    // Bright red headband
    drawLine(
      color = HeroRed,
      start = Offset(headCenter.x - headRadius * 0.92f, headCenter.y - headRadius * 0.28f),
      end = Offset(headCenter.x + headRadius * 0.92f, headCenter.y - headRadius * 0.28f),
      strokeWidth = scaleUnit * 0.18f,
      cap = StrokeCap.Butt,
    )
    drawLine(
      color = OutlineEspresso,
      start = Offset(headCenter.x - headRadius * 0.94f, headCenter.y - headRadius * 0.38f),
      end = Offset(headCenter.x + headRadius * 0.94f, headCenter.y - headRadius * 0.38f),
      strokeWidth = outline * 0.65f,
    )
    drawLine(
      color = OutlineEspresso,
      start = Offset(headCenter.x - headRadius * 0.94f, headCenter.y - headRadius * 0.18f),
      end = Offset(headCenter.x + headRadius * 0.94f, headCenter.y - headRadius * 0.18f),
      strokeWidth = outline * 0.65f,
    )

    // Head outline
    drawCircle(
      color = OutlineEspresso,
      radius = headRadius,
      center = headCenter,
      style = Stroke(width = outline),
    )

    // Two dot eyes & cheerful warrior smile
    drawCircle(color = OutlineEspresso, radius = scaleUnit * 0.055f, center = Offset(headCenter.x + scaleUnit * 0.04f, headCenter.y + scaleUnit * 0.03f))
    drawCircle(color = OutlineEspresso, radius = scaleUnit * 0.055f, center = Offset(headCenter.x + scaleUnit * 0.22f, headCenter.y + scaleUnit * 0.03f))
    drawArc(
      color = OutlineEspresso,
      startAngle = 15f,
      sweepAngle = 135f,
      useCenter = false,
      topLeft = Offset(headCenter.x + scaleUnit * 0.02f, headCenter.y + scaleUnit * 0.08f),
      size = Size(scaleUnit * 0.22f, scaleUnit * 0.15f),
      style = Stroke(width = outline * 0.7f, cap = StrokeCap.Round),
    )
  }

  // Three floating health/life dots right above the hero's head (matching screenshots!)
  drawHealthDots(hero = hero, centerX = cx, topY = baseY - scaleUnit * 2.52f, scaleUnit = scaleUnit)
}

private fun DrawScope.drawLimb(
  start: Offset,
  length: Float,
  angleDeg: Float,
  thickness: Float,
  fill: Color,
  outline: Float,
) {
  withTransform({
    translate(left = start.x, top = start.y)
    rotate(degrees = angleDeg, pivot = Offset.Zero)
  }) {
    drawRoundRect(
      color = fill,
      topLeft = Offset(-thickness * 0.5f, 0f),
      size = Size(thickness, length),
      cornerRadius = CornerRadius(thickness * 0.5f, thickness * 0.5f),
    )
    drawRoundRect(
      color = OutlineEspresso,
      topLeft = Offset(-thickness * 0.5f, 0f),
      size = Size(thickness, length),
      cornerRadius = CornerRadius(thickness * 0.5f, thickness * 0.5f),
      style = Stroke(width = outline * 0.8f),
    )
  }
}

private fun DrawScope.drawHealthDots(
  hero: HeroState,
  centerX: Float,
  topY: Float,
  scaleUnit: Float,
) {
  val dotR = scaleUnit * 0.13f
  val spacing = scaleUnit * 0.36f
  val startX = centerX - spacing * (hero.maxHp - 1) * 0.5f
  for (i in 0 until hero.maxHp) {
    val filled = i < hero.hp
    val center = Offset(startX + i * spacing, topY)
    drawCircle(
      color = if (filled) HeroRed else DotEmpty,
      radius = dotR,
      center = center,
    )
    drawCircle(
      color = OutlineEspresso,
      radius = dotR,
      center = center,
      style = Stroke(width = (scaleUnit * 0.055f).coerceAtLeast(2.8f)),
    )
  }
}

internal fun DrawScope.drawSwordProjectile(
  proj: SwordProjectile,
  groundY: Float,
  scaleUnit: Float,
) {
  val px = proj.x * size.width
  val py = groundY - scaleUnit * 0.96f
  val dir = if (proj.directionRight) 1f else -1f
  val outline = (scaleUnit * 0.055f).coerceAtLeast(2.8f)

  withTransform({
    translate(left = px, top = py)
    scale(scaleX = dir, scaleY = 1f, pivot = Offset.Zero)
  }) {
    // Soft cyan aura oval around the flying sword
    drawOval(
      color = SwordGlow,
      topLeft = Offset(-scaleUnit * 1.4f, -scaleUnit * 0.42f),
      size = Size(scaleUnit * 2.6f, scaleUnit * 0.84f),
    )

    // Bright shot-like laser speed streaks behind sword
    drawLine(
      color = SwordCyan.copy(alpha = 0.72f),
      start = Offset(-scaleUnit * 2.8f, 0f),
      end = Offset(-scaleUnit * 0.68f, 0f),
      strokeWidth = (scaleUnit * 0.16f).coerceAtLeast(6f),
      cap = StrokeCap.Round,
    )
    drawLine(
      color = SwordCyanLight.copy(alpha = 0.92f),
      start = Offset(-scaleUnit * 2.1f, -scaleUnit * 0.08f),
      end = Offset(-scaleUnit * 0.70f, -scaleUnit * 0.08f),
      strokeWidth = 3.5f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = SwordCyanLight.copy(alpha = 0.65f),
      start = Offset(-scaleUnit * 1.85f, scaleUnit * 0.09f),
      end = Offset(-scaleUnit * 0.70f, scaleUnit * 0.09f),
      strokeWidth = 3f,
      cap = StrokeCap.Round,
    )

    // Handle & pommel
    drawRoundRect(
      color = SwordGold,
      topLeft = Offset(-scaleUnit * 0.74f, -scaleUnit * 0.06f),
      size = Size(scaleUnit * 0.28f, scaleUnit * 0.12f),
      cornerRadius = CornerRadius(4f, 4f),
    )
    drawRoundRect(
      color = OutlineEspresso,
      topLeft = Offset(-scaleUnit * 0.74f, -scaleUnit * 0.06f),
      size = Size(scaleUnit * 0.28f, scaleUnit * 0.12f),
      cornerRadius = CornerRadius(4f, 4f),
      style = Stroke(width = outline * 0.75f),
    )

    // Crossguard
    drawRoundRect(
      color = SwordGold,
      topLeft = Offset(-scaleUnit * 0.48f, -scaleUnit * 0.20f),
      size = Size(scaleUnit * 0.12f, scaleUnit * 0.40f),
      cornerRadius = CornerRadius(4f, 4f),
    )
    drawRoundRect(
      color = OutlineEspresso,
      topLeft = Offset(-scaleUnit * 0.48f, -scaleUnit * 0.20f),
      size = Size(scaleUnit * 0.12f, scaleUnit * 0.40f),
      cornerRadius = CornerRadius(4f, 4f),
      style = Stroke(width = outline * 0.75f),
    )

    // Glowing cyan energy blade
    val blade = Path().apply {
      moveTo(-scaleUnit * 0.36f, -scaleUnit * 0.10f)
      lineTo(scaleUnit * 0.62f, -scaleUnit * 0.08f)
      lineTo(scaleUnit * 0.94f, 0f)
      lineTo(scaleUnit * 0.62f, scaleUnit * 0.08f)
      lineTo(-scaleUnit * 0.36f, scaleUnit * 0.10f)
      close()
    }
    drawPath(path = blade, color = SwordCyan)
    // Bright inner core highlight
    drawLine(
      color = SwordCyanLight,
      start = Offset(-scaleUnit * 0.30f, 0f),
      end = Offset(scaleUnit * 0.76f, 0f),
      strokeWidth = (scaleUnit * 0.06f).coerceAtLeast(3f),
      cap = StrokeCap.Round,
    )
    drawPath(
      path = blade,
      color = OutlineEspresso,
      style = Stroke(width = outline * 0.85f, join = StrokeJoin.Round),
    )
  }
}
