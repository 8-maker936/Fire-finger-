package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameCatalog
import com.example.data.PilotProfile
import com.example.data.SectorId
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

@Composable
fun CommandScreen(
  profile: PilotProfile,
  selectedSectorId: SectorId,
  onSelectSector: (SectorId) -> Unit,
  onLaunchSortie: () -> Unit,
  onOpenHangar: () -> Unit,
) {
  val activeShip = GameCatalog.shipFor(profile.selectedShipId)
  val effectiveHp = activeShip.baseHp + profile.hullLevel.toInt() * 18
  val effectiveDmgPct =
    ((activeShip.damageMultiplier * (1f + profile.weaponsLevel.toInt() * 0.09f)) * 100).toInt()
  val effectiveSpeed =
    (activeShip.baseSpeed * (1f + profile.thrustersLevel.toInt() * 0.06f)).toInt()

  Box(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 18.dp, vertical = 14.dp)
          .widthIn(max = 640.dp)
          .align(Alignment.TopCenter),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Banner Card
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(VoidSurface)
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_void_hero_banner_1797236478264),
          contentDescription = "Voidbreaker battlefront banner",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors =
                    listOf(
                      VoidBlack.copy(alpha = 0.25f),
                      VoidBlack.copy(alpha = 0.9f),
                    )
                )
              )
        )
        Column(
          modifier = Modifier.fillMaxSize().padding(16.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = VoidBlack.copy(alpha = 0.72f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
            ) {
              Text(
                text = "PILOT: ${profile.callsign}",
                style = MaterialTheme.typography.labelMedium,
                color = ElectricCyan,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
            Surface(
              color = VoidBlack.copy(alpha = 0.72f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.5f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.MonetizationOn,
                  contentDescription = "Salvage credits",
                  tint = SolarGold,
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text = "${profile.credits}",
                  style = MaterialTheme.typography.labelMedium,
                  color = SolarGold,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
          ) {
            Column {
              Text(
                text = "COMMAND BRIDGE",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary,
              )
              Text(
                text = "Best Score ${profile.highScore}  •  Max Wave ${profile.bestWave}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
            }
            Icon(
              imageVector = Icons.Filled.EmojiEvents,
              contentDescription = null,
              tint = SolarGold,
              modifier = Modifier.size(28.dp),
            )
          }
        }
      }

      // Active Starfighter Loadout Card
      Surface(
        color = VoidSurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, activeShip.primaryColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Surface(
            color = VoidBlack.copy(alpha = 0.6f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, VoidOutline),
            modifier = Modifier.size(86.dp),
          ) {
            ShipPreviewCanvas(spec = activeShip, modifier = Modifier.fillMaxSize())
          }
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = activeShip.name,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
              )
              Text(
                text = "SWAP",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
                modifier =
                  Modifier.clickable(onClick = onOpenHangar)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("swap_ship_link"),
              )
            }
            Text(
              text = "${activeShip.role} • ${activeShip.startingWeapon.title}",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              MiniStatChip(Icons.Filled.Shield, "$effectiveHp", QuantumEmerald)
              MiniStatChip(Icons.Filled.Bolt, "$effectiveDmgPct%", ElectricCyan)
              MiniStatChip(Icons.Filled.Speed, "$effectiveSpeed", SolarGold)
            }
          }
        }
      }

      // Sector Selection
      Text(
        text = "SELECT DEPLOYMENT SECTOR",
        style = MaterialTheme.typography.labelLarge,
        color = TextSecondary,
      )

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GameCatalog.sectors.forEach { sector ->
          val selected = sector.sectorId == selectedSectorId
          Surface(
            color = if (selected) VoidSurfaceElevated else VoidSurface,
            shape = RoundedCornerShape(18.dp),
            border =
              BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) sector.accentColor else VoidOutline,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .clickable { onSelectSector(sector.sectorId) }
                .testTag("sector_card_${sector.sectorId.id}"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = sector.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                )
                Surface(
                  color = sector.accentColor.copy(alpha = 0.16f),
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, sector.accentColor.copy(alpha = 0.55f)),
                ) {
                  Text(
                    text = "${sector.threatLabel} • ${sector.creditMultiplier}x CREDITS",
                    style = MaterialTheme.typography.labelSmall,
                    color = sector.accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
              Text(
                text = sector.description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
          }
        }
      }

      // Primary Launch CTA
      Button(
        onClick = onLaunchSortie,
        shape = RoundedCornerShape(18.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = ElectricCyan,
            contentColor = VoidBlack,
          ),
        modifier =
          Modifier.fillMaxWidth()
            .height(58.dp)
            .testTag("launch_sortie_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.RocketLaunch,
          contentDescription = null,
          modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
          text = "LAUNCH SORTIE",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      }

      Spacer(Modifier.height(10.dp))
    }
  }
}

@Composable
private fun MiniStatChip(icon: ImageVector, value: String, color: Color) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
    Text(text = value, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
  }
}
