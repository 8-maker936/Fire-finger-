package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameCatalog
import com.example.data.HangarModule
import com.example.data.PilotProfile
import com.example.data.StarfighterSpec
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.QuantumEmerald
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.VoidOutline
import com.example.ui.theme.VoidSurface
import com.example.ui.theme.VoidSurfaceElevated

@Composable
fun HangarScreen(
  profile: PilotProfile,
  isMutating: Boolean,
  onSelectOrUnlockShip: (StarfighterSpec) -> Unit,
  onUpgradeModule: (HangarModule) -> Unit,
) {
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
      // Orbital Hangar Header Banner
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(138.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(VoidSurface)
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_hangar_backdrop_1797236479028),
          contentDescription = "Orbital hangar bay",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(VoidBlack.copy(alpha = 0.25f), VoidBlack.copy(alpha = 0.9f))
                )
              )
        )
        Row(
          modifier = Modifier.fillMaxSize().padding(18.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          Column {
            Text(
              text = "ORBITAL HANGAR",
              style = MaterialTheme.typography.headlineLarge,
              color = TextPrimary,
            )
            Text(
              text = "Unlock starfighters & upgrade chassis systems",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
          Surface(
            color = VoidBlack.copy(alpha = 0.78f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.55f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.MonetizationOn,
                contentDescription = "Salvage credits",
                tint = SolarGold,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "${profile.credits}",
                style = MaterialTheme.typography.titleMedium,
                color = SolarGold,
              )
            }
          }
        }
      }

      // Starfighter Fleet
      Text(
        text = "STARFIGHTER FLEET",
        style = MaterialTheme.typography.labelLarge,
        color = TextSecondary,
      )

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GameCatalog.ships.forEach { spec ->
          val unlocked = profile.unlockedShips.contains(spec.shipId.id)
          val equipped = profile.selectedShipId == spec.shipId.id
          val canAfford = profile.credits >= spec.unlockCost

          Surface(
            color = if (equipped) VoidSurfaceElevated else VoidSurface,
            shape = RoundedCornerShape(18.dp),
            border =
              BorderStroke(
                width = if (equipped) 1.5.dp else 1.dp,
                color = if (equipped) spec.primaryColor else VoidOutline,
              ),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Surface(
                color = VoidBlack.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VoidOutline),
                modifier = Modifier.size(72.dp),
              ) {
                ShipPreviewCanvas(spec = spec, modifier = Modifier.fillMaxSize())
              }
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = spec.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                )
                Text(
                  text = spec.passivePerk,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
                Text(
                  text = "HP ${spec.baseHp} • DMG ${(spec.damageMultiplier * 100).toInt()}% • SPD ${spec.baseSpeed.toInt()}",
                  style = MaterialTheme.typography.labelSmall,
                  color = spec.primaryColor,
                )
              }

              when {
                equipped -> {
                  Surface(
                    color = QuantumEmerald.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, QuantumEmerald.copy(alpha = 0.6f)),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Equipped",
                        tint = QuantumEmerald,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text = "ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = QuantumEmerald,
                      )
                    }
                  }
                }
                unlocked -> {
                  OutlinedButton(
                    onClick = { onSelectOrUnlockShip(spec) },
                    enabled = !isMutating,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ElectricCyan),
                    modifier = Modifier.height(48.dp).testTag("equip_ship_${spec.shipId.id}"),
                  ) {
                    Text("EQUIP", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                  }
                }
                else -> {
                  Button(
                    onClick = { onSelectOrUnlockShip(spec) },
                    enabled = !isMutating && canAfford,
                    shape = RoundedCornerShape(12.dp),
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = SolarGold,
                        contentColor = VoidBlack,
                        disabledContainerColor = VoidSurfaceElevated,
                        disabledContentColor = TextSecondary,
                      ),
                    modifier = Modifier.height(48.dp).testTag("unlock_ship_${spec.shipId.id}"),
                  ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${spec.unlockCost}", style = MaterialTheme.typography.labelLarge)
                  }
                }
              }
            }
          }
        }
      }

      // Permanent Hangar Core Upgrades
      Text(
        text = "PERMANENT CORE UPGRADES",
        style = MaterialTheme.typography.labelLarge,
        color = TextSecondary,
      )

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HangarModule.entries.forEach { module ->
          val level = profile.levelFor(module)
          val maxed = level >= module.maxLevel
          val cost = module.costForNextLevel(level)
          val canAfford = profile.credits >= cost

          Surface(
            color = VoidSurfaceElevated,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, VoidOutline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = module.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                  )
                  Text(
                    text = "LV.$level/${module.maxLevel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                  )
                }
                Text(
                  text = module.subtitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
                // Segmented level pips
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                  repeat(module.maxLevel) { idx ->
                    Box(
                      modifier =
                        Modifier.weight(1f)
                          .height(5.dp)
                          .clip(RoundedCornerShape(3.dp))
                          .background(
                            if (idx < level) ElectricCyan else VoidBlack.copy(alpha = 0.65f)
                          )
                    )
                  }
                }
              }

              Button(
                onClick = { onUpgradeModule(module) },
                enabled = !isMutating && !maxed && canAfford,
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = VoidBlack,
                    disabledContainerColor = VoidSurface,
                    disabledContentColor = TextSecondary,
                  ),
                modifier = Modifier.height(48.dp).testTag("upgrade_${module.name.lowercase()}"),
              ) {
                if (maxed) {
                  Text("MAX", style = MaterialTheme.typography.labelLarge)
                } else {
                  Icon(Icons.Filled.Upgrade, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("$cost", style = MaterialTheme.typography.labelLarge)
                }
              }
            }
          }
        }
      }

      Spacer(Modifier.height(10.dp))
    }
  }
}
