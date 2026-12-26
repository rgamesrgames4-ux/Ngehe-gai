package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameHudState
import com.example.game.GamePhase
import com.example.ui.theme.ComboAmber
import com.example.ui.theme.CreamText
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GroundDeep
import com.example.ui.theme.GroundTop
import com.example.ui.theme.HeroRed
import com.example.ui.theme.HornCream
import com.example.ui.theme.OutlineEspresso
import com.example.ui.theme.ProgressBarFill
import com.example.ui.theme.ProgressBarTrack
import com.example.ui.theme.SwordCyan
import com.example.ui.theme.ToriiRed

@Composable
fun OutlinedGameText(
  text: String,
  fontSize: TextUnit,
  fillColor: Color,
  outlineColor: Color = OutlineEspresso,
  strokeWidthPx: Float = 10f,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Text(
      text = text,
      style = TextStyle(
        fontFamily = FredokaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        color = outlineColor,
        drawStyle = Stroke(width = strokeWidthPx, join = StrokeJoin.Round),
      ),
      textAlign = TextAlign.Center,
    )
    Text(
      text = text,
      style = TextStyle(
        fontFamily = FredokaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        color = fillColor,
      ),
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
fun PlayingHudOverlay(
  hud: GameHudState,
  onPause: () -> Unit,
  onToggleSound: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val infinite = rememberInfiniteTransition(label = "hud_pulse")
  val comboScale by infinite.animateFloat(
    initialValue = 1f,
    targetValue = 1.12f,
    animationSpec = infiniteRepeatable(animation = tween(360), repeatMode = RepeatMode.Reverse),
    label = "combo_scale",
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Top-left utility controls (minimum 48.dp touch targets!)
    Row(
      modifier = Modifier
        .align(Alignment.TopStart)
        .padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      IconButton(
        onClick = onPause,
        modifier = Modifier.testTag("pause_button"),
        colors = IconButtonDefaults.iconButtonColors(
          containerColor = OutlineEspresso.copy(alpha = 0.28f),
          contentColor = CreamText,
        ),
      ) {
        Icon(
          imageVector = Icons.Filled.Pause,
          contentDescription = stringResource(R.string.cd_pause),
          modifier = Modifier.size(22.dp),
        )
      }
      IconButton(
        onClick = onToggleSound,
        modifier = Modifier.testTag("sound_toggle_button"),
        colors = IconButtonDefaults.iconButtonColors(
          containerColor = OutlineEspresso.copy(alpha = 0.28f),
          contentColor = CreamText,
        ),
      ) {
        Icon(
          imageVector = if (hud.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
          contentDescription = stringResource(if (hud.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off),
          modifier = Modifier.size(22.dp),
        )
      }
    }

    // Center Top Score + Progress Bar + Best + Combo (matching screenshots!)
    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 12.dp)
        .fillMaxWidth()
        .padding(horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      OutlinedGameText(
        text = hud.score.toString(),
        fontSize = 52.sp,
        fillColor = CreamText,
        strokeWidthPx = 14f,
      )

      Spacer(modifier = Modifier.height(2.dp))

      StageProgressBar(
        progress = hud.stageProgress,
        isBossActive = hud.isBossActive,
        modifier = Modifier
          .fillMaxWidth(0.70f)
          .widthIn(max = 320.dp)
          .height(28.dp),
      )

      Spacer(modifier = Modifier.height(2.dp))

      OutlinedGameText(
        text = stringResource(R.string.label_best, hud.bestScore),
        fontSize = 16.sp,
        fillColor = CreamText,
        strokeWidthPx = 6f,
      )

      AnimatedVisibility(
        visible = hud.combo >= 2,
        enter = scaleIn(spring()) + fadeIn(),
        exit = scaleOut() + fadeOut(),
      ) {
        OutlinedGameText(
          text = stringResource(R.string.label_combo, hud.combo),
          fontSize = 24.sp,
          fillColor = ComboAmber,
          strokeWidthPx = 8f,
          modifier = Modifier
            .padding(top = 2.dp)
            .scale(comboScale),
        )
      }
    }

    // Top-right Horn Counter (matching "قرون 5" position!)
    Row(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(top = 40.dp, end = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      HornMiniIcon(modifier = Modifier.size(18.dp))
      OutlinedGameText(
        text = stringResource(R.string.label_horns, hud.horns),
        fontSize = 16.sp,
        fillColor = ComboAmber,
        strokeWidthPx = 6f,
      )
    }

    // Floating Stage / Boss Warning Banner
    AnimatedVisibility(
      visible = hud.bannerText != null,
      enter = scaleIn(spring()) + fadeIn(),
      exit = fadeOut(),
      modifier = Modifier
        .align(Alignment.Center)
        .padding(bottom = 180.dp),
    ) {
      hud.bannerText?.let { banner ->
        OutlinedGameText(
          text = banner,
          fontSize = 32.sp,
          fillColor = if (hud.isBossActive) HeroRed else ComboAmber,
          strokeWidthPx = 11f,
          modifier = Modifier.alpha(hud.bannerAlpha.coerceIn(0f, 1f)),
        )
      }
    }

    // Bottom fading Indonesian movement instruction ("Sentuh tempat yang ingin dituju")
    AnimatedVisibility(
      visible = hud.showHint && hud.phase == GamePhase.PLAYING,
      enter = fadeIn(tween(350)),
      exit = fadeOut(tween(500)),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 68.dp, start = 20.dp, end = 20.dp),
    ) {
      OutlinedGameText(
        text = stringResource(R.string.hint_touch_move),
        fontSize = 18.sp,
        fillColor = CreamText,
        strokeWidthPx = 7f,
      )
    }
  }
}

@Composable
private fun HornMiniIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
      moveTo(w * 0.16f, h * 0.88f)
      lineTo(w * 0.5f, h * 0.12f)
      lineTo(w * 0.84f, h * 0.88f)
      close()
    }
    drawPath(path = path, color = HornCream)
    drawPath(path = path, color = OutlineEspresso, style = Stroke(width = 3.2f, join = StrokeJoin.Round))
  }
}

