package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.GameCatalog
import com.example.data.MissionRun
import com.example.data.PilotProfile
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.QuantumEmerald
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidOutline
import com.example.ui.theme.VoidSurface
import com.example.ui.theme.VoidSurfaceElevated

@Composable
fun RecordsScreen(
  profile: PilotProfile,
  runsState: UiState<List<MissionRun>>,
  onDeleteRun: (String) -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier =
        Modifier.fillMaxSize()
          .widthIn(max = 640.dp)
          .align(Alignment.TopCenter),
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Text(
          text = "COMBAT TELEMETRY",
          style = MaterialTheme.typography.headlineLarge,
          color = TextPrimary,
        )
        Text(
          text = "Career milestones & recent sortie logs",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TelemetryCard(
              label = "HIGH SCORE",
              value = "${profile.highScore}",
              accent = ElectricCyan,
              modifier = Modifier.weight(1f),
            )
            TelemetryCard(
              label = "BEST WAVE",
              value = "${profile.bestWave}",
              accent = SolarGold,
              modifier = Modifier.weight(1f),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TelemetryCard(
              label = "TOTAL KILLS",
              value = "${profile.totalKills}",
              accent = HyperMagenta,
              modifier = Modifier.weight(1f),
            )
            TelemetryCard(
              label = "SORTIES",
              value = "${profile.runsCompleted}",
              accent = QuantumEmerald,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      item {
        Spacer(Modifier.height(4.dp))
        Text(
          text = "RECENT SORTIE LOGS",
          style = MaterialTheme.typography.labelLarge,
          color = TextSecondary,
        )
      }

      when (runsState) {
        is UiState.Loading -> {
          item {
            Box(
              modifier = Modifier.fillMaxWidth().padding(32.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(color = ElectricCyan)
            }
          }
        }
        is UiState.Error -> {
          item {
            Surface(
              color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = runsState.message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        }
        is UiState.Success -> {
          val runs = runsState.data
          if (runs.isEmpty()) {
            item {
              Surface(
                color = VoidSurfaceElevated,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, VoidOutline),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(28.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Explore,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(40.dp),
                  )
                  Text(
                    text = "No Sorties Logged Yet",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                  )
                  Text(
                    text = "Launch your first mission from Command to record combat scores and earn Salvage Credits.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                  )
                }
              }
            }
          } else {
            items(runs, key = { it.id }) { run ->
              RunLogCard(run = run, onDelete = { onDeleteRun(run.id) })
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TelemetryCard(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = VoidSurfaceElevated,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
      Text(text = value, style = MaterialTheme.typography.headlineMedium, color = accent)
    }
  }
}

@Composable
private fun RunLogCard(run: MissionRun, onDelete: () -> Unit) {
  val ship = GameCatalog.shipFor(run.shipId)
  val sector = GameCatalog.sectorFor(run.sectorId)
  val statusColor = if (run.victory) QuantumEmerald else HyperMagenta

  Surface(
    color = VoidSurface,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, VoidOutline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        color = statusColor.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
        modifier = Modifier.size(48.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector =
              if (run.victory) Icons.Filled.EmojiEvents else Icons.Filled.RocketLaunch,
            contentDescription = if (run.victory) "Victory" else "Sortie ended",
            tint = statusColor,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${run.score} PTS",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          Surface(
            color = statusColor.copy(alpha = 0.16f),
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = if (run.victory) "CLEARED" else "WAVE ${run.waveReached}",
              style = MaterialTheme.typography.labelSmall,
              color = statusColor,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = "${ship.name} • ${sector.threatLabel}",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
        Text(
          text = "${run.kills} kills • +${run.creditsEarned} CR • ${run.durationSeconds}s",
          style = MaterialTheme.typography.labelSmall,
          color = SolarGold,
        )
        if (run.weaponsSummary.isNotBlank()) {
          Text(
            text = run.weaponsSummary,
            style = MaterialTheme.typography.labelSmall,
            color = ElectricCyan,
          )
        }
      }

      IconButton(
        onClick = onDelete,
        modifier = Modifier.size(48.dp).testTag("delete_run_${run.id}"),
      ) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = "Delete mission log",
          tint = TextSecondary,
        )
      }
    }
  }
}
