package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PilotProfile(
  val userId: String = "",
  val callsign: String = "VANGUARD",
  val credits: Long = 0L,
  val highScore: Long = 0L,
  val bestWave: Long = 0L,
  val totalKills: Long = 0L,
  val runsCompleted: Long = 0L,
  val selectedShipId: String = ShipId.VALKYRIE.id,
  val unlockedShips: List<String> = listOf(ShipId.VALKYRIE.id),
  val hullLevel: Long = 0L,
  val weaponsLevel: Long = 0L,
  val thrustersLevel: Long = 0L,
  val magnetLevel: Long = 0L,
  val salvageLevel: Long = 0L,
  val soundEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val screenShakeEnabled: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun levelFor(module: HangarModule): Int =
    when (module) {
      HangarModule.HULL -> hullLevel.toInt()
      HangarModule.WEAPONS -> weaponsLevel.toInt()
      HangarModule.THRUSTERS -> thrustersLevel.toInt()
      HangarModule.MAGNET -> magnetLevel.toInt()
      HangarModule.SALVAGE -> salvageLevel.toInt()
    }
}

@Keep
@IgnoreExtraProperties
data class MissionRun(
  @DocumentId val id: String = "",
  val userId: String = "",
  val shipId: String = ShipId.VALKYRIE.id,
  val sectorId: String = SectorId.OUTER_RIM.id,
  val score: Long = 0L,
  val waveReached: Long = 1L,
  val kills: Long = 0L,
  val creditsEarned: Long = 0L,
  val durationSeconds: Long = 0L,
  val victory: Boolean = false,
  val weaponsSummary: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)
