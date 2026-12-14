package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.PassiveType
import com.example.data.SectorSpec
import com.example.data.StarfighterSpec
import com.example.data.WeaponType

enum class EnemyKind {
  DRONE,
  STRIKER,
  CRUISER,
  SNIPER,
  BOSS,
}

data class StarDot(
  var x: Float,
  var y: Float,
  val speed: Float,
  val radius: Float,
  val alpha: Float,
)

data class PlayerState(
  var x: Float,
  var y: Float,
  var vx: Float = 0f,
  var vy: Float = 0f,
  var angleRad: Float = -Math.PI.toFloat() / 2f,
  var hp: Float,
  var maxHp: Float,
  var invulnTimer: Float = 0f,
  var empCharge: Float = 1f, // 0..1
  var speedMultiplier: Float = 1f,
  var damageMultiplier: Float = 1f,
  var fireRateMultiplier: Float = 1f,
  var critChance: Float = 0.08f,
  var magnetRadius: Float = 160f,
  var xpBonusMultiplier: Float = 1f,
)

data class EnemyEntity(
  val id: Int,
  val kind: EnemyKind,
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  var radius: Float,
  var hp: Float,
  val maxHp: Float,
  val speed: Float,
  val damage: Float,
  val xpValue: Int,
  val scoreValue: Long,
  var fireCooldown: Float = 1.5f,
  var hitFlashTimer: Float = 0f,
  var angle: Float = 0f,
  var phaseTimer: Float = 0f,
)

data class PlayerProjectile(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  val radius: Float,
  val damage: Float,
  val color: Color,
  var life: Float,
  val homing: Boolean = false,
  val pierce: Int = 0,
  val isCrit: Boolean = false,
  var hitEnemyIds: MutableSet<Int> = mutableSetOf(),
)

data class EnemyProjectile(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  val radius: Float,
  val damage: Float,
  val color: Color,
  var life: Float,
)

data class XpShard(
  var x: Float,
  var y: Float,
  val xpAmount: Int,
  val creditAmount: Int,
  val color: Color,
  var magnetized: Boolean = false,
)

data class Particle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  val radius: Float,
  val color: Color,
  var life: Float,
  val maxLife: Float,
)

data class LightningBolt(
  val pointsX: FloatArray,
  val pointsY: FloatArray,
  var life: Float,
  val maxLife: Float,
  val color: Color,
)

data class IonBeam(
  val startX: Float,
  val startY: Float,
  val endX: Float,
  val endY: Float,
  var life: Float,
  val maxLife: Float,
  val color: Color,
)

data class ShockwaveRing(
  val x: Float,
  val y: Float,
  var radius: Float,
  val maxRadius: Float,
  val color: Color,
  var life: Float,
  val maxLife: Float,
)

data class FloatingNumber(
  var x: Float,
  var y: Float,
  val text: String,
  val color: Color,
  var life: Float,
  val maxLife: Float,
  val isCrit: Boolean = false,
)

sealed interface AugmentOption {
  val title: String
  val subtitle: String
  val tag: String
  val accent: Color

  data class WeaponUpgrade(
    val weapon: WeaponType,
    val nextRank: Int,
    override val title: String,
    override val subtitle: String,
    override val tag: String,
    override val accent: Color,
  ) : AugmentOption

  data class PassiveUpgrade(
    val passive: PassiveType,
    val nextRank: Int,
    override val title: String,
    override val subtitle: String,
    override val tag: String,
    override val accent: Color,
  ) : AugmentOption
}

data class CombatHudState(
  val hp: Int = 120,
  val maxHp: Int = 120,
  val wave: Int = 1,
  val maxWaves: Int = 9,
  val waveProgress: Float = 0f,
  val level: Int = 1,
  val xpProgress: Float = 0f,
  val score: Long = 0L,
  val combo: Int = 0,
  val comboMultiplier: Float = 1f,
  val kills: Int = 0,
  val creditsEarned: Long = 0L,
  val elapsedSeconds: Int = 0,
  val empCharge: Float = 1f,
  val bossName: String? = null,
  val bossHpRatio: Float = 0f,
  val activeWeapons: Map<WeaponType, Int> = emptyMap(),
  val bannerText: String? = null,
)

data class RunResultSummary(
  val ship: StarfighterSpec,
  val sector: SectorSpec,
  val score: Long,
  val waveReached: Int,
  val kills: Int,
  val creditsEarned: Long,
  val durationSeconds: Long,
  val victory: Boolean,
  val weaponsSummary: String,
)
