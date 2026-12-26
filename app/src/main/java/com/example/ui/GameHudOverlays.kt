package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WaterDrop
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.game.UpgradeType
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CreamCardBg
import com.example.ui.theme.CreamCardDot
import com.example.ui.theme.CreamText
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.GoldUpgradeBg
import com.example.ui.theme.GoldUpgradeSlot
import com.example.ui.theme.HotPink
import com.example.ui.theme.HudCardBg
import com.example.ui.theme.HudTrackBg
import com.example.ui.theme.OutlineNavy
import com.example.ui.theme.TealAction
import com.example.ui.theme.TealOil

@Composable
fun RetroShadowText(
  text: String,
  fontSize: TextUnit,
  fillColor: Color,
  shadowColor: Color = HotPink,
  shadowOffsetDp: Float = 3f,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Text(
      text = text,
      style = TextStyle(
        fontFamily = FredokaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        color = shadowColor,
      ),
      modifier = Modifier.offset(x = shadowOffsetDp.dp, y = shadowOffsetDp.dp),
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
  onOilPressChanged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Top HUD row matching Screenshot 1: [POSISI 8/9]  [120 + Progress + REKOR]  [TONG +7]
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 10.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      // Left: POSISI badge + tiny Pause button below
      Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = HudCardBg,
          border = BorderStroke(2.dp, OutlineNavy),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = stringResource(R.string.label_position_title),
              style = MaterialTheme.typography.labelMedium,
              color = CreamText.copy(alpha = 0.85f),
            )
            Text(
              text = stringResource(R.string.label_position_value, hud.position, hud.totalRacers),
              fontFamily = FredokaFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 24.sp,
              color = HotPink,
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
          IconButton(
            onClick = onPause,
            modifier = Modifier.testTag("pause_button"),
            colors = IconButtonDefaults.iconButtonColors(
              containerColor = HudCardBg.copy(alpha = 0.72f),
              contentColor = CreamText,
            ),
          ) {
            Icon(Icons.Filled.Pause, contentDescription = stringResource(R.string.cd_pause), modifier = Modifier.size(20.dp))
          }
          IconButton(
            onClick = onToggleSound,
            modifier = Modifier.testTag("sound_toggle_button"),
            colors = IconButtonDefaults.iconButtonColors(
              containerColor = HudCardBg.copy(alpha = 0.72f),
              contentColor = CreamText,
            ),
          ) {
            Icon(
              imageVector = if (hud.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
              contentDescription = stringResource(if (hud.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off),
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      // Center: Big score + progress bar + REKOR
      Column(
        modifier = Modifier
          .weight(1f)
          .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        RetroShadowText(
          text = hud.score.toString(),
          fontSize = 44.sp,
          fillColor = CreamText,
          shadowColor = HotPink,
          shadowOffsetDp = 3f,
        )
        Spacer(modifier = Modifier.height(2.dp))
        RaceProgressBar(
          progress = hud.progress,
          modifier = Modifier
            .fillMaxWidth(0.92f)
            .widthIn(max = 220.dp)
            .height(14.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = stringResource(R.string.label_record, hud.bestScore),
          fontFamily = FredokaFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp,
          color = CreamText.copy(alpha = 0.90f),
        )
        if (hud.turboStabilActive || hud.speedBoostMultiplier > 1) {
          Spacer(modifier = Modifier.height(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (hud.turboStabilActive) {
              Surface(
                modifier = Modifier.testTag("turbo_stabil_badge"),
                shape = RoundedCornerShape(50),
                color = TealOil,
                border = BorderStroke(2.dp, OutlineNavy),
              ) {
                Text(
                  text = stringResource(R.string.label_turbo_stabil_badge),
                  fontFamily = FredokaFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 11.sp,
                  color = OutlineNavy,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                )
              }
            }
            if (hud.speedBoostMultiplier > 1) {
              Surface(
                modifier = Modifier.testTag("speed_boost_badge"),
                shape = RoundedCornerShape(50),
                color = GoldCoin,
                border = BorderStroke(2.dp, OutlineNavy),
              ) {
                Text(
                  text = stringResource(R.string.label_speed_boost_badge, hud.speedBoostMultiplier),
                  fontFamily = FredokaFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 11.sp,
                  color = OutlineNavy,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                )
              }
            }
          }
        }
      }

      // Right: TONG barrels badge
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = HudCardBg,
        border = BorderStroke(2.dp, OutlineNavy),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = stringResource(R.string.label_barrels_title),
            style = MaterialTheme.typography.labelMedium,
            color = CreamText.copy(alpha = 0.85f),
          )
          Text(
            text = stringResource(R.string.label_barrels_gain, hud.raceBarrels),
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = GoldCoin,
          )
        }
      }
    }

    // Bottom HUD: Left Oil Meter Bar ("OLI") + Right Hold-to-Spray Oil Button ("OLI")
    Row(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 18.dp),
      verticalAlignment = Alignment.Bottom,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.widthIn(min = 126.dp, max = 165.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = stringResource(R.string.label_oil),
          fontFamily = FredokaFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp,
          color = CreamText,
          letterSpacing = 1.sp,
        )
        OilMeterBar(
          fraction = hud.oilFraction,
          modifier = Modifier
            .fillMaxWidth()
            .height(16.dp),
        )
      }

      // Big comfortable hold-to-spray OIL trigger button!
      Surface(
        modifier = Modifier
          .testTag("oil_spray_button")
          .pointerInput(Unit) {
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false)
              down.consume()
              onOilPressChanged(true)
              waitForUpOrCancellation()
              onOilPressChanged(false)
            }
          },
        shape = RoundedCornerShape(22.dp),
        color = if (hud.isSprayingOil) TealOil else HotPink,
        border = BorderStroke(3.dp, OutlineNavy),
        shadowElevation = 6.dp,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.WaterDrop,
            contentDescription = null,
            tint = if (hud.isSprayingOil) OutlineNavy else CreamText,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = stringResource(R.string.label_oil_button),
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = if (hud.isSprayingOil) OutlineNavy else CreamText,
          )
        }
      }
    }
  }
}

