package com.example.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.game.BlinkTrail
import com.example.game.Enemy
import com.example.game.EnemyType
import com.example.game.FloatingHorn
import com.example.game.FloatingText
import com.example.game.LightSplash
import com.example.game.Particle
import com.example.game.ParticleShape
import com.example.game.SlashArc
import com.example.game.SpinningSword
import com.example.game.TargetMarker
import kotlin.math.cos
import com.example.ui.theme.ComboAmber
import com.example.ui.theme.CreamTunic
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.HeroPants
import com.example.ui.theme.HeroRed
import com.example.ui.theme.HeroSkin
import com.example.ui.theme.HornCream
import com.example.ui.theme.MonsterBig
import com.example.ui.theme.MonsterBody
import com.example.ui.theme.MonsterEyeGold
import com.example.ui.theme.MonsterEyeWhite
import com.example.ui.theme.MonsterMouthGold
import com.example.ui.theme.MonsterRedDevil
import com.example.ui.theme.MonsterRedDevilDark
import com.example.ui.theme.MonsterRedDevilGlow
import com.example.ui.theme.MonsterShade
import com.example.ui.theme.MonsterTiny
import com.example.ui.theme.OutlineEspresso
import com.example.ui.theme.SwordCyan
import com.example.ui.theme.SwordCyanLight
import com.example.ui.theme.SwordGold
import kotlin.math.sin

