package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PilotProfile
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.VoidOutline
import com.example.ui.theme.VoidSurface
import com.example.ui.theme.VoidSurfaceElevated

@Composable
fun PilotTab(
  profile: PilotProfile,
  userEmail: String?,
  isMutating: Boolean,
  onSavePreferences: (callsign: String, sound: Boolean, haptics: Boolean, shake: Boolean) -> Unit,
  onSignOut: () -> Unit,
) {
  var callsign by remember(profile.callsign) { mutableStateOf(profile.callsign) }
  var soundEnabled by remember(profile.soundEnabled) { mutableStateOf(profile.soundEnabled) }
  var hapticsEnabled by remember(profile.hapticsEnabled) { mutableStateOf(profile.hapticsEnabled) }
  var screenShakeEnabled by remember(profile.screenShakeEnabled) {
    mutableStateOf(profile.screenShakeEnabled)
  }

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
      Text(
        text = "PILOT PROFILE",
        style = MaterialTheme.typography.headlineLarge,
        color = TextPrimary,
      )
      Text(
        text = "Customize your callsign, combat audio, and cloud session",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )

      Surface(
        color = VoidSurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, VoidOutline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Filled.Badge, contentDescription = null, tint = ElectricCyan)
            Column {
              Text("IDENTITY & CALLSIGN", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
              if (!userEmail.isNullOrBlank()) {
                Text(userEmail, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
              }
            }
          }

          OutlinedTextField(
            value = callsign,
            onValueChange = { if (it.length <= 24) callsign = it },
            label = { Text("Pilot Callsign (max 24)") },
            singleLine = true,
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricCyan,
                unfocusedBorderColor = VoidOutline,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedLabelColor = ElectricCyan,
                unfocusedLabelColor = TextSecondary,
              ),
            modifier = Modifier.fillMaxWidth().testTag("callsign_input"),
          )

          PreferenceSwitchRow(
            icon = Icons.Filled.VolumeUp,
            title = "Synthesized Combat Audio",
            subtitle = "Procedural laser, arc, and explosion effects",
            checked = soundEnabled,
            onCheckedChange = { soundEnabled = it },
            testTag = "sound_toggle",
          )

          PreferenceSwitchRow(
            icon = Icons.Filled.Vibration,
            title = "Haptic Impact Pulses",
            subtitle = "Tactile feedback on EMP, level-ups, and boss waves",
            checked = hapticsEnabled,
            onCheckedChange = { hapticsEnabled = it },
            testTag = "haptics_toggle",
          )

          PreferenceSwitchRow(
            icon = Icons.Filled.Waves,
            title = "Screen Shake",
            subtitle = "Camera recoil on explosions and EMP overdrive",
            checked = screenShakeEnabled,
            onCheckedChange = { screenShakeEnabled = it },
            testTag = "shake_toggle",
          )

          Button(
            onClick = {
              onSavePreferences(callsign, soundEnabled, hapticsEnabled, screenShakeEnabled)
            },
            enabled = !isMutating && callsign.trim().isNotEmpty(),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = VoidBlack,
              ),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_preferences_button"),
          ) {
            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("SAVE PILOT SETTINGS", style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      Surface(
        color = VoidSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, VoidOutline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text("ACCOUNT SESSION", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
          OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = null,
              tint = CrimsonAlert,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = "SIGN OUT OF GOOGLE PILOT",
              style = MaterialTheme.typography.labelLarge,
              color = CrimsonAlert,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PreferenceSwitchRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(imageVector = icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
      Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = VoidBlack,
          checkedTrackColor = ElectricCyan,
          uncheckedTrackColor = VoidSurface,
          uncheckedBorderColor = VoidOutline,
        ),
      modifier = Modifier.testTag(testTag),
    )
  }
}