@Composable
private fun RaceProgressBar(
  progress: Float,
  modifier: Modifier = Modifier,
) {
  val clamped = progress.coerceIn(0f, 1f)
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    drawRoundRect(
      color = HudTrackBg,
      size = Size(w - 8f, h * 0.72f),
      topLeft = Offset(0f, h * 0.14f),
      cornerRadius = CornerRadius(h, h),
    )
    val fillW = ((w - 8f) * clamped).coerceAtLeast(if (clamped > 0f) 10f else 0f)
    if (fillW > 0f) {
      drawRoundRect(
        color = GoldCoin,
        size = Size(fillW, h * 0.72f),
        topLeft = Offset(0f, h * 0.14f),
        cornerRadius = CornerRadius(h, h),
      )
    }
    // Red finish gate marker tick
    drawRoundRect(
      color = CoralAccent,
      topLeft = Offset(w - 7f, 0f),
      size = Size(6f, h),
      cornerRadius = CornerRadius(3f, 3f),
    )
  }
}

@Composable
private fun OilMeterBar(
  fraction: Float,
  modifier: Modifier = Modifier,
) {
  val clamped = fraction.coerceIn(0f, 1f)
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    drawRoundRect(
      color = OutlineNavy,
      size = Size(w, h),
      cornerRadius = CornerRadius(h, h),
    )
    drawRoundRect(
      color = HudTrackBg,
      topLeft = Offset(3f, 3f),
      size = Size(w - 6f, h - 6f),
      cornerRadius = CornerRadius(h, h),
    )
    val fillW = ((w - 6f) * clamped).coerceAtLeast(if (clamped > 0f) 8f else 0f)
    if (fillW > 0f) {
      drawRoundRect(
        color = HotPink,
        topLeft = Offset(3f, 3f),
        size = Size(fillW, h - 6f),
        cornerRadius = CornerRadius(h, h),
      )
    }
  }
}

@Composable
fun TitleOverlay(
  hud: GameHudState,
  onStart: () -> Unit,
  onToggleSound: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(horizontal = 24.dp),
  ) {
    IconButton(
      onClick = onToggleSound,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(top = 8.dp)
        .testTag("title_sound_button"),
      colors = IconButtonDefaults.iconButtonColors(
        containerColor = HudCardBg.copy(alpha = 0.78f),
        contentColor = CreamText,
      ),
    ) {
      Icon(
        imageVector = if (hud.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
        contentDescription = stringResource(if (hud.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off),
      )
    }

    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 82.dp)
        .widthIn(max = 400.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      RetroShadowText(
        text = stringResource(R.string.app_name).uppercase(),
        fontSize = 52.sp,
        fillColor = CreamText,
        shadowColor = HotPink,
        shadowOffsetDp = 4f,
      )

      Spacer(modifier = Modifier.height(10.dp))

      Surface(
        shape = RoundedCornerShape(50),
        color = HudCardBg,
        border = BorderStroke(2.5.dp, OutlineNavy),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.label_record, hud.bestScore),
            style = MaterialTheme.typography.titleMedium,
            color = CreamText,
          )
          Text(
            text = stringResource(R.string.label_garage_barrels, hud.garageBarrels),
            style = MaterialTheme.typography.titleMedium,
            color = GoldCoin,
          )
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      Button(
        onClick = onStart,
        modifier = Modifier
          .testTag("start_game_button")
          .widthIn(min = 216.dp)
          .height(58.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(containerColor = GoldCoin, contentColor = OutlineNavy),
        border = BorderStroke(3.dp, OutlineNavy),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.label_start),
          fontFamily = FredokaFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 20.sp,
        )
      }
    }

    // Brief Indonesian control hint at bottom of title screen
    Surface(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 26.dp),
      shape = RoundedCornerShape(16.dp),
      color = HudCardBg.copy(alpha = 0.85f),
      border = BorderStroke(2.dp, OutlineNavy),
    ) {
      Text(
        text = stringResource(R.string.label_hint_controls),
        style = MaterialTheme.typography.bodyMedium,
        color = CreamText,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      )
    }
  }
}