@Composable
private fun StageProgressBar(
  progress: Float,
  isBossActive: Boolean,
  modifier: Modifier = Modifier,
) {
  val clamped = progress.coerceIn(0f, 1f)
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val gateW = h * 0.92f
    val trackW = (w - gateW - 6f).coerceAtLeast(80f)
    val trackH = (h * 0.42f).coerceAtLeast(10f)
    val trackTop = (h - trackH) * 0.5f

    // Track outline
    drawRoundRect(
      color = OutlineEspresso,
      topLeft = Offset(0f, trackTop - 3f),
      size = Size(trackW + 6f, trackH + 6f),
      cornerRadius = CornerRadius(trackH, trackH),
    )
    // Track background
    drawRoundRect(
      color = ProgressBarTrack,
      topLeft = Offset(3f, trackTop),
      size = Size(trackW, trackH),
      cornerRadius = CornerRadius(trackH, trackH),
    )
    // Warm amber fill
    val fillW = (trackW * clamped).coerceAtLeast(if (clamped > 0f) 10f else 0f)
    if (fillW > 0f) {
      drawRoundRect(
        color = if (isBossActive) HeroRed else ProgressBarFill,
        topLeft = Offset(3f, trackTop),
        size = Size(fillW, trackH),
        cornerRadius = CornerRadius(trackH, trackH),
      )
    }
    // Center tick mark
    val midX = 3f + trackW * 0.5f
    drawLine(
      color = CreamText.copy(alpha = 0.72f),
      start = Offset(midX, trackTop - 5f),
      end = Offset(midX, trackTop + trackH + 5f),
      strokeWidth = 3f,
    )

    // Cyan circular knob marker
    val knobX = 3f + trackW * clamped
    val knobY = h * 0.5f
    val knobR = (h * 0.34f).coerceAtLeast(9f)
    drawCircle(color = if (isBossActive) HeroRed else SwordCyan, radius = knobR, center = Offset(knobX, knobY))
    drawCircle(color = OutlineEspresso, radius = knobR, center = Offset(knobX, knobY), style = Stroke(width = 4f))

    // Crimson Torii gate symbol ("Π") at the right end
    val gx = trackW + 10f
    val gyTop = h * 0.16f
    val gyBot = h * 0.88f
    drawRect(color = ToriiRed, topLeft = Offset(gx - 2f, gyTop), size = Size(gateW, h * 0.18f))
    drawRect(color = ToriiRed, topLeft = Offset(gx + gateW * 0.16f, gyTop + h * 0.14f), size = Size(gateW * 0.19f, gyBot - gyTop - h * 0.14f))
    drawRect(color = ToriiRed, topLeft = Offset(gx + gateW * 0.62f, gyTop + h * 0.14f), size = Size(gateW * 0.19f, gyBot - gyTop - h * 0.14f))
  }
}

