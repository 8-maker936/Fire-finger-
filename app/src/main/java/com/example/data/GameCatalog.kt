package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.QuantumEmerald
import com.example.ui.theme.SolarGold

enum class ShipId(val id: String) {
  VALKYRIE("valkyrie"),
  PHANTOM("phantom"),
  TITAN("titan");

  companion object {
    fun fromId(raw: String): ShipId = entries.firstOrNull { it.id == raw } ?: VALKYRIE
  }
}

enum class SectorId(val id: String) {
  OUTER_RIM("outer_rim"),
  NEBULA_RIFT("nebula_rift"),
  SINGULARITY_CORE("singularity_core");

  companion object {
    fun fromId(raw: String): SectorId = entries.firstOrNull { it.id == raw } ?: OUTER_RIM
  }
}

enum class WeaponType(val title: String, val accent: Color, val description: String) {
  PLASMA_REPEATER("Plasma Repeater", ElectricCyan, "Rapid twin-bolt directional cannons"),
  ARC_COIL("Arc Lightning Coil", Color(0xFF64E9FF), "High-voltage bolts that chain across targets"),
  ORBITAL_BLADES("Orbital Sawblades", HyperMagenta, "Spinning plasma rotors slicing nearby hostiles"),
  NOVA_MISSILES("Nova Seekers", SolarGold, "Homing micro-warheads with explosive blast radius"),
  ION_SWEEP("Ion Lance", QuantumEmerald, "Piercing high-energy beam sweeping the arena"),
}

enum class PassiveType(val title: String, val description: String) {
  OVERCLOCK("Weapon Overclock", "+14% fire rate & cooldown speed per rank"),
  REINFORCED_HULL("Nanite Plating", "+25 Max Hull & restores 30 HP immediately"),
  THRUST_BOOSTER("Ion Thrusters", "+12% flight speed & faster EMP charge"),
  CRIT_MATRIX("Targeting Matrix", "+12% weapon damage & +8% crit chance"),
  MAGNET_CORE("Quantum Tractor", "+35% shard pickup radius & +10% XP gain"),
}

enum class HangarModule(
  val title: String,
  val subtitle: String,
  val maxLevel: Int = 10,
  val baseCost: Long = 100L,
) {
  HULL("Hull Plating", "+18 Max Hull Integrity per level", 10, 100L),
  WEAPONS("Weapon Core", "+9% All Weapon Damage per level", 10, 120L),
  THRUSTERS("Vector Thrusters", "+6% Flight Speed & Agility per level", 10, 90L),
  MAGNET("Tractor Array", "+18% Shard Collection Radius per level", 10, 80L),
  SALVAGE("Salvage Rig", "+15% Credit Yield per level", 10, 110L);

  fun costForNextLevel(currentLevel: Int): Long = baseCost + (currentLevel * 75L)
}

data class StarfighterSpec(
  val shipId: ShipId,
  val name: String,
  val role: String,
  val unlockCost: Long,
  val baseHp: Int,
  val baseSpeed: Float,
  val damageMultiplier: Float,
  val startingWeapon: WeaponType,
  val passivePerk: String,
  val primaryColor: Color,
  val secondaryColor: Color,
)

data class SectorSpec(
  val sectorId: SectorId,
  val name: String,
  val threatLabel: String,
  val enemyHpScale: Float,
  val enemySpeedScale: Float,
  val spawnRateScale: Float,
  val creditMultiplier: Float,
  val maxWaves: Int,
  val accentColor: Color,
  val description: String,
)

object GameCatalog {
  val ships: List<StarfighterSpec> =
    listOf(
      StarfighterSpec(
        shipId = ShipId.VALKYRIE,
        name = "Valkyrie MK-IV",
        role = "Balanced Interceptor",
        unlockCost = 0L,
        baseHp = 120,
        baseSpeed = 520f,
        damageMultiplier = 1.0f,
        startingWeapon = WeaponType.PLASMA_REPEATER,
        passivePerk = "Balanced hull and twin plasma cannons",
        primaryColor = ElectricCyan,
        secondaryColor = HyperMagenta,
      ),
      StarfighterSpec(
        shipId = ShipId.PHANTOM,
        name = "Volt Phantom",
        role = "High-Speed Striker",
        unlockCost = 350L,
        baseHp = 95,
        baseSpeed = 610f,
        damageMultiplier = 1.15f,
        startingWeapon = WeaponType.ARC_COIL,
        passivePerk = "+15% weapon output & chain-lightning core",
        primaryColor = Color(0xFF72F2FF),
        secondaryColor = QuantumEmerald,
      ),
      StarfighterSpec(
        shipId = ShipId.TITAN,
        name = "Aegis Titan",
        role = "Heavy Siege Gunship",
        unlockCost = 650L,
        baseHp = 175,
        baseSpeed = 450f,
        damageMultiplier = 1.2f,
        startingWeapon = WeaponType.ORBITAL_BLADES,
        passivePerk = "Heavy armor + dual orbital plasma rotors",
        primaryColor = SolarGold,
        secondaryColor = HyperMagenta,
      ),
    )

  val sectors: List<SectorSpec> =
    listOf(
      SectorSpec(
        sectorId = SectorId.OUTER_RIM,
        name = "Sector 01 • Outer Rim",
        threatLabel = "STANDARD",
        enemyHpScale = 1.0f,
        enemySpeedScale = 1.0f,
        spawnRateScale = 1.0f,
        creditMultiplier = 1.0f,
        maxWaves = 9,
        accentColor = ElectricCyan,
        description = "Patrol drones & raider cruisers. Defeat the Wave 9 Dreadnought.",
      ),
      SectorSpec(
        sectorId = SectorId.NEBULA_RIFT,
        name = "Sector 02 • Nebula Rift",
        threatLabel = "VETERAN",
        enemyHpScale = 1.45f,
        enemySpeedScale = 1.14f,
        spawnRateScale = 1.2f,
        creditMultiplier = 1.6f,
        maxWaves = 9,
        accentColor = HyperMagenta,
        description = "Dense swarm waves & sniper arrays. +60% Salvage Credit yield.",
      ),
      SectorSpec(
        sectorId = SectorId.SINGULARITY_CORE,
        name = "Sector 03 • Singularity",
        threatLabel = "APEX",
        enemyHpScale = 2.0f,
        enemySpeedScale = 1.26f,
        spawnRateScale = 1.4f,
        creditMultiplier = 2.4f,
        maxWaves = 9,
        accentColor = SolarGold,
        description = "Relentless elite fleets & bullet storms. +140% Salvage Credits.",
      ),
    )

  fun shipFor(id: String): StarfighterSpec =
    ships.firstOrNull { it.shipId.id == id } ?: ships.first()

  fun sectorFor(id: String): SectorSpec =
    sectors.firstOrNull { it.sectorId.id == id } ?: sectors.first()
}