@Composable
fun FinishGarageOverlay(
  hud: GameHudState,
  onBuyUpgrade: (UpgradeType) -> Unit,
  onSecretScoreSideTap: (isLeft: Boolean) -> Unit,
  onPlayAgain: () -> Unit,
) {
  val scrollState = rememberScrollState()
  val remainingToRecord = (hud.bestScore - hud.score).coerceAtLeast(0)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(OutlineNavy.copy(alpha = 0.56f))
      .statusBarsPadding()
      .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .padding(horizontal = 18.dp, vertical = 12.dp)
        .widthIn(max = 380.dp)
        .rotate(-1.2f),
    ) {
      // Bold hot-pink offset shadow behind the cream polka-dot card (exact Screenshot 2 look!)
      Box(
        modifier = Modifier
          .matchParentSize()
          .offset(x = 8.dp, y = 8.dp)
          .background(HotPink, RoundedCornerShape(26.dp)),
      )

      Surface(
        shape = RoundedCornerShape(26.dp),
        color = CreamCardBg,
        border = BorderStroke(3.dp, OutlineNavy),
      ) {
        Box {
          // Subtle halftone polka-dot backdrop inside the garage receipt card
          Canvas(modifier = Modifier.matchParentSize()) {
            val spacing = 22f
            var y = 10f
            var row = 0
            while (y < size.height) {
              var x = if (row % 2 == 0) 10f else 21f
              while (x < size.width) {
                drawCircle(color = CreamCardDot, radius = 4f, center = Offset(x, y))
                x += spacing
              }
              y += spacing
              row++
            }
          }

          Column(
            modifier = Modifier
              .verticalScroll(scrollState)
              .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            RetroShadowText(
              text = if (hud.position == 1) {
                stringResource(R.string.label_place_winner)
              } else {
                stringResource(R.string.label_place_result, hud.position)
              },
              fontSize = 36.sp,
              fillColor = CoralAccent,
              shadowColor = HotPink.copy(alpha = 0.55f),
              shadowOffsetDp = 2f,
            )

            Text(
              text = stringResource(R.string.label_receipt, hud.raceBarrels, hud.garageBarrels),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Bold,
              color = OutlineNavy,
              textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(68.dp)
                  .testTag("finish_secret_left")
                  .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onSecretScoreSideTap(true) },
                  ),
              )
              RetroShadowText(
                text = hud.score.toString(),
                fontSize = 48.sp,
                fillColor = OutlineNavy,
                shadowColor = HotPink,
                shadowOffsetDp = 3f,
              )
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(68.dp)
                  .testTag("finish_secret_right")
                  .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onSecretScoreSideTap(false) },
                  ),
              )
            }

            if (hud.turboArmed) {
              Spacer(modifier = Modifier.height(4.dp))
              Surface(
                modifier = Modifier.testTag("finish_turbo_armed_badge"),
                shape = RoundedCornerShape(50),
                color = TealOil,
                border = BorderStroke(2.dp, OutlineNavy),
              ) {
                Text(
                  text = stringResource(R.string.label_turbo_armed_badge),
                  fontFamily = FredokaFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.sp,
                  color = OutlineNavy,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
            }

            Text(
              text = if (hud.isNewRecord) {
                stringResource(R.string.label_new_record)
              } else {
                stringResource(R.string.label_to_record, remainingToRecord)
              },
              fontFamily = FredokaFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp,
              color = if (hud.isNewRecord) CoralAccent else OutlineNavy,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 5 Golden-Yellow Garage Upgrade Pills!
            UpgradeRow(
              type = UpgradeType.TANK,
              title = stringResource(R.string.upgrade_tank_title),
              desc = stringResource(R.string.upgrade_tank_desc),
              hud = hud,
              testTag = "upgrade_tank",
              onBuy = { onBuyUpgrade(UpgradeType.TANK) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            UpgradeRow(
              type = UpgradeType.THICK,
              title = stringResource(R.string.upgrade_thick_title),
              desc = stringResource(R.string.upgrade_thick_desc),
              hud = hud,
              testTag = "upgrade_thick",
              onBuy = { onBuyUpgrade(UpgradeType.THICK) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            UpgradeRow(
              type = UpgradeType.STICKY,
              title = stringResource(R.string.upgrade_sticky_title),
              desc = stringResource(R.string.upgrade_sticky_desc),
              hud = hud,
              testTag = "upgrade_sticky",
              onBuy = { onBuyUpgrade(UpgradeType.STICKY) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            UpgradeRow(
              type = UpgradeType.MAGNET,
              title = stringResource(R.string.upgrade_magnet_title),
              desc = stringResource(R.string.upgrade_magnet_desc),
              hud = hud,
              testTag = "upgrade_magnet",
              onBuy = { onBuyUpgrade(UpgradeType.MAGNET) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            UpgradeRow(
              type = UpgradeType.LIGHTS,
              title = stringResource(R.string.upgrade_lights_title),
              desc = stringResource(R.string.upgrade_lights_desc),
              hud = hud,
              testTag = "upgrade_lights",
              onBuy = { onBuyUpgrade(UpgradeType.LIGHTS) },
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Teal CTA ("KETUK — MAIN LAGI")
            Text(
              text = stringResource(R.string.label_tap_again),
              fontFamily = FredokaFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 22.sp,
              color = TealAction,
              modifier = Modifier
                .testTag("play_again_button")
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onPlayAgain)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun UpgradeRow(
  type: UpgradeType,
  title: String,
  desc: String,
  hud: GameHudState,
  testTag: String,
  onBuy: () -> Unit,
) {
  val currentLevel = hud.upgrades.levelOf(type)
  val nextCost = type.costForNextLevel(currentLevel)
  val isMaxed = nextCost == null
  val canAfford = nextCost != null && hud.garageBarrels >= nextCost

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag)
      .clip(RoundedCornerShape(14.dp))
      .clickable(enabled = canAfford, onClick = onBuy),
    shape = RoundedCornerShape(14.dp),
    color = if (canAfford || isMaxed) GoldUpgradeBg else GoldUpgradeBg.copy(alpha = 0.65f),
    border = BorderStroke(2.2.dp, OutlineNavy),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Slot checkbox / checkmark icon matching Screenshot 2
      Surface(
        modifier = Modifier.size(30.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (currentLevel > 0) TealAction else GoldUpgradeSlot,
        border = BorderStroke(2.dp, OutlineNavy),
      ) {
        Box(contentAlignment = Alignment.Center) {
          if (currentLevel > 0) {
            Icon(
              imageVector = Icons.Filled.Check,
              contentDescription = null,
              tint = CreamText,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = title,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = OutlineNavy,
          )
          if (currentLevel > 0 && !isMaxed) {
            Text(
              text = stringResource(R.string.label_level_badge, currentLevel),
              style = MaterialTheme.typography.labelMedium,
              color = CoralAccent,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        Text(
          text = desc,
          style = MaterialTheme.typography.labelMedium,
          color = OutlineNavy.copy(alpha = 0.80f),
        )
      }

      Text(
        text = if (isMaxed) stringResource(R.string.label_max) else nextCost.toString(),
        fontFamily = FredokaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        color = when {
          isMaxed -> TealAction
          canAfford -> CoralAccent
          else -> OutlineNavy.copy(alpha = 0.45f)
        },
      )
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
      .background(OutlineNavy.copy(alpha = 0.56f)),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .padding(24.dp)
        .widthIn(max = 310.dp)
        .fillMaxWidth(),
      shape = RoundedCornerShape(26.dp),
      color = CreamCardBg,
      border = BorderStroke(3.dp, OutlineNavy),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        RetroShadowText(
          text = stringResource(R.string.label_paused),
          fontSize = 30.sp,
          fillColor = OutlineNavy,
          shadowColor = HotPink,
          shadowOffsetDp = 2f,
        )
        Button(
          onClick = onResume,
          modifier = Modifier
            .testTag("resume_button")
            .fillMaxWidth()
            .height(52.dp),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = GoldCoin, contentColor = OutlineNavy),
          border = BorderStroke(2.5.dp, OutlineNavy),
        ) {
          Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.btn_resume), fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = onRestart,
          modifier = Modifier
            .testTag("pause_restart_button")
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = GoldUpgradeBg, contentColor = OutlineNavy),
          border = BorderStroke(2.5.dp, OutlineNavy),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.btn_restart), fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = onMenu,
          modifier = Modifier
            .testTag("pause_menu_button")
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = CreamCardDot, contentColor = OutlineNavy),
          border = BorderStroke(2.5.dp, OutlineNavy),
        ) {
          Text(stringResource(R.string.btn_menu), fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