@Composable
fun TitleOverlay(
  hud: GameHudState,
  onStart: () -> Unit,
  onToggleSound: () -> Unit,
  onShowHelp: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(horizontal = 24.dp),
  ) {
    // Top-right sound & help buttons
    Row(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(top = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      IconButton(
        onClick = onShowHelp,
        modifier = Modifier.testTag("help_button"),
        colors = IconButtonDefaults.iconButtonColors(
          containerColor = OutlineEspresso.copy(alpha = 0.30f),
          contentColor = CreamText,
        ),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.HelpOutline,
          contentDescription = stringResource(R.string.cd_help),
          modifier = Modifier.size(22.dp),
        )
      }
      IconButton(
        onClick = onToggleSound,
        modifier = Modifier.testTag("title_sound_button"),
        colors = IconButtonDefaults.iconButtonColors(
          containerColor = OutlineEspresso.copy(alpha = 0.30f),
          contentColor = CreamText,
        ),
      ) {
        Icon(
          imageVector = if (hud.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
          contentDescription = stringResource(if (hud.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off),
          modifier = Modifier.size(22.dp),
        )
      }
    }

    // Center hero title & play CTA hovering cleanly above the living sunset scene
    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 92.dp)
        .widthIn(max = 420.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      OutlinedGameText(
        text = stringResource(R.string.app_name),
        fontSize = 48.sp,
        fillColor = CreamText,
        strokeWidthPx = 15f,
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Stats pill
      Surface(
        shape = RoundedCornerShape(50),
        color = OutlineEspresso.copy(alpha = 0.55f),
        border = BorderStroke(2.dp, OutlineEspresso),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.label_best, hud.bestScore),
            style = MaterialTheme.typography.titleMedium,
            color = CreamText,
          )
          Box(
            modifier = Modifier
              .size(5.dp)
              .background(ComboAmber, CircleShape),
          )
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            HornMiniIcon(modifier = Modifier.size(16.dp))
            Text(
              text = stringResource(R.string.label_total_horns, hud.totalHorns),
              style = MaterialTheme.typography.titleMedium,
              color = ComboAmber,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      Button(
        onClick = onStart,
        modifier = Modifier
          .testTag("start_game_button")
          .widthIn(min = 196.dp)
          .height(58.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = SwordCyan,
          contentColor = OutlineEspresso,
        ),
        border = BorderStroke(3.dp, OutlineEspresso),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(28.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.btn_play),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
fun PauseOverlay(
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onMenu: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(OutlineEspresso.copy(alpha = 0.56f))
      .windowInsetsPadding(WindowInsets(0, 0, 0, 0)),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .padding(24.dp)
        .widthIn(max = 320.dp)
        .fillMaxWidth(),
      shape = RoundedCornerShape(28.dp),
      color = GroundTop,
      border = BorderStroke(3.dp, OutlineEspresso),
      tonalElevation = 8.dp,
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedGameText(
          text = stringResource(R.string.title_paused),
          fontSize = 30.sp,
          fillColor = CreamText,
          strokeWidthPx = 9f,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Button(
          onClick = onResume,
          modifier = Modifier
            .testTag("resume_button")
            .fillMaxWidth()
            .height(52.dp),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = SwordCyan, contentColor = OutlineEspresso),
          border = BorderStroke(2.5.dp, OutlineEspresso),
        ) {
          Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.btn_resume), style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
          onClick = onRestart,
          modifier = Modifier
            .testTag("pause_restart_button")
            .fillMaxWidth()
            .height(50.dp),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = GroundDeep,
            contentColor = CreamText,
          ),
          border = BorderStroke(2.5.dp, OutlineEspresso),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.btn_restart), style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
          onClick = onMenu,
          modifier = Modifier
            .testTag("pause_menu_button")
            .fillMaxWidth()
            .height(50.dp),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ProgressBarTrack,
            contentColor = CreamText,
          ),
          border = BorderStroke(2.5.dp, OutlineEspresso),
        ) {
          Text(stringResource(R.string.btn_menu), style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
fun GameOverOverlay(
  hud: GameHudState,
  onPlayAgain: () -> Unit,
  onMenu: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(OutlineEspresso.copy(alpha = 0.62f)),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .padding(24.dp)
        .widthIn(max = 340.dp)
        .fillMaxWidth(),
      shape = RoundedCornerShape(28.dp),
      color = GroundTop,
      border = BorderStroke(3.dp, OutlineEspresso),
      tonalElevation = 10.dp,
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        OutlinedGameText(
          text = stringResource(R.string.title_game_over),
          fontSize = 28.sp,
          fillColor = CreamText,
          strokeWidthPx = 9f,
        )

        if (hud.isNewRecord) {
          Spacer(modifier = Modifier.height(6.dp))
          Surface(
            shape = RoundedCornerShape(50),
            color = ComboAmber,
            border = BorderStroke(2.dp, OutlineEspresso),
          ) {
            Text(
              text = stringResource(R.string.label_new_record),
              style = MaterialTheme.typography.labelLarge,
              color = OutlineEspresso,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          StatTile(
            label = stringResource(R.string.label_score),
            value = hud.score.toString(),
            valueColor = CreamText,
            modifier = Modifier.weight(1f),
          )
          StatTile(
            label = stringResource(R.string.label_best_short),
            value = hud.bestScore.toString(),
            valueColor = ComboAmber,
            modifier = Modifier.weight(1f),
          )
          StatTile(
            label = stringResource(R.string.label_horns_short),
            value = hud.horns.toString(),
            valueColor = SwordCyan,
            modifier = Modifier.weight(1f),
          )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
          onClick = onPlayAgain,
          modifier = Modifier
            .testTag("play_again_button")
            .fillMaxWidth()
            .height(54.dp),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = SwordCyan, contentColor = OutlineEspresso),
          border = BorderStroke(2.5.dp, OutlineEspresso),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(22.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.btn_play_again), style = MaterialTheme.typography.labelLarge)
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
          onClick = onMenu,
          modifier = Modifier
            .testTag("game_over_menu_button")
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = ProgressBarTrack, contentColor = CreamText),
          border = BorderStroke(2.5.dp, OutlineEspresso),
        ) {
          Text(stringResource(R.string.btn_menu), style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
private fun StatTile(
  label: String,
  value: String,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = GroundDeep,
    border = BorderStroke(2.dp, OutlineEspresso),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = CreamText.copy(alpha = 0.8f),
      )
      Spacer(modifier = Modifier.height(2.dp))
      OutlinedGameText(
        text = value,
        fontSize = 24.sp,
        fillColor = valueColor,
        strokeWidthPx = 6f,
      )
    }
  }
}

@Composable
fun HowToPlayDialog(
  onDismiss: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(OutlineEspresso.copy(alpha = 0.62f)),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .padding(24.dp)
        .widthIn(max = 360.dp)
        .fillMaxWidth(),
      shape = RoundedCornerShape(26.dp),
      color = GroundTop,
      border = BorderStroke(3.dp, OutlineEspresso),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        OutlinedGameText(
          text = stringResource(R.string.title_how_to_play),
          fontSize = 26.sp,
          fillColor = CreamText,
          strokeWidthPx = 8f,
        )
        Text(
          text = stringResource(R.string.how_to_play_body),
          style = MaterialTheme.typography.bodyLarge,
          color = CreamText,
          textAlign = TextAlign.Center,
        )
        Button(
          onClick = onDismiss,
          modifier = Modifier
            .testTag("got_it_button")
            .fillMaxWidth()
            .height(50.dp),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = SwordCyan, contentColor = OutlineEspresso),
          border = BorderStroke(2.5.dp, OutlineEspresso),
        ) {
          Text(stringResource(R.string.btn_got_it), style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}
