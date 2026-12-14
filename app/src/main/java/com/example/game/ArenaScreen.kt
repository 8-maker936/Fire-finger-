package com.example.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.data.PilotProfile
import com.example.data.SectorSpec
import com.example.data.StarfighterSpec
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.QuantumEmerald
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.VoidOutline
import com.example.ui.theme.VoidSurface
import com.example.ui.theme.VoidSurfaceElevated
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun ArenaScreen(
  ship: StarfighterSpec,
  sector: SectorSpec,
  profile: PilotProfile,
  soundEngine: SoundEngine,
  onRunFinished: (RunResultSummary) -> Unit,
  onExitToCommand: () -> Unit,
  onRestartSortie: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  soundEngine.enabled = profile.soundEnabled

  val engine =
    remember(ship.shipId, sector.sectorId) {
      ArenaEngine(
        ship = ship,
        sector = sector,
        profile = profile,
        soundEngine = soundEngine,
        onHapticPulse = { heavy ->
          if (profile.hapticsEnabled) {
            haptic.performHapticFeedback(
              if (heavy) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
          }
        },
      )
    }

  var frameTick by remember { mutableLongStateOf(0L) }
  var hud by remember { mutableStateOf(engine.hudSnapshot()) }
  var draftOptions by remember { mutableStateOf<List<AugmentOption>?>(null) }
  var isPaused by remember { mutableStateOf(false) }
  var summary by remember { mutableStateOf<RunResultSummary?>(null) }
  var submittedSummary by remember { mutableStateOf(false) }

  // Virtual joystick visual state
  var dragOrigin by remember { mutableStateOf<Offset?>(null) }
  var dragCurrent by remember { mutableStateOf<Offset?>(null) }

  BackHandler {
    if (summary != null) {
      onExitToCommand()
    } else if (draftOptions == null) {
      isPaused = !isPaused
    }
  }

  LaunchedEffect(summary) {
    val result = summary
    if (result != null && !submittedSummary) {
      submittedSummary = true
      onRunFinished(result)
    }
  }

  LaunchedEffect(isPaused, draftOptions, summary) {
    if (isPaused || draftOptions != null || summary != null) return@LaunchedEffect
    var lastNs = 0L
    while (true) {
      withFrameNanos { frameNs ->
        if (lastNs != 0L) {
          val dt = (frameNs - lastNs) / 1_000_000_000f
          engine.step(dt)
          hud = engine.hudSnapshot()
          draftOptions = engine.pendingDraftOptions
          summary = engine.finishedSummary
          frameTick = frameNs
        }
        lastNs = frameNs
      }
    }
  }

  val shakeOffset =
    remember(frameTick, engine.screenShake) {
      val s = engine.screenShake
      if (s <= 0.5f) IntOffset.Zero
      else IntOffset(((Random.nextFloat() * 2f - 1f) * s).roundToInt(), ((Random.nextFloat() * 2f - 1f) * s).roundToInt())
    }

  Box(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
    // Combat Canvas
    Canvas(
      modifier =
        Modifier.fillMaxSize()
          .offset { shakeOffset }
          .onSizeChanged { size ->
            engine.ensureViewport(size.width.toFloat(), size.height.toFloat())
          }
          .pointerInput(Unit) {
            detectDragGestures(
              onDragStart = { offset ->
                dragOrigin = offset
                dragCurrent = offset
              },
              onDragEnd = {
                dragOrigin = null
                dragCurrent = null
                engine.moveInputX = 0f
                engine.moveInputY = 0f
              },
              onDragCancel = {
                dragOrigin = null
                dragCurrent = null
                engine.moveInputX = 0f
                engine.moveInputY = 0f
              },
              onDrag = { change, _ ->
                change.consume()
                val origin = dragOrigin ?: change.position
                dragCurrent = change.position
                val dx = change.position.x - origin.x
                val dy = change.position.y - origin.y
                val maxStick = 120f
                val dist = hypot(dx, dy)
                if (dist > 4f) {
                  val scale = (dist.coerceAtMost(maxStick) / maxStick) / dist
                  engine.moveInputX = dx * scale
                  engine.moveInputY = dy * scale
                } else {
                  engine.moveInputX = 0f
                  engine.moveInputY = 0f
                }
              },
            )
          }
    ) {
      // Read frameTick so Compose redraws every frame
      @Suppress("UNUSED_EXPRESSION")
      frameTick
      engine.draw(this)

      // Virtual joystick overlay
      val origin = dragOrigin
      val cur = dragCurrent
      if (origin != null && cur != null) {
        drawCircle(
          color = ElectricCyan.copy(alpha = 0.25f),
          radius = 64f,
          center = origin,
          style = Stroke(width = 3f),
        )
        val dx = cur.x - origin.x
        val dy = cur.y - origin.y
        val dist = hypot(dx, dy).coerceAtLeast(1f)
        val clamped = dist.coerceAtMost(64f)
        val knob = Offset(origin.x + (dx / dist) * clamped, origin.y + (dy / dist) * clamped)
        drawCircle(color = ElectricCyan.copy(alpha = 0.55f), radius = 24f, center = knob)
      }
    }

    // Top Combat HUD
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Hull HP + Level
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Shield,
              contentDescription = "Hull integrity",
              tint = if (hud.hp < hud.maxHp * 0.35f) CrimsonAlert else QuantumEmerald,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "HULL ${hud.hp}/${hud.maxHp}",
              style = MaterialTheme.typography.labelMedium,
              color = TextPrimary,
            )
            Text(
              text = "LV.${hud.level}",
              style = MaterialTheme.typography.labelMedium,
              color = ElectricCyan,
            )
          }
          LinearProgressIndicator(
            progress = { (hud.hp.toFloat() / hud.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp),
            color = if (hud.hp < hud.maxHp * 0.35f) CrimsonAlert else QuantumEmerald,
            trackColor = VoidSurfaceElevated,
          )
          LinearProgressIndicator(
            progress = { hud.xpProgress },
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = ElectricCyan,
            trackColor = VoidSurfaceElevated,
          )
        }

        Spacer(Modifier.width(12.dp))

        // Score & Wave
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "${hud.score}",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (hud.combo >= 3) {
              Text(
                text = "x${String.format("%.1f", hud.comboMultiplier)}",
                style = MaterialTheme.typography.labelSmall,
                color = SolarGold,
              )
            }
            Text(
              text = "W${hud.wave}/${hud.maxWaves}",
              style = MaterialTheme.typography.labelMedium,
              color = sector.accentColor,
            )
          }
        }

        Spacer(Modifier.width(8.dp))

        Surface(
          color = VoidSurfaceElevated.copy(alpha = 0.85f),
          shape = CircleShape,
          border = BorderStroke(1.dp, VoidOutline),
        ) {
          IconButton(
            onClick = { isPaused = true },
            modifier = Modifier.size(48.dp).testTag("pause_combat_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Pause,
              contentDescription = "Pause sortie",
              tint = TextPrimary,
            )
          }
        }
      }

      // Boss Health Bar
      if (hud.bossName != null) {
        Surface(
          color = VoidSurface.copy(alpha = 0.88f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Warning,
                  contentDescription = null,
                  tint = CrimsonAlert,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = hud.bossName!!,
                  style = MaterialTheme.typography.labelLarge,
                  color = CrimsonAlert,
                )
              }
              Text(
                text = "${(hud.bossHpRatio * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
              )
            }
            LinearProgressIndicator(
              progress = { hud.bossHpRatio },
              modifier = Modifier.fillMaxWidth().height(8.dp),
              color = CrimsonAlert,
              trackColor = VoidSurfaceElevated,
            )
          }
        }
      }

      // Dynamic Wave / Event Banner
      AnimatedVisibility(
        visible = hud.bannerText != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.CenterHorizontally),
      ) {
        Surface(
          color = VoidSurfaceElevated.copy(alpha = 0.9f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
        ) {
          Text(
            text = hud.bannerText ?: "",
            style = MaterialTheme.typography.labelLarge,
            color = ElectricCyan,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
          )
        }
      }
    }

    // Bottom Tactical Bar (Weapons + EMP Trigger)
    Row(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      // Active weapons chips
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "CREDITS +${hud.creditsEarned}  •  KILLS ${hud.kills}",
          style = MaterialTheme.typography.labelSmall,
          color = SolarGold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          hud.activeWeapons.entries.take(4).forEach { (weapon, rank) ->
            Surface(
              color = VoidSurface.copy(alpha = 0.85f),
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, weapon.accent.copy(alpha = 0.55f)),
            ) {
              Text(
                text = "${weapon.title.substringBefore(' ')} L$rank",
                style = MaterialTheme.typography.labelSmall,
                color = weapon.accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }
      }

      // EMP Overdrive Trigger
      val empReady = hud.empCharge >= 1f
      Surface(
        color = if (empReady) ElectricCyan else VoidSurfaceElevated.copy(alpha = 0.9f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, if (empReady) Color.White else VoidOutline),
        modifier =
          Modifier.height(56.dp)
            .clickable(enabled = empReady) { engine.triggerEmp() }
            .testTag("emp_overdrive_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Bolt,
            contentDescription = "Activate EMP Overdrive",
            tint = if (empReady) VoidBlack else TextSecondary,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = if (empReady) "EMP READY" else "${(hud.empCharge * 100).toInt()}%",
            style = MaterialTheme.typography.labelLarge,
            color = if (empReady) VoidBlack else TextSecondary,
          )
        }
      }
    }

    // Level-Up Roguelite Draft Overlay
    val currentDraft = draftOptions
    if (currentDraft != null) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.84f))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Text(
            text = "SYSTEM UPGRADE • LEVEL ${hud.level}",
            style = MaterialTheme.typography.headlineMedium,
            color = ElectricCyan,
            textAlign = TextAlign.Center,
          )
          Text(
            text = "Choose one tactical augmentation to install",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
          currentDraft.forEachIndexed { idx, option ->
            Surface(
              color = VoidSurfaceElevated,
              shape = RoundedCornerShape(18.dp),
              border = BorderStroke(1.5.dp, option.accent.copy(alpha = 0.7f)),
              modifier =
                Modifier.fillMaxWidth()
                  .clickable {
                    engine.selectAugment(option)
                    draftOptions = null
                  }
                  .testTag("draft_option_$idx"),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = option.tag,
                  style = MaterialTheme.typography.labelSmall,
                  color = option.accent,
                )
                Text(
                  text = option.title,
                  style = MaterialTheme.typography.titleLarge,
                  color = TextPrimary,
                )
                Text(
                  text = option.subtitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
              }
            }
          }
        }
      }
    }

    // Pause Overlay
    if (isPaused && summary == null) {
      Box(
        modifier = Modifier.fillMaxSize().background(VoidBlack.copy(alpha = 0.82f)).padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          color = VoidSurface,
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.dp, VoidOutline),
          modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Text(
              text = "SORTIE PAUSED",
              style = MaterialTheme.typography.headlineMedium,
              color = TextPrimary,
            )
            Text(
              text = "Wave ${hud.wave} • Score ${hud.score} • +${hud.creditsEarned} Credits",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
            Button(
              onClick = { isPaused = false },
              colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidBlack),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_combat_button"),
            ) {
              Icon(Icons.Filled.PlayArrow, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("RESUME COMBAT", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
              onClick = {
                isPaused = false
                summary = engine.buildResultSummary(victory = false)
              },
              border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.65f)),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("abort_sortie_button"),
            ) {
              Text(
                "EXTRACT & SAVE SALVAGE",
                style = MaterialTheme.typography.labelLarge,
                color = CrimsonAlert,
              )
            }
          }
        }
      }
    }

    // Post-Mission Summary Overlay
    val finished = summary
    if (finished != null) {
      Box(
        modifier = Modifier.fillMaxSize().background(VoidBlack.copy(alpha = 0.88f)).padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          color = VoidSurface,
          shape = RoundedCornerShape(26.dp),
          border =
            BorderStroke(
              1.5.dp,
              if (finished.victory) QuantumEmerald.copy(alpha = 0.75f)
              else HyperMagenta.copy(alpha = 0.75f),
            ),
          modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Text(
              text = if (finished.victory) "SECTOR CLEARED" else "SIGNAL LOST",
              style = MaterialTheme.typography.headlineLarge,
              color = if (finished.victory) QuantumEmerald else HyperMagenta,
            )
            Text(
              text = "${finished.ship.name} • ${finished.sector.name}",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )

            Surface(
              color = VoidSurfaceElevated,
              shape = RoundedCornerShape(18.dp),
              border = BorderStroke(1.dp, VoidOutline),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                DebriefStatRow("FINAL SCORE", "${finished.score}", TextPrimary)
                DebriefStatRow("WAVE REACHED", "${finished.waveReached} / ${finished.sector.maxWaves}", ElectricCyan)
                DebriefStatRow("HOSTILES DESTROYED", "${finished.kills}", HyperMagenta)
                DebriefStatRow("SALVAGE CREDITS", "+${finished.creditsEarned}", SolarGold)
                DebriefStatRow("DURATION", "${finished.durationSeconds}s", TextSecondary)
              }
            }

            Button(
              onClick = onRestartSortie,
              colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidBlack),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(52.dp).testTag("sortie_again_button"),
            ) {
              Icon(Icons.Filled.Replay, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("LAUNCH AGAIN", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
              onClick = onExitToCommand,
              border = BorderStroke(1.dp, VoidOutline),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("return_command_button"),
            ) {
              Text(
                "RETURN TO COMMAND",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DebriefStatRow(label: String, value: String, valueColor: Color) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = valueColor,
    )
  }
}