internal fun DrawScope.drawEnemy(
  enemy: Enemy,
  groundY: Float,
  worldTime: Float,
) {
  val cx = enemy.x * size.width
  val radius = enemy.type.radiusNorm * size.width.coerceAtMost(size.height * 0.72f) * 1.15f
  val bobPx = enemy.bobOffset * size.height
  val feetY = groundY - bobPx
  val isDevil = enemy.type == EnemyType.RED_DEVIL || enemy.type == EnemyType.BOSS_DEVIL
  val dir = if (enemy.facingRight) 1f else -1f
  val outline = (radius * 0.085f).coerceAtLeast(3.2f)

  // Ground contact shadow (shrinks softly as devil hovers/tiny hops)
  val shadowScale = (1f - enemy.bobOffset * 8f).coerceIn(0.55f, 1f)
  drawOval(
    color = OutlineEspresso.copy(alpha = 0.28f * shadowScale),
    topLeft = Offset(cx - radius * 0.92f * shadowScale, groundY - radius * 0.16f),
    size = Size(radius * 1.84f * shadowScale, radius * 0.30f),
  )

  val bodyColor = when {
    enemy.hitFlash > 0.35f -> Color.White
    enemy.type == EnemyType.TINY -> MonsterTiny
    enemy.type == EnemyType.BIG -> MonsterBig
    enemy.type == EnemyType.RED_DEVIL -> MonsterRedDevil
    enemy.type == EnemyType.BOSS_DEVIL -> MonsterRedDevil
    else -> MonsterBody
  }
  val shadeColor = when (enemy.type) {
    EnemyType.RED_DEVIL, EnemyType.BOSS_DEVIL -> MonsterRedDevilDark
    else -> MonsterShade
  }

  val stretchX = 1f + enemy.squash * 0.35f
  val stretchY = 1f - enemy.squash * 0.25f

  withTransform({
    translate(left = cx, top = feetY - radius * 1.05f)
    scale(scaleX = dir * stretchX, scaleY = stretchY, pivot = Offset.Zero)
  }) {
    // Fiery aura behind Red Devil and Boss Devil
    if (isDevil) {
      val pulse = 1f + sin(worldTime * 8f + enemy.id) * 0.08f
      drawCircle(
        color = MonsterRedDevilGlow,
        radius = radius * (if (enemy.type == EnemyType.BOSS_DEVIL) 1.52f else 1.34f) * pulse,
        center = Offset.Zero,
      )

      // Curling arrow-tipped devil tail behind body
      val tailWag = sin(worldTime * 7f + enemy.id) * radius * 0.22f
      val tailPath = Path().apply {
        moveTo(-radius * 0.80f, radius * 0.25f)
        cubicTo(
          -radius * 1.48f, radius * 0.30f + tailWag,
          -radius * 1.56f, -radius * 0.35f - tailWag * 0.5f,
          -radius * 1.24f, -radius * 0.65f + tailWag * 0.5f,
        )
      }
      drawPath(path = tailPath, color = OutlineEspresso, style = Stroke(width = outline * 2.1f, cap = StrokeCap.Round))
      drawPath(path = tailPath, color = bodyColor, style = Stroke(width = outline * 1.15f, cap = StrokeCap.Round))
      // Spade arrowhead tip
      val tipX = -radius * 1.24f
      val tipY = -radius * 0.65f + tailWag * 0.5f
      val spade = Path().apply {
        moveTo(tipX, tipY - radius * 0.24f)
        lineTo(tipX + radius * 0.18f, tipY + radius * 0.08f)
        lineTo(tipX - radius * 0.18f, tipY + radius * 0.08f)
        close()
      }
      drawPath(path = spade, color = bodyColor)
      drawPath(path = spade, color = OutlineEspresso, style = Stroke(width = outline * 0.7f, join = StrokeJoin.Round))

      // Flapping bat wings!
      val wingFlap = sin(worldTime * 12f + enemy.id) * 18f
      drawDevilWing(radius = radius, side = -1f, angleDeg = -wingFlap - 12f, color = shadeColor, outline = outline)
      drawDevilWing(radius = radius, side = 1f, angleDeg = wingFlap + 12f, color = shadeColor, outline = outline)
    }

    // Stubby dark rounded feet (waddle back & forth)
    val footStride = sin(enemy.walkPhase) * radius * 0.22f
    drawOval(
      color = shadeColor,
      topLeft = Offset(-radius * 0.68f + footStride, radius * 0.68f),
      size = Size(radius * 0.64f, radius * 0.36f),
    )
    drawOval(
      color = OutlineEspresso,
      topLeft = Offset(-radius * 0.68f + footStride, radius * 0.68f),
      size = Size(radius * 0.64f, radius * 0.36f),
      style = Stroke(width = outline),
    )
    drawOval(
      color = shadeColor,
      topLeft = Offset(radius * 0.04f - footStride, radius * 0.68f),
      size = Size(radius * 0.64f, radius * 0.36f),
    )
    drawOval(
      color = OutlineEspresso,
      topLeft = Offset(radius * 0.04f - footStride, radius * 0.68f),
      size = Size(radius * 0.64f, radius * 0.36f),
      style = Stroke(width = outline),
    )

    // Horns (curved devil horns for Red Devil/Boss, sharp cream triangular horns for Brown Monsters!)
    if (isDevil) {
      drawCurvedHorn(radius = radius, side = -1f, fill = HornCream, outline = outline)
      drawCurvedHorn(radius = radius, side = 1f, fill = HornCream, outline = outline)
    } else {
      val hornH = if (enemy.type == EnemyType.BIG) radius * 0.92f else radius * 0.72f
      drawTriHorn(baseCenterX = -radius * 0.48f, baseY = -radius * 0.56f, halfW = radius * 0.26f, height = hornH, tilt = -14f, outline = outline)
      drawTriHorn(baseCenterX = radius * 0.48f, baseY = -radius * 0.56f, halfW = radius * 0.26f, height = hornH, tilt = 14f, outline = outline)
    }

    // Golden crown on Mega Red Devil Boss!
    if (enemy.type == EnemyType.BOSS_DEVIL) {
      val crownPath = Path().apply {
        moveTo(-radius * 0.36f, -radius * 0.88f)
        lineTo(-radius * 0.28f, -radius * 1.24f)
        lineTo(-radius * 0.10f, -radius * 1.02f)
        lineTo(0f, -radius * 1.32f)
        lineTo(radius * 0.10f, -radius * 1.02f)
        lineTo(radius * 0.28f, -radius * 1.24f)
        lineTo(radius * 0.36f, -radius * 0.88f)
        close()
      }
      drawPath(path = crownPath, color = SwordGold)
      drawPath(path = crownPath, color = OutlineEspresso, style = Stroke(width = outline * 0.75f, join = StrokeJoin.Round))
    }

    // Main round spiky monster body
    drawCircle(color = bodyColor, radius = radius, center = Offset.Zero)
    // Lower inner crescent shading
    drawArc(
      color = shadeColor.copy(alpha = 0.5f),
      startAngle = 20f,
      sweepAngle = 140f,
      useCenter = false,
      topLeft = Offset(-radius * 0.86f, -radius * 0.86f),
      size = Size(radius * 1.72f, radius * 1.72f),
      style = Stroke(width = radius * 0.24f, cap = StrokeCap.Round),
    )
    // Thick espresso outline
    drawCircle(color = OutlineEspresso, radius = radius, center = Offset.Zero, style = Stroke(width = outline))

    // Expressive angry eyes (bright white for classic brown monsters, fiery golden-yellow for Red Devil!)
    val eyeFill = if (isDevil) MonsterEyeGold else MonsterEyeWhite
    val eyeR = radius * 0.26f
    val eyeOffsetX = radius * 0.30f
    val eyeY = -radius * 0.08f
    drawCircle(color = eyeFill, radius = eyeR, center = Offset(-eyeOffsetX + radius * 0.14f, eyeY))
    drawCircle(color = eyeFill, radius = eyeR, center = Offset(eyeOffsetX + radius * 0.14f, eyeY))
    drawCircle(color = OutlineEspresso, radius = eyeR, center = Offset(-eyeOffsetX + radius * 0.14f, eyeY), style = Stroke(width = outline * 0.75f))
    drawCircle(color = OutlineEspresso, radius = eyeR, center = Offset(eyeOffsetX + radius * 0.14f, eyeY), style = Stroke(width = outline * 0.75f))

    // Angry slanted pupils
    val pupilR = radius * 0.10f
    drawCircle(color = OutlineEspresso, radius = pupilR, center = Offset(-eyeOffsetX + radius * 0.20f, eyeY + radius * 0.02f))
    drawCircle(color = OutlineEspresso, radius = pupilR, center = Offset(eyeOffsetX + radius * 0.20f, eyeY + radius * 0.02f))

    // Fierce furrowed eyebrows
    drawLine(
      color = OutlineEspresso,
      start = Offset(-eyeOffsetX - radius * 0.14f + radius * 0.14f, eyeY - radius * 0.34f),
      end = Offset(-eyeOffsetX + radius * 0.24f + radius * 0.14f, eyeY - radius * 0.14f),
      strokeWidth = outline * 1.15f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = OutlineEspresso,
      start = Offset(eyeOffsetX + radius * 0.24f + radius * 0.14f, eyeY - radius * 0.34f),
      end = Offset(eyeOffsetX - radius * 0.14f + radius * 0.14f, eyeY - radius * 0.14f),
      strokeWidth = outline * 1.15f,
      cap = StrokeCap.Round,
    )

    // Wide jagged zig-zag mouth (exact screenshot vibe!)
    val mouthColor = if (isDevil) HornCream else MonsterMouthGold
    val mouthY = radius * 0.44f
    val mouthPath = Path().apply {
      moveTo(-radius * 0.36f + radius * 0.10f, mouthY)
      lineTo(-radius * 0.18f + radius * 0.10f, mouthY - radius * 0.15f)
      lineTo(0f + radius * 0.10f, mouthY + radius * 0.06f)
      lineTo(radius * 0.18f + radius * 0.10f, mouthY - radius * 0.15f)
      lineTo(radius * 0.36f + radius * 0.10f, mouthY)
    }
    drawPath(
      path = mouthPath,
      color = OutlineEspresso,
      style = Stroke(width = outline * 1.35f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
      path = mouthPath,
      color = mouthColor,
      style = Stroke(width = outline * 0.62f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
  }

  // Crisp HP bar above multi-hit enemies (Big, Red Devil once hit, Boss always)
  if (enemy.maxHp > 1 && (enemy.type == EnemyType.BOSS_DEVIL || enemy.hp < enemy.maxHp)) {
    val barW = radius * (if (enemy.type == EnemyType.BOSS_DEVIL) 2.2f else 1.5f)
    val barH = (radius * 0.20f).coerceAtLeast(8f)
    val barTop = feetY - radius * (if (enemy.type == EnemyType.BOSS_DEVIL) 2.75f else 2.55f)
    drawRoundRect(
      color = OutlineEspresso,
      topLeft = Offset(cx - barW * 0.5f - 2f, barTop - 2f),
      size = Size(barW + 4f, barH + 4f),
      cornerRadius = CornerRadius(barH, barH),
    )
    drawRoundRect(
      color = HeroRed,
      topLeft = Offset(cx - barW * 0.5f, barTop),
      size = Size(barW * (enemy.hp.toFloat() / enemy.maxHp.toFloat()), barH),
      cornerRadius = CornerRadius(barH, barH),
    )
  }
}

private fun DrawScope.drawTriHorn(
  baseCenterX: Float,
  baseY: Float,
  halfW: Float,
  height: Float,
  tilt: Float,
  outline: Float,
) {
  withTransform({
    translate(left = baseCenterX, top = baseY)
    rotate(degrees = tilt, pivot = Offset.Zero)
  }) {
    val p = Path().apply {
      moveTo(-halfW, 0f)
      lineTo(0f, -height)
      lineTo(halfW, 0f)
      close()
    }
    drawPath(path = p, color = HornCream)
    drawPath(path = p, color = OutlineEspresso, style = Stroke(width = outline, join = StrokeJoin.Round))
  }
}

private fun DrawScope.drawCurvedHorn(
  radius: Float,
  side: Float,
  fill: Color,
  outline: Float,
) {
  val path = Path().apply {
    moveTo(side * radius * 0.26f, -radius * 0.72f)
    quadraticTo(
      side * radius * 0.92f, -radius * 0.88f,
      side * radius * 0.96f, -radius * 1.48f,
    )
    quadraticTo(
      side * radius * 0.54f, -radius * 1.12f,
      side * radius * 0.58f, -radius * 0.60f,
    )
    close()
  }
  drawPath(path = path, color = fill)
  drawPath(path = path, color = OutlineEspresso, style = Stroke(width = outline * 0.9f, join = StrokeJoin.Round))
}

private fun DrawScope.drawDevilWing(
  radius: Float,
  side: Float,
  angleDeg: Float,
  color: Color,
  outline: Float,
) {
  withTransform({
    translate(left = side * radius * 0.72f, top = -radius * 0.14f)
    rotate(degrees = angleDeg, pivot = Offset.Zero)
  }) {
    val wing = Path().apply {
      moveTo(0f, 0f)
      lineTo(side * radius * 0.88f, -radius * 0.68f)
      lineTo(side * radius * 0.72f, -radius * 0.12f)
      lineTo(side * radius * 0.54f, -radius * 0.26f)
      lineTo(side * radius * 0.36f, radius * 0.22f)
      close()
    }
    drawPath(path = wing, color = color)
    drawPath(path = wing, color = OutlineEspresso, style = Stroke(width = outline * 0.85f, join = StrokeJoin.Round))
  }
}

internal fun DrawScope.drawTargetMarkers(
  markers: List<TargetMarker>,
  groundY: Float,
  scaleUnit: Float,
) {
  markers.forEach { marker ->
    val progress = (marker.age / marker.maxAge).coerceIn(0f, 1f)
    val alpha = 1f - progress
    val cx = marker.x * size.width
    val cy = groundY - scaleUnit * (if (marker.isEnemyLock) 0.96f else 0.72f)
    val r = scaleUnit * (0.95f + progress * 0.25f)
    drawCircle(
      color = SwordCyan.copy(alpha = alpha * 0.92f),
      radius = r,
      center = Offset(cx, cy),
      style = Stroke(
        width = (scaleUnit * 0.09f).coerceAtLeast(4f),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), phase = progress * 40f),
      ),
    )
  }
}

internal fun DrawScope.drawSlashArcs(
  arcs: List<SlashArc>,
  groundY: Float,
  scaleUnit: Float,
) {
  arcs.forEach { arc ->
    val p = (arc.age / arc.maxAge).coerceIn(0f, 1f)
    val alpha = (1f - p).coerceIn(0f, 1f)
    val cx = arc.x * size.width
    val cy = groundY - scaleUnit * 0.92f
    val r = scaleUnit * (1.05f + p * 0.32f)
    drawArc(
      color = SwordCyanLight.copy(alpha = alpha),
      startAngle = if (arc.facingRight) -65f else 115f,
      sweepAngle = 130f,
      useCenter = false,
      topLeft = Offset(cx - r, cy - r),
      size = Size(r * 2f, r * 2f),
      style = Stroke(width = scaleUnit * 0.22f * (1f - p * 0.55f), cap = StrokeCap.Round),
    )
  }
}

internal fun DrawScope.drawFloatingHorns(
  horns: List<FloatingHorn>,
  groundY: Float,
  scaleUnit: Float,
) {
  horns.forEach { fh ->
    val hx = fh.x * size.width
    val hy = groundY - fh.y * size.height * 0.85f
    val hornSize = scaleUnit * 0.38f
    withTransform({
      translate(left = hx, top = hy)
      rotate(degrees = fh.rotation, pivot = Offset.Zero)
    }) {
      val path = Path().apply {
        moveTo(-hornSize * 0.45f, hornSize * 0.45f)
        lineTo(0f, -hornSize * 0.65f)
        lineTo(hornSize * 0.45f, hornSize * 0.45f)
        close()
      }
      drawPath(path = path, color = HornCream)
      drawPath(path = path, color = OutlineEspresso, style = Stroke(width = 3.5f, join = StrokeJoin.Round))
    }
  }
}

internal fun DrawScope.drawParticles(
  particles: List<Particle>,
  groundY: Float,
) {
  particles.forEach { p ->
    val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
    val px = p.x * size.width
    val py = groundY - p.y * size.height * 0.85f
    val color = Color(p.colorArgb.toInt()).copy(alpha = alpha)

    when (p.shape) {
      ParticleShape.CIRCLE -> {
        drawCircle(
          color = color,
          radius = p.size * (0.45f + alpha * 0.6f),
          center = Offset(px, py),
        )
      }
      ParticleShape.TRIANGLE_SHARD -> {
        val s = p.size * (0.7f + alpha * 0.35f)
        withTransform({
          translate(left = px, top = py)
          rotate(degrees = p.rotation, pivot = Offset.Zero)
        }) {
          val tri = Path().apply {
            moveTo(0f, -s)
            lineTo(s * 0.78f, s * 0.68f)
            lineTo(-s * 0.78f, s * 0.68f)
            close()
          }
          drawPath(path = tri, color = color)
          drawPath(path = tri, color = OutlineEspresso.copy(alpha = alpha), style = Stroke(width = 2.6f, join = StrokeJoin.Round))
        }
      }
      ParticleShape.STAR_4PT -> {
        val r = p.size * (0.65f + alpha * 0.55f)
        val inner = r * 0.30f
        withTransform({
          translate(left = px, top = py)
          rotate(degrees = p.rotation, pivot = Offset.Zero)
        }) {
          val star = Path().apply {
            moveTo(0f, -r)
            lineTo(inner, -inner)
            lineTo(r, 0f)
            lineTo(inner, inner)
            lineTo(0f, r)
            lineTo(-inner, inner)
            lineTo(-r, 0f)
            lineTo(-inner, -inner)
            close()
          }
          drawPath(path = star, color = color)
        }
      }
    }
  }
}

internal fun DrawScope.drawFloatingTexts(
  texts: List<FloatingText>,
  textMeasurer: TextMeasurer,
  groundY: Float,
) {
  texts.forEach { item ->
    val p = (item.age / item.maxAge).coerceIn(0f, 1f)
    val alpha = (1f - p * p).coerceIn(0f, 1f)
    val tx = item.x * size.width
    val ty = groundY - item.y * size.height * 0.72f
    val color = when {
      item.isHealing -> HeroRed
      item.isCallout -> HornCream
      item.isCombo -> ComboAmber
      else -> HornCream
    }
    val fontSize = when {
      item.isCallout -> 28.sp
      item.isCombo -> 22.sp
      else -> 18.sp
    }
    val style = TextStyle(
      fontFamily = FredokaFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = fontSize,
      color = color.copy(alpha = alpha),
    )
    val outlineStyle = style.copy(
      color = OutlineEspresso.copy(alpha = alpha),
      drawStyle = Stroke(width = if (item.isCallout) 9f else 6f, join = StrokeJoin.Round),
    )
    val measuredOutline = textMeasurer.measure(item.text, outlineStyle)
    val measuredFill = textMeasurer.measure(item.text, style)
    val topLeft = Offset(tx - measuredFill.size.width * 0.5f, ty - measuredFill.size.height * 0.5f)
    drawText(textLayoutResult = measuredOutline, topLeft = topLeft)
    drawText(textLayoutResult = measuredFill, topLeft = topLeft)
  }
}

internal fun DrawScope.drawLightSplashes(
  splashes: List<LightSplash>,
  groundY: Float,
  scaleUnit: Float,
) {
  splashes.forEach { splash ->
    val p = (splash.age / splash.maxAge).coerceIn(0f, 1f)
    val alpha = (1f - p).coerceIn(0f, 1f)
    val cx = splash.x * size.width
    val cy = groundY - scaleUnit * splash.yHeightScale
    val baseR = scaleUnit * if (splash.isImpact) 1.55f else 1.15f
    val ringR = baseR * (0.35f + p * 1.15f)
    val dir = if (splash.directionRight) 1f else -1f

    // Soft bright outer halo glow
    drawCircle(
      color = SwordCyan.copy(alpha = alpha * 0.42f),
      radius = ringR * 1.08f,
      center = Offset(cx, cy),
    )

    // Crisp expanding shockwave ring
    drawCircle(
      color = SwordCyanLight.copy(alpha = alpha * 0.92f),
      radius = ringR,
      center = Offset(cx, cy),
      style = Stroke(width = (scaleUnit * 0.16f * (1f - p * 0.65f)).coerceAtLeast(2.5f)),
    )

    // Radiating light splash starburst spikes!
    val rayCount = if (splash.isImpact) 8 else 6
    val outerLen = baseR * (0.85f + p * 0.72f)
    val innerLen = baseR * (0.20f + p * 0.45f)
    for (i in 0 until rayCount) {
      val angle = if (splash.isImpact) {
        Math.toRadians((i * (360.0 / rayCount) + p * 18.0))
      } else {
        // Directional muzzle splash fanning forward like shooting energy!
        val spreadDeg = -65.0 + i * (130.0 / (rayCount - 1))
        val baseDeg = if (splash.directionRight) 0.0 else 180.0
        Math.toRadians(baseDeg + spreadDeg)
      }
      val start = Offset(
        cx + cos(angle).toFloat() * innerLen,
        cy + sin(angle).toFloat() * innerLen,
      )
      val end = Offset(
        cx + cos(angle).toFloat() * outerLen,
        cy + sin(angle).toFloat() * outerLen,
      )
      drawLine(
        color = Color.White.copy(alpha = alpha),
        start = start,
        end = end,
        strokeWidth = (scaleUnit * 0.11f * (1f - p * 0.55f)).coerceAtLeast(2.2f),
        cap = StrokeCap.Round,
      )
    }

    // Center white flash flare on launch/impact
    if (p < 0.55f) {
      val flashAlpha = (1f - p / 0.55f)
      drawCircle(
        color = Color.White.copy(alpha = flashAlpha * 0.95f),
        radius = baseR * 0.34f * flashAlpha,
        center = Offset(cx + dir * scaleUnit * 0.05f, cy),
      )
    }
  }
}

internal fun DrawScope.drawBlinkTrails(
  trails: List<BlinkTrail>,
  groundY: Float,
  scaleUnit: Float,
) {
  trails.forEach { trail ->
    val p = (trail.age / trail.maxAge).coerceIn(0f, 1f)
    val alpha = (1f - p).coerceIn(0f, 1f)
    val startX = trail.fromX * size.width
    val endX = trail.toX * size.width
    val beamY = groundY - scaleUnit * 1.02f
    val dir = if (trail.directionRight) 1f else -1f

    // 1. Translucent Hero Silhouette Ghost standing at departure point (exact video 00:06 & 00:10 look!)
    val ghostAlpha = alpha * 0.48f
    withTransform({
      translate(left = startX, top = groundY)
      scale(scaleX = dir, scaleY = 1f, pivot = Offset.Zero)
    }) {
      // Scarf ghost
      val scarf = Path().apply {
        moveTo(-scaleUnit * 0.14f, -scaleUnit * 1.18f)
        lineTo(-scaleUnit * 0.85f, -scaleUnit * 1.24f)
        lineTo(-scaleUnit * 0.64f, -scaleUnit * 1.05f)
        lineTo(-scaleUnit * 0.92f, -scaleUnit * 0.92f)
        lineTo(-scaleUnit * 0.14f, -scaleUnit * 0.96f)
        close()
      }
      drawPath(path = scarf, color = HeroRed.copy(alpha = ghostAlpha))
      // Legs ghost
      drawRoundRect(
        color = HeroPants.copy(alpha = ghostAlpha),
        topLeft = Offset(-scaleUnit * 0.24f, -scaleUnit * 0.56f),
        size = Size(scaleUnit * 0.20f, scaleUnit * 0.56f),
        cornerRadius = CornerRadius(8f, 8f),
      )
      drawRoundRect(
        color = HeroPants.copy(alpha = ghostAlpha),
        topLeft = Offset(scaleUnit * 0.04f, -scaleUnit * 0.56f),
        size = Size(scaleUnit * 0.20f, scaleUnit * 0.56f),
        cornerRadius = CornerRadius(8f, 8f),
      )
      // Torso ghost
      drawRoundRect(
        color = CreamTunic.copy(alpha = ghostAlpha),
        topLeft = Offset(-scaleUnit * 0.28f, -scaleUnit * 1.22f),
        size = Size(scaleUnit * 0.56f, scaleUnit * 0.68f),
        cornerRadius = CornerRadius(8f, 8f),
      )
      // Outstretched shooting arm ghost
      drawRoundRect(
        color = HeroSkin.copy(alpha = ghostAlpha),
        topLeft = Offset(scaleUnit * 0.08f, -scaleUnit * 1.10f),
        size = Size(scaleUnit * 0.52f, scaleUnit * 0.16f),
        cornerRadius = CornerRadius(8f, 8f),
      )
      // Head & headband ghost
      drawCircle(color = HeroSkin.copy(alpha = ghostAlpha), radius = scaleUnit * 0.36f, center = Offset(0f, -scaleUnit * 1.56f))
      drawLine(
        color = HeroRed.copy(alpha = ghostAlpha),
        start = Offset(-scaleUnit * 0.34f, -scaleUnit * 1.66f),
        end = Offset(scaleUnit * 0.34f, -scaleUnit * 1.66f),
        strokeWidth = scaleUnit * 0.16f,
      )
    }

    // 2. Bright golden-white sphere flare right at the ghost's outstretched hand!
    val handX = startX + dir * scaleUnit * 0.52f
    drawCircle(
      color = ComboAmber.copy(alpha = alpha * 0.65f),
      radius = scaleUnit * 0.42f * (0.7f + p * 0.4f),
      center = Offset(handX, beamY),
    )
    drawCircle(
      color = Color.White.copy(alpha = alpha * 0.92f),
      radius = scaleUnit * 0.20f,
      center = Offset(handX, beamY),
    )

    // 3. Blazing horizontal cyan-white light tunnel beam connecting ghost straight to hero!
    drawLine(
      color = SwordCyan.copy(alpha = alpha * 0.55f),
      start = Offset(handX, beamY),
      end = Offset(endX, beamY),
      strokeWidth = (scaleUnit * 0.62f * (1f - p * 0.45f)).coerceAtLeast(8f),
      cap = StrokeCap.Round,
    )
    drawLine(
      color = SwordCyanLight.copy(alpha = alpha * 0.85f),
      start = Offset(handX, beamY),
      end = Offset(endX, beamY),
      strokeWidth = (scaleUnit * 0.32f * (1f - p * 0.5f)).coerceAtLeast(4f),
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color.White.copy(alpha = alpha * 0.95f),
      start = Offset(handX, beamY),
      end = Offset(endX, beamY),
      strokeWidth = (scaleUnit * 0.13f * (1f - p * 0.6f)).coerceAtLeast(2.5f),
      cap = StrokeCap.Round,
    )

    // 4. Double concentric expanding shockwave rings at arrival point (cyan outer + amber-gold inner!)
    val outerRingR = scaleUnit * (0.85f + p * 1.45f)
    val innerRingR = scaleUnit * (0.62f + p * 0.95f)
    drawCircle(
      color = SwordCyan.copy(alpha = alpha * 0.92f),
      radius = outerRingR,
      center = Offset(endX, beamY),
      style = Stroke(width = (scaleUnit * 0.12f * (1f - p * 0.55f)).coerceAtLeast(3f)),
    )
    drawCircle(
      color = ComboAmber.copy(alpha = alpha * 0.85f),
      radius = innerRingR,
      center = Offset(endX, beamY),
      style = Stroke(width = (scaleUnit * 0.10f * (1f - p * 0.55f)).coerceAtLeast(2.5f)),
    )
  }
}

internal fun DrawScope.drawSpinningSwords(
  swords: List<SpinningSword>,
  groundY: Float,
  scaleUnit: Float,
) {
  swords.forEach { s ->
    val p = (s.age / s.maxAge).coerceIn(0f, 1f)
    val alpha = (1f - p * p).coerceIn(0f, 1f)
    val sx = s.x * size.width
    val sy = groundY - s.y * size.height * 0.85f
    val outline = (scaleUnit * 0.048f).coerceAtLeast(2.4f)

    withTransform({
      translate(left = sx, top = sy)
      rotate(degrees = s.rotation, pivot = Offset.Zero)
    }) {
      // Hilt
      drawRoundRect(
        color = SwordGold.copy(alpha = alpha),
        topLeft = Offset(-scaleUnit * 0.52f, -scaleUnit * 0.06f),
        size = Size(scaleUnit * 0.22f, scaleUnit * 0.12f),
        cornerRadius = CornerRadius(3f, 3f),
      )
      drawRoundRect(
        color = SwordGold.copy(alpha = alpha),
        topLeft = Offset(-scaleUnit * 0.32f, -scaleUnit * 0.18f),
        size = Size(scaleUnit * 0.10f, scaleUnit * 0.36f),
        cornerRadius = CornerRadius(3f, 3f),
      )
      // Cyan blade
      val blade = Path().apply {
        moveTo(-scaleUnit * 0.22f, -scaleUnit * 0.08f)
        lineTo(scaleUnit * 0.52f, -scaleUnit * 0.06f)
        lineTo(scaleUnit * 0.78f, 0f)
        lineTo(scaleUnit * 0.52f, scaleUnit * 0.06f)
        lineTo(-scaleUnit * 0.22f, scaleUnit * 0.08f)
        close()
      }
      drawPath(path = blade, color = SwordCyan.copy(alpha = alpha))
      drawPath(path = blade, color = OutlineEspresso.copy(alpha = alpha), style = Stroke(width = outline, join = StrokeJoin.Round))
    }
  }
}
