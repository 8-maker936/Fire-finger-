package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.audio.SoundEngine
import com.example.data.PassiveType
import com.example.data.PilotProfile
import com.example.data.SectorSpec
import com.example.data.StarfighterSpec
import com.example.data.WeaponType
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.QuantumEmerald
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class ArenaEngine(
  private val ship: StarfighterSpec,
  private val sector: SectorSpec,
  private val profile: PilotProfile,
  private val soundEngine: SoundEngine,
  private val onHapticPulse: (heavy: Boolean) -> Unit,
) {
  var width: Float = 1080f
  var height: Float = 1920f
  private var initializedBounds = false

  private val rng = Random(System.currentTimeMillis())

  val player =
    PlayerState(
      x = 540f,
      y = 1200f,
      hp = (ship.baseHp + profile.hullLevel.toInt() * 18).toFloat(),
      maxHp = (ship.baseHp + profile.hullLevel.toInt() * 18).toFloat(),
      speedMultiplier = 1f + profile.thrustersLevel.toInt() * 0.06f,
      damageMultiplier = ship.damageMultiplier * (1f + profile.weaponsLevel.toInt() * 0.09f),
      magnetRadius = 175f * (1f + profile.magnetLevel.toInt() * 0.18f),
    )

  private val weapons = mutableMapOf(ship.startingWeapon to 1)
  private val passives = mutableMapOf<PassiveType, Int>()
  private val weaponTimers = mutableMapOf<WeaponType, Float>()

  private val stars = mutableListOf<StarDot>()
  private val enemies = mutableListOf<EnemyEntity>()
  private val playerProjectiles = mutableListOf<PlayerProjectile>()
  private val enemyProjectiles = mutableListOf<EnemyProjectile>()
  private val shards = mutableListOf<XpShard>()
  private val particles = mutableListOf<Particle>()
  private val lightningBolts = mutableListOf<LightningBolt>()
  private val ionBeams = mutableListOf<IonBeam>()
  private val rings = mutableListOf<ShockwaveRing>()
  val floatingNumbers = mutableListOf<FloatingNumber>()

  private var nextEnemyId = 1
  private var orbitalAngle = 0f
  private var orbitalHitCooldown = 0f

  private var wave = 1
  private var waveTimer = 0f
  private val waveDuration = 22f
  private var spawnTimer = 0.6f
  private var bossActive = false
  private var bossSpawnedForWave = 0

  private var xp = 0
  private var xpToNext = 35
  private var level = 1

  private var score = 0L
  private var kills = 0
  private var creditsEarned = 0L
  private var combo = 0
  private var comboTimer = 0f
  private var totalTime = 0f

  private var bannerText: String? = "WAVE 1 • ENGAGE"
  private var bannerTimer = 2.4f

  var screenShake = 0f
    private set

  // Joystick / drag vector normalized -1..1
  var moveInputX = 0f
  var moveInputY = 0f

  var pendingDraftOptions: List<AugmentOption>? = null
    private set

  var finishedSummary: RunResultSummary? = null
    private set

  fun ensureViewport(w: Float, h: Float) {
    if (w <= 0f || h <= 0f) return
    width = w
    height = h
    if (!initializedBounds) {
      initializedBounds = true
      player.x = w * 0.5f
      player.y = h * 0.66f
      stars.clear()
      repeat(85) {
        stars.add(
          StarDot(
            x = rng.nextFloat() * w,
            y = rng.nextFloat() * h,
            speed = 45f + rng.nextFloat() * 165f,
            radius = 1.1f + rng.nextFloat() * 2.2f,
            alpha = 0.25f + rng.nextFloat() * 0.65f,
          )
        )
      }
    } else {
      player.x = player.x.coerceIn(42f, w - 42f)
      player.y = player.y.coerceIn(110f, h - 120f)
    }
  }

  fun triggerEmp(): Boolean {
    if (player.empCharge < 1f || finishedSummary != null || pendingDraftOptions != null) {
      return false
    }
    player.empCharge = 0f
    player.invulnTimer = maxOf(player.invulnTimer, 1.5f)
    enemyProjectiles.clear()
    rings.add(
      ShockwaveRing(
        x = player.x,
        y = player.y,
        radius = 28f,
        maxRadius = maxOf(width, height) * 0.72f,
        color = ElectricCyan,
        life = 0.55f,
        maxLife = 0.55f,
      )
    )
    val empDmg = 95f * player.damageMultiplier
    val iterator = enemies.iterator()
    val defeated = mutableListOf<EnemyEntity>()
    while (iterator.hasNext()) {
      val e = iterator.next()
      val dx = e.x - player.x
      val dy = e.y - player.y
      val dist = hypot(dx, dy).coerceAtLeast(1f)
      if (dist < 620f) {
        e.hp -= empDmg
        e.hitFlashTimer = 0.2f
        val push = if (e.kind == EnemyKind.BOSS) 20f else 115f
        e.x += (dx / dist) * push
        e.y += (dy / dist) * push
        if (e.hp <= 0f) {
          defeated.add(e)
          iterator.remove()
        }
      }
    }
    defeated.forEach { handleEnemyKilled(it) }
    screenShake = if (profile.screenShakeEnabled) 22f else 0f
    soundEngine.playEmp()
    onHapticPulse(true)
    bannerText = "EMP OVERDRIVE DISCHARGED"
    bannerTimer = 1.6f
    return true
  }

  fun selectAugment(option: AugmentOption) {
    when (option) {
      is AugmentOption.WeaponUpgrade -> {
        weapons[option.weapon] = option.nextRank
      }
      is AugmentOption.PassiveUpgrade -> {
        passives[option.passive] = option.nextRank
        when (option.passive) {
          PassiveType.OVERCLOCK -> player.fireRateMultiplier += 0.14f
          PassiveType.REINFORCED_HULL -> {
            player.maxHp += 25f
            player.hp = min(player.maxHp, player.hp + 30f)
          }
          PassiveType.THRUST_BOOSTER -> player.speedMultiplier += 0.12f
          PassiveType.CRIT_MATRIX -> {
            player.damageMultiplier += 0.12f
            player.critChance = (player.critChance + 0.08f).coerceAtMost(0.65f)
          }
          PassiveType.MAGNET_CORE -> {
            player.magnetRadius *= 1.35f
            player.xpBonusMultiplier += 0.10f
          }
        }
      }
    }
    pendingDraftOptions = null
    player.invulnTimer = maxOf(player.invulnTimer, 0.8f)
  }

  fun buildResultSummary(victory: Boolean): RunResultSummary {
    val summaryText =
      weapons.entries.joinToString(" • ") { (w, lvl) -> "${w.title.substringBefore(' ')} Lv.$lvl" }
    return RunResultSummary(
      ship = ship,
      sector = sector,
      score = score,
      waveReached = wave,
      kills = kills,
      creditsEarned = creditsEarned,
      durationSeconds = totalTime.toLong().coerceAtLeast(1L),
      victory = victory,
      weaponsSummary = summaryText.take(160),
    )
  }

  fun step(dtRaw: Float) {
    if (finishedSummary != null || pendingDraftOptions != null) return
    val dt = dtRaw.coerceIn(0.001f, 0.05f)
    totalTime += dt

    if (screenShake > 0f) screenShake = (screenShake - dt * 55f).coerceAtLeast(0f)
    if (bannerTimer > 0f) {
      bannerTimer -= dt
      if (bannerTimer <= 0f) bannerText = null
    }
    if (comboTimer > 0f) {
      comboTimer -= dt
      if (comboTimer <= 0f) combo = 0
    }
    if (player.invulnTimer > 0f) player.invulnTimer = (player.invulnTimer - dt).coerceAtLeast(0f)
    val empChargeRate = 0.045f * (1f + (passives[PassiveType.THRUST_BOOSTER] ?: 0) * 0.15f)
    player.empCharge = (player.empCharge + dt * empChargeRate).coerceAtMost(1f)

    // Starfield
    for (s in stars) {
      s.y += s.speed * dt
      if (s.y > height + 8f) {
        s.y = -8f
        s.x = rng.nextFloat() * width
      }
    }

    // Player movement
    val moveSpeed = ship.baseSpeed * player.speedMultiplier
    val targetVx = moveInputX * moveSpeed
    val targetVy = moveInputY * moveSpeed
    player.vx += (targetVx - player.vx) * min(1f, dt * 16f)
    player.vy += (targetVy - player.vy) * min(1f, dt * 16f)
    player.x = (player.x + player.vx * dt).coerceIn(36f, width - 36f)
    player.y = (player.y + player.vy * dt).coerceIn(100f, height - 110f)
    if (hypot(player.vx, player.vy) > 40f) {
      player.angleRad = atan2(player.vy, player.vx)
    } else {
      player.angleRad = -PI.toFloat() / 2f
    }

    // Wave progression
    if (!bossActive) {
      waveTimer += dt
      if (wave % 3 == 0 && bossSpawnedForWave != wave) {
        spawnBoss(wave)
      } else if (waveTimer >= waveDuration) {
        wave++
        waveTimer = 0f
        bannerText =
          if (wave % 3 == 0) "WARNING • BOSS APPROACHING" else "WAVE $wave • THREAT ESCALATING"
        bannerTimer = 2.4f
      }
    }

    // Enemy spawning
    spawnTimer -= dt
    if (spawnTimer <= 0f && enemies.size < 42) {
      val baseInterval =
        (1.05f - wave * 0.06f).coerceAtLeast(0.32f) / sector.spawnRateScale
      spawnTimer = if (bossActive) baseInterval * 1.9f else baseInterval
      val batch = if (wave >= 5 && !bossActive) 2 else 1
      repeat(batch) { spawnEnemy() }
    }

    // Weapons firing
    updateWeapons(dt)
    updateProjectiles(dt)
    updateEnemies(dt)
    updateShards(dt)
    updateVisualEffects(dt)
  }

  private fun updateWeapons(dt: Float) {
    val fireScale = player.fireRateMultiplier

    // Plasma Repeater
    weapons[WeaponType.PLASMA_REPEATER]?.let { rank ->
      val t = (weaponTimers[WeaponType.PLASMA_REPEATER] ?: 0f) - dt
      if (t <= 0f) {
        weaponTimers[WeaponType.PLASMA_REPEATER] = (0.34f / (1f + rank * 0.1f)) / fireScale
        val target = nearestEnemy(player.x, player.y)
        val baseAngle =
          if (target != null) atan2(target.y - player.y, target.x - player.x)
          else -PI.toFloat() / 2f
        val count = when {
          rank >= 5 -> 5
          rank >= 3 -> 3
          rank >= 2 -> 2
          else -> 1
        }
        val spread = 0.14f
        val dmg = (19f + rank * 5f) * player.damageMultiplier
        for (i in 0 until count) {
          val offset = (i - (count - 1) / 2f) * spread
          val a = baseAngle + offset
          val isCrit = rng.nextFloat() < player.critChance
          playerProjectiles.add(
            PlayerProjectile(
              x = player.x + cos(a) * 20f,
              y = player.y + sin(a) * 20f,
              vx = cos(a) * 1120f,
              vy = sin(a) * 1120f,
              radius = if (isCrit) 9f else 7f,
              damage = if (isCrit) dmg * 1.75f else dmg,
              color = if (isCrit) SolarGold else ElectricCyan,
              life = 1.4f,
              pierce = if (rank >= 4) 1 else 0,
              isCrit = isCrit,
            )
          )
        }
        soundEngine.playLaser()
      } else {
        weaponTimers[WeaponType.PLASMA_REPEATER] = t
      }
    }

    // Arc Lightning Coil
    weapons[WeaponType.ARC_COIL]?.let { rank ->
      val t = (weaponTimers[WeaponType.ARC_COIL] ?: 0f) - dt
      if (t <= 0f) {
        weaponTimers[WeaponType.ARC_COIL] = (1.15f / (1f + rank * 0.08f)) / fireScale
        val chains = 2 + rank
        val hitIds = mutableSetOf<Int>()
        var curX = player.x
        var curY = player.y
        val ptsX = mutableListOf(curX)
        val ptsY = mutableListOf(curY)
        val baseDmg = (24f + rank * 9f) * player.damageMultiplier
        val killed = mutableListOf<EnemyEntity>()

        for (step in 0 until chains) {
          val next =
            enemies
              .filter { it.id !in hitIds && hypot(it.x - curX, it.y - curY) < 420f }
              .minByOrNull { hypot(it.x - curX, it.y - curY) } ?: break
          hitIds.add(next.id)
          ptsX.add((curX + next.x) * 0.5f + (rng.nextFloat() - 0.5f) * 34f)
          ptsY.add((curY + next.y) * 0.5f + (rng.nextFloat() - 0.5f) * 34f)
          ptsX.add(next.x)
          ptsY.add(next.y)
          val isCrit = rng.nextFloat() < player.critChance
          val dmg = if (isCrit) baseDmg * 1.65f else baseDmg
          next.hp -= dmg
          next.hitFlashTimer = 0.14f
          spawnDamageText(next.x, next.y - next.radius, dmg.toInt().toString(), isCrit)
          if (next.hp <= 0f) killed.add(next)
          curX = next.x
          curY = next.y
        }
        if (ptsX.size >= 2) {
          lightningBolts.add(
            LightningBolt(
              pointsX = ptsX.toFloatArray(),
              pointsY = ptsY.toFloatArray(),
              life = 0.22f,
              maxLife = 0.22f,
              color = Color(0xFF72F2FF),
            )
          )
          soundEngine.playArc()
        }
        if (killed.isNotEmpty()) {
          enemies.removeAll(killed.toSet())
          killed.forEach { handleEnemyKilled(it) }
        }
      } else {
        weaponTimers[WeaponType.ARC_COIL] = t
      }
    }

    // Orbital Sawblades
    weapons[WeaponType.ORBITAL_BLADES]?.let { rank ->
      orbitalAngle += dt * (3.3f + rank * 0.45f)
      orbitalHitCooldown -= dt
      val count = 1 + rank.coerceAtMost(4)
      val orbitRadius = 92f + rank * 7f
      val bladeRadius = 20f + rank * 2f

      // Shred enemy bullets touching blades
      val bulletIter = enemyProjectiles.iterator()
      while (bulletIter.hasNext()) {
        val b = bulletIter.next()
        var destroyed = false
        for (i in 0 until count) {
          val a = orbitalAngle + (2f * PI.toFloat() * i / count)
          val bx = player.x + cos(a) * orbitRadius
          val by = player.y + sin(a) * orbitRadius
          if (hypot(b.x - bx, b.y - by) < bladeRadius + b.radius) {
            destroyed = true
            break
          }
        }
        if (destroyed) bulletIter.remove()
      }

      if (orbitalHitCooldown <= 0f) {
        orbitalHitCooldown = 0.16f
        val dmg = (17f + rank * 7f) * player.damageMultiplier
        val killed = mutableListOf<EnemyEntity>()
        for (e in enemies) {
          var hit = false
          for (i in 0 until count) {
            val a = orbitalAngle + (2f * PI.toFloat() * i / count)
            val bx = player.x + cos(a) * orbitRadius
            val by = player.y + sin(a) * orbitRadius
            if (hypot(e.x - bx, e.y - by) < e.radius + bladeRadius) {
              hit = true
              break
            }
          }
          if (hit) {
            e.hp -= dmg
            e.hitFlashTimer = 0.1f
            spawnDamageText(e.x, e.y - e.radius, dmg.toInt().toString(), false)
            if (e.hp <= 0f) killed.add(e)
          }
        }
        if (killed.isNotEmpty()) {
          enemies.removeAll(killed.toSet())
          killed.forEach { handleEnemyKilled(it) }
        }
      }
    }

    // Nova Homing Missiles
    weapons[WeaponType.NOVA_MISSILES]?.let { rank ->
      val t = (weaponTimers[WeaponType.NOVA_MISSILES] ?: 0f) - dt
      if (t <= 0f && enemies.isNotEmpty()) {
        weaponTimers[WeaponType.NOVA_MISSILES] = (1.55f / (1f + rank * 0.08f)) / fireScale
        val count = 1 + (rank / 2)
        val dmg = (36f + rank * 12f) * player.damageMultiplier
        for (i in 0 until count) {
          val a = -PI.toFloat() / 2f + (i - (count - 1) / 2f) * 0.65f
          playerProjectiles.add(
            PlayerProjectile(
              x = player.x,
              y = player.y,
              vx = cos(a) * 580f,
              vy = sin(a) * 580f,
              radius = 10f,
              damage = dmg,
              color = SolarGold,
              life = 2.6f,
              homing = true,
              isCrit = false,
            )
          )
        }
      } else {
        weaponTimers[WeaponType.NOVA_MISSILES] = t
      }
    }

    // Ion Lance Sweep
    weapons[WeaponType.ION_SWEEP]?.let { rank ->
      val t = (weaponTimers[WeaponType.ION_SWEEP] ?: 0f) - dt
      if (t <= 0f && enemies.isNotEmpty()) {
        weaponTimers[WeaponType.ION_SWEEP] = (2.3f / (1f + rank * 0.08f)) / fireScale
        val target = nearestEnemy(player.x, player.y)
        val a =
          if (target != null) atan2(target.y - player.y, target.x - player.x)
          else -PI.toFloat() / 2f
        val endX = player.x + cos(a) * 1400f
        val endY = player.y + sin(a) * 1400f
        ionBeams.add(IonBeam(player.x, player.y, endX, endY, 0.28f, 0.28f, QuantumEmerald))

        val dmg = (48f + rank * 18f) * player.damageMultiplier
        val beamHalfWidth = 28f + rank * 4f
        val killed = mutableListOf<EnemyEntity>()
        for (e in enemies) {
          val dist = distancePointToSegment(e.x, e.y, player.x, player.y, endX, endY)
          if (dist <= e.radius + beamHalfWidth) {
            val isCrit = rng.nextFloat() < player.critChance
            val finalDmg = if (isCrit) dmg * 1.6f else dmg
            e.hp -= finalDmg
            e.hitFlashTimer = 0.16f
            spawnDamageText(e.x, e.y - e.radius, finalDmg.toInt().toString(), isCrit)
            if (e.hp <= 0f) killed.add(e)
          }
        }
        if (killed.isNotEmpty()) {
          enemies.removeAll(killed.toSet())
          killed.forEach { handleEnemyKilled(it) }
        }
        soundEngine.playArc()
      } else {
        weaponTimers[WeaponType.ION_SWEEP] = t
      }
    }
  }

  private fun updateProjectiles(dt: Float) {
    val killed = mutableListOf<EnemyEntity>()
    val iter = playerProjectiles.iterator()
    while (iter.hasNext()) {
      val p = iter.next()
      p.life -= dt
      if (p.life <= 0f) {
        iter.remove()
        continue
      }
      if (p.homing && enemies.isNotEmpty()) {
        val target = nearestEnemy(p.x, p.y)
        if (target != null) {
          val desired = atan2(target.y - p.y, target.x - p.x)
          val speed = hypot(p.vx, p.vy).coerceAtLeast(520f)
          val current = atan2(p.vy, p.vx)
          var diff = desired - current
          while (diff > PI) diff -= (2 * PI).toFloat()
          while (diff < -PI) diff += (2 * PI).toFloat()
          val nextAngle = current + diff.coerceIn(-dt * 7.5f, dt * 7.5f)
          p.vx = cos(nextAngle) * speed
          p.vy = sin(nextAngle) * speed
        }
      }
      p.x += p.vx * dt
      p.y += p.vy * dt

      if (p.x < -80f || p.x > width + 80f || p.y < -80f || p.y > height + 80f) {
        iter.remove()
        continue
      }

      var consumed = false
      for (e in enemies) {
        if (e.id in p.hitEnemyIds || e.hp <= 0f) continue
        if (hypot(e.x - p.x, e.y - p.y) <= e.radius + p.radius) {
          p.hitEnemyIds.add(e.id)
          e.hp -= p.damage
          e.hitFlashTimer = 0.12f
          spawnDamageText(e.x, e.y - e.radius, p.damage.toInt().toString(), p.isCrit)
          spawnBurst(p.x, p.y, p.color, 5, 180f)

          if (p.homing) {
            rings.add(ShockwaveRing(p.x, p.y, 12f, 95f, SolarGold, 0.22f, 0.22f))
            for (other in enemies) {
              if (other.id != e.id && hypot(other.x - p.x, other.y - p.y) < 95f) {
                other.hp -= p.damage * 0.55f
                other.hitFlashTimer = 0.1f
                if (other.hp <= 0f) killed.add(other)
              }
            }
          }

          if (e.hp <= 0f) killed.add(e)
          if (p.hitEnemyIds.size > p.pierce) {
            consumed = true
            break
          }
        }
      }
      if (consumed) iter.remove()
    }

    if (killed.isNotEmpty()) {
      val unique = killed.toSet()
      enemies.removeAll(unique)
      unique.forEach { handleEnemyKilled(it) }
    }

    // Enemy projectiles
    val epIter = enemyProjectiles.iterator()
    while (epIter.hasNext()) {
      val ep = epIter.next()
      ep.life -= dt
      ep.x += ep.vx * dt
      ep.y += ep.vy * dt
      if (ep.life <= 0f || ep.x < -60f || ep.x > width + 60f || ep.y < -60f || ep.y > height + 60f) {
        epIter.remove()
        continue
      }
      if (hypot(ep.x - player.x, ep.y - player.y) < ep.radius + 18f) {
        damagePlayer(ep.damage)
        epIter.remove()
      }
    }
  }

  private fun updateEnemies(dt: Float) {
    val iter = enemies.iterator()
    while (iter.hasNext()) {
      val e = iter.next()
      if (e.hitFlashTimer > 0f) e.hitFlashTimer = (e.hitFlashTimer - dt).coerceAtLeast(0f)
      val dx = player.x - e.x
      val dy = player.y - e.y
      val dist = hypot(dx, dy).coerceAtLeast(1f)
      e.angle = atan2(dy, dx)

      when (e.kind) {
        EnemyKind.DRONE,
        EnemyKind.STRIKER,
        EnemyKind.CRUISER -> {
          e.x += (dx / dist) * e.speed * dt
          e.y += (dy / dist) * e.speed * dt
        }
        EnemyKind.SNIPER -> {
          if (dist > 340f) {
            e.x += (dx / dist) * e.speed * dt
            e.y += (dy / dist) * e.speed * dt
          } else if (dist < 220f) {
            e.x -= (dx / dist) * e.speed * 0.7f * dt
            e.y -= (dy / dist) * e.speed * 0.7f * dt
          }
          e.fireCooldown -= dt
          if (e.fireCooldown <= 0f) {
            e.fireCooldown = 2.3f
            val a = atan2(dy, dx)
            enemyProjectiles.add(
              EnemyProjectile(
                x = e.x,
                y = e.y,
                vx = cos(a) * 430f,
                vy = sin(a) * 430f,
                radius = 9f,
                damage = e.damage,
                color = HyperMagenta,
                life = 3.5f,
              )
            )
          }
        }
        EnemyKind.BOSS -> {
          e.phaseTimer += dt
          val targetY = height * 0.24f
          val swayX = width * 0.5f + sin(e.phaseTimer * 0.9f) * (width * 0.28f)
          e.x += (swayX - e.x) * min(1f, dt * 1.8f)
          e.y += (targetY - e.y) * min(1f, dt * 1.8f)

          e.fireCooldown -= dt
          if (e.fireCooldown <= 0f) {
            val enraged = e.hp < e.maxHp * 0.5f
            e.fireCooldown = if (enraged) 1.15f else 1.6f
            val spokes = if (enraged) 12 else 8
            val spinOffset = e.phaseTimer * 1.1f
            for (i in 0 until spokes) {
              val a = spinOffset + (2f * PI.toFloat() * i / spokes)
              enemyProjectiles.add(
                EnemyProjectile(
                  x = e.x,
                  y = e.y,
                  vx = cos(a) * 320f,
                  vy = sin(a) * 320f,
                  radius = 10f,
                  damage = e.damage,
                  color = if (enraged) CrimsonAlert else HyperMagenta,
                  life = 4.5f,
                )
              )
            }
          }
        }
      }

      if (hypot(e.x - player.x, e.y - player.y) < e.radius + 20f) {
        damagePlayer(e.damage)
      }
    }
  }

  private fun updateShards(dt: Float) {
    val iter = shards.iterator()
    while (iter.hasNext()) {
      val s = iter.next()
      val dx = player.x - s.x
      val dy = player.y - s.y
      val dist = hypot(dx, dy).coerceAtLeast(1f)
      if (dist < player.magnetRadius) s.magnetized = true
      if (s.magnetized) {
        val pullSpeed = 760f
        s.x += (dx / dist) * pullSpeed * dt
        s.y += (dy / dist) * pullSpeed * dt
      }
      if (dist < 30f) {
        val gainedXp = (s.xpAmount * player.xpBonusMultiplier).toInt().coerceAtLeast(1)
        xp += gainedXp
        creditsEarned += s.creditAmount
        soundEngine.playShard()
        iter.remove()
        if (xp >= xpToNext) {
          xp -= xpToNext
          level++
          xpToNext = (xpToNext * 1.32f + 16).toInt()
          soundEngine.playLevelUp()
          onHapticPulse(false)
          pendingDraftOptions = generateDraftOptions()
          break
        }
      }
    }
  }

  private fun updateVisualEffects(dt: Float) {
    val pIter = particles.iterator()
    while (pIter.hasNext()) {
      val p = pIter.next()
      p.life -= dt
      p.x += p.vx * dt
      p.y += p.vy * dt
      p.vx *= 0.94f
      p.vy *= 0.94f
      if (p.life <= 0f) pIter.remove()
    }

    val lIter = lightningBolts.iterator()
    while (lIter.hasNext()) {
      val l = lIter.next()
      l.life -= dt
      if (l.life <= 0f) lIter.remove()
    }

    val bIter = ionBeams.iterator()
    while (bIter.hasNext()) {
      val b = bIter.next()
      b.life -= dt
      if (b.life <= 0f) bIter.remove()
    }

    val rIter = rings.iterator()
    while (rIter.hasNext()) {
      val r = rIter.next()
      r.life -= dt
      val t = 1f - (r.life / r.maxLife).coerceIn(0f, 1f)
      r.radius = r.maxRadius * t
      if (r.life <= 0f) rIter.remove()
    }

    val fIter = floatingNumbers.iterator()
    while (fIter.hasNext()) {
      val f = fIter.next()
      f.life -= dt
      f.y -= 55f * dt
      if (f.life <= 0f) fIter.remove()
    }
  }

  private fun damagePlayer(amount: Float) {
    if (player.invulnTimer > 0f || finishedSummary != null) return
    player.hp = (player.hp - amount).coerceAtLeast(0f)
    player.invulnTimer = 0.65f
    combo = 0
    screenShake = if (profile.screenShakeEnabled) 18f else 0f
    soundEngine.playHit()
    onHapticPulse(true)
    spawnBurst(player.x, player.y, CrimsonAlert, 12, 260f)
    if (player.hp <= 0f) {
      finishedSummary = buildResultSummary(victory = false)
    }
  }

  private fun handleEnemyKilled(e: EnemyEntity) {
    kills++
    combo++
    comboTimer = 3.2f
    val mult = (1f + (combo / 12f)).coerceAtMost(3.5f)
    score += (e.scoreValue * mult).toLong()
    player.empCharge = (player.empCharge + if (e.kind == EnemyKind.BOSS) 0.5f else 0.035f).coerceAtMost(1f)

    val salvageMult = sector.creditMultiplier * (1f + profile.salvageLevel.toInt() * 0.15f)
    val baseCredit =
      when (e.kind) {
        EnemyKind.BOSS -> 65
        EnemyKind.CRUISER -> 5
        EnemyKind.SNIPER -> 4
        EnemyKind.STRIKER -> 2
        EnemyKind.DRONE -> 1
      }
    val creditDrop = (baseCredit * salvageMult).toInt().coerceAtLeast(1)

    if (e.kind == EnemyKind.BOSS) {
      bossActive = false
      soundEngine.playBossExplosion()
      onHapticPulse(true)
      screenShake = if (profile.screenShakeEnabled) 30f else 0f
      rings.add(ShockwaveRing(e.x, e.y, 20f, 380f, SolarGold, 0.5f, 0.5f))
      spawnBurst(e.x, e.y, SolarGold, 36, 420f)
      repeat(10) {
        shards.add(
          XpShard(
            x = e.x + (rng.nextFloat() - 0.5f) * 90f,
            y = e.y + (rng.nextFloat() - 0.5f) * 90f,
            xpAmount = e.xpValue / 10,
            creditAmount = creditDrop / 10 + 1,
            color = SolarGold,
            magnetized = true,
          )
        )
      }
      if (wave >= sector.maxWaves) {
        finishedSummary = buildResultSummary(victory = true)
      } else {
        wave++
        waveTimer = 0f
        bannerText = "BOSS SHATTERED • WAVE $wave"
        bannerTimer = 2.4f
      }
    } else {
      val burstColor =
        when (e.kind) {
          EnemyKind.CRUISER -> SolarGold
          EnemyKind.SNIPER -> HyperMagenta
          EnemyKind.STRIKER -> CrimsonAlert
          else -> ElectricCyan
        }
      spawnBurst(e.x, e.y, burstColor, 10, 220f)
      shards.add(
        XpShard(
          x = e.x,
          y = e.y,
          xpAmount = e.xpValue,
          creditAmount = creditDrop,
          color = if (e.kind == EnemyKind.CRUISER) SolarGold else QuantumEmerald,
        )
      )
    }
  }

  private fun spawnEnemy() {
    val edge = rng.nextInt(4)
    val (sx, sy) =
      when (edge) {
        0 -> rng.nextFloat() * width to -40f
        1 -> width + 40f to rng.nextFloat() * height * 0.7f
        2 -> -40f to rng.nextFloat() * height * 0.7f
        else -> rng.nextFloat() * width to height + 40f
      }

    val roll = rng.nextFloat()
    val kind =
      when {
        wave >= 4 && roll < 0.14f -> EnemyKind.CRUISER
        wave >= 3 && roll < 0.30f -> EnemyKind.SNIPER
        wave >= 2 && roll < 0.58f -> EnemyKind.STRIKER
        else -> EnemyKind.DRONE
      }

    val waveScale = 1f + (wave - 1) * 0.24f
    val hpMult = sector.enemyHpScale * waveScale
    val spdMult = sector.enemySpeedScale

    data class EnemyBlueprint(
      val radius: Float,
      val baseHp: Float,
      val baseSpeed: Float,
      val dmg: Float,
      val xpVal: Int,
      val pts: Long,
    )

    val bp =
      when (kind) {
        EnemyKind.DRONE -> EnemyBlueprint(18f, 24f, 195f, 10f, 6, 40L)
        EnemyKind.STRIKER -> EnemyBlueprint(21f, 38f, 265f, 14f, 9, 75L)
        EnemyKind.CRUISER -> EnemyBlueprint(32f, 115f, 125f, 22f, 18, 160L)
        EnemyKind.SNIPER -> EnemyBlueprint(22f, 44f, 160f, 16f, 12, 110L)
        EnemyKind.BOSS -> EnemyBlueprint(64f, 900f, 110f, 24f, 120, 1500L)
      }

    enemies.add(
      EnemyEntity(
        id = nextEnemyId++,
        kind = kind,
        x = sx,
        y = sy,
        vx = 0f,
        vy = 0f,
        radius = bp.radius,
        hp = bp.baseHp * hpMult,
        maxHp = bp.baseHp * hpMult,
        speed = bp.baseSpeed * spdMult,
        damage = bp.dmg,
        xpValue = bp.xpVal,
        scoreValue = bp.pts,
      )
    )
  }

  private fun spawnBoss(forWave: Int) {
    bossActive = true
    bossSpawnedForWave = forWave
    val hp = (850f + forWave * 420f) * sector.enemyHpScale
    enemies.add(
      EnemyEntity(
        id = nextEnemyId++,
        kind = EnemyKind.BOSS,
        x = width * 0.5f,
        y = -90f,
        vx = 0f,
        vy = 0f,
        radius = 62f,
        hp = hp,
        maxHp = hp,
        speed = 120f,
        damage = 22f,
        xpValue = 120,
        scoreValue = 2000L * (forWave / 3),
      )
    )
    soundEngine.playEmp()
    onHapticPulse(true)
    bannerText = "SECTOR BOSS: ${bossTitleForWave(forWave)}"
    bannerTimer = 3.0f
  }

  private fun bossTitleForWave(w: Int): String =
    when {
      w <= 3 -> "LEVIATHAN DREADNOUGHT"
      w <= 6 -> "VOID SERAPH"
      else -> "SINGULARITY WARDEN"
    }

  private fun generateDraftOptions(): List<AugmentOption> {
    val pool = mutableListOf<AugmentOption>()
    for (w in WeaponType.entries) {
      val current = weapons[w] ?: 0
      if (current in 1..4) {
        pool.add(
          AugmentOption.WeaponUpgrade(
            weapon = w,
            nextRank = current + 1,
            title = "${w.title} Lv.${current + 1}",
            subtitle = "Upgrade weapon damage, projectiles & cadence",
            tag = "WEAPON UPGRADE",
            accent = w.accent,
          )
        )
      } else if (current == 0 && weapons.size < 4) {
        pool.add(
          AugmentOption.WeaponUpgrade(
            weapon = w,
            nextRank = 1,
            title = "Install ${w.title}",
            subtitle = w.description,
            tag = "NEW SYSTEM",
            accent = w.accent,
          )
        )
      }
    }
    for (p in PassiveType.entries) {
      val current = passives[p] ?: 0
      if (current < 5) {
        pool.add(
          AugmentOption.PassiveUpgrade(
            passive = p,
            nextRank = current + 1,
            title = "${p.title} Lv.${current + 1}",
            subtitle = p.description,
            tag = "CORE AUGMENT",
            accent = QuantumEmerald,
          )
        )
      }
    }
    return pool.shuffled(rng).take(3)
  }

  private fun nearestEnemy(x: Float, y: Float): EnemyEntity? =
    enemies.minByOrNull { hypot(it.x - x, it.y - y) }

  private fun spawnBurst(x: Float, y: Float, color: Color, count: Int, maxSpeed: Float) {
    if (particles.size > 180) return
    repeat(count) {
      val a = rng.nextFloat() * 2f * PI.toFloat()
      val sp = 60f + rng.nextFloat() * maxSpeed
      val life = 0.25f + rng.nextFloat() * 0.35f
      particles.add(
        Particle(
          x = x,
          y = y,
          vx = cos(a) * sp,
          vy = sin(a) * sp,
          radius = 2.5f + rng.nextFloat() * 3.5f,
          color = color,
          life = life,
          maxLife = life,
        )
      )
    }
  }

  private fun spawnDamageText(x: Float, y: Float, text: String, isCrit: Boolean) {
    if (floatingNumbers.size > 28) return
    floatingNumbers.add(
      FloatingNumber(
        x = x + (rng.nextFloat() - 0.5f) * 20f,
        y = y,
        text = if (isCrit) "$text!" else text,
        color = if (isCrit) SolarGold else TextPrimary,
        life = 0.55f,
        maxLife = 0.55f,
        isCrit = isCrit,
      )
    )
  }

  private fun distancePointToSegment(
    px: Float,
    py: Float,
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
  ): Float {
    val l2 = (x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1)
    if (l2 == 0f) return hypot(px - x1, py - y1)
    val t = (((px - x1) * (x2 - x1) + (py - y1) * (y2 - y1)) / l2).coerceIn(0f, 1f)
    val projX = x1 + t * (x2 - x1)
    val projY = y1 + t * (y2 - y1)
    return hypot(px - projX, py - projY)
  }

  fun hudSnapshot(): CombatHudState {
    val boss = enemies.firstOrNull { it.kind == EnemyKind.BOSS }
    return CombatHudState(
      hp = player.hp.toInt(),
      maxHp = player.maxHp.toInt(),
      wave = wave,
      maxWaves = sector.maxWaves,
      waveProgress = if (bossActive) 1f else (waveTimer / waveDuration).coerceIn(0f, 1f),
      level = level,
      xpProgress = (xp.toFloat() / xpToNext.toFloat()).coerceIn(0f, 1f),
      score = score,
      combo = combo,
      comboMultiplier = (1f + (combo / 12f)).coerceAtMost(3.5f),
      kills = kills,
      creditsEarned = creditsEarned,
      elapsedSeconds = totalTime.toInt(),
      empCharge = player.empCharge,
      bossName = if (boss != null) bossTitleForWave(wave) else null,
      bossHpRatio = if (boss != null) (boss.hp / boss.maxHp).coerceIn(0f, 1f) else 0f,
      activeWeapons = weapons.toMap(),
      bannerText = bannerText,
    )
  }

  fun draw(scope: DrawScope) {
    with(scope) {
      drawRect(color = VoidBlack, size = size)

      // Ambient nebula glow
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(sector.accentColor.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.35f),
            radius = size.width * 0.85f,
          ),
        radius = size.width * 0.85f,
        center = Offset(size.width * 0.5f, size.height * 0.35f),
      )

      // Starfield
      for (s in stars) {
        drawCircle(
          color = Color.White.copy(alpha = s.alpha),
          radius = s.radius,
          center = Offset(s.x, s.y),
        )
      }

      // Shockwave rings
      for (r in rings) {
        val alpha = (r.life / r.maxLife).coerceIn(0f, 1f)
        drawCircle(
          color = r.color.copy(alpha = alpha * 0.7f),
          radius = r.radius,
          center = Offset(r.x, r.y),
          style = Stroke(width = 6f * alpha + 2f),
        )
      }

      // Ion beams
      for (b in ionBeams) {
        val alpha = (b.life / b.maxLife).coerceIn(0f, 1f)
        drawLine(
          color = b.color.copy(alpha = alpha * 0.35f),
          start = Offset(b.startX, b.startY),
          end = Offset(b.endX, b.endY),
          strokeWidth = 34f * alpha,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = Color.White.copy(alpha = alpha * 0.9f),
          start = Offset(b.startX, b.startY),
          end = Offset(b.endX, b.endY),
          strokeWidth = 8f * alpha,
          cap = StrokeCap.Round,
        )
      }

      // XP Shards
      for (s in shards) {
        drawCircle(color = s.color.copy(alpha = 0.25f), radius = 12f, center = Offset(s.x, s.y))
        drawCircle(color = s.color, radius = 5.5f, center = Offset(s.x, s.y))
      }

      // Enemies
      for (e in enemies) {
        drawEnemy(e)
      }

      // Lightning arcs
      for (bolt in lightningBolts) {
        val alpha = (bolt.life / bolt.maxLife).coerceIn(0f, 1f)
        for (i in 0 until bolt.pointsX.size - 1) {
          drawLine(
            color = bolt.color.copy(alpha = alpha),
            start = Offset(bolt.pointsX[i], bolt.pointsY[i]),
            end = Offset(bolt.pointsX[i + 1], bolt.pointsY[i + 1]),
            strokeWidth = 4.5f,
            cap = StrokeCap.Round,
          )
        }
      }

      // Player projectiles
      for (p in playerProjectiles) {
        drawCircle(color = p.color.copy(alpha = 0.28f), radius = p.radius * 1.8f, center = Offset(p.x, p.y))
        drawCircle(color = p.color, radius = p.radius, center = Offset(p.x, p.y))
      }

      // Enemy projectiles
      for (ep in enemyProjectiles) {
        drawCircle(color = ep.color.copy(alpha = 0.32f), radius = ep.radius * 1.7f, center = Offset(ep.x, ep.y))
        drawCircle(color = Color.White, radius = ep.radius * 0.55f, center = Offset(ep.x, ep.y))
      }

      // Orbital sawblades
      weapons[WeaponType.ORBITAL_BLADES]?.let { rank ->
        val count = 1 + rank.coerceAtMost(4)
        val orbitRadius = 92f + rank * 7f
        for (i in 0 until count) {
          val a = orbitalAngle + (2f * PI.toFloat() * i / count)
          val bx = player.x + cos(a) * orbitRadius
          val by = player.y + sin(a) * orbitRadius
          drawCircle(color = HyperMagenta.copy(alpha = 0.3f), radius = 22f, center = Offset(bx, by))
          rotate(degrees = (orbitalAngle * 180f / PI.toFloat()) * 4f, pivot = Offset(bx, by)) {
            drawRect(
              color = SolarGold,
              topLeft = Offset(bx - 12f, by - 12f),
              size = Size(24f, 24f),
              style = Stroke(width = 3.5f),
            )
          }
        }
      }

      // Player ship
      drawPlayerShip()

      // Particles
      for (pt in particles) {
        val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
        drawCircle(
          color = pt.color.copy(alpha = alpha),
          radius = pt.radius * alpha,
          center = Offset(pt.x, pt.y),
        )
      }
    }
  }

  private fun DrawScope.drawPlayerShip() {
    val blink = player.invulnTimer > 0f && ((player.invulnTimer * 18f).toInt() % 2 == 0)
    val mainColor = if (blink) Color.White else ship.primaryColor

    // Magnet aura ring
    drawCircle(
      color = ElectricCyan.copy(alpha = 0.08f),
      radius = player.magnetRadius,
      center = Offset(player.x, player.y),
      style = Stroke(width = 1.5f),
    )

    val deg = player.angleRad * (180f / PI.toFloat()) + 90f
    rotate(degrees = deg, pivot = Offset(player.x, player.y)) {
      // Thruster flame
      drawCircle(
        color = ship.secondaryColor.copy(alpha = 0.65f),
        radius = 10f + (sin(totalTime * 35f) * 3f),
        center = Offset(player.x, player.y + 24f),
      )
      val hull =
        Path().apply {
          moveTo(player.x, player.y - 28f)
          lineTo(player.x + 22f, player.y + 18f)
          lineTo(player.x + 8f, player.y + 12f)
          lineTo(player.x, player.y + 20f)
          lineTo(player.x - 8f, player.y + 12f)
          lineTo(player.x - 22f, player.y + 18f)
          close()
        }
      drawPath(hull, color = mainColor)
      drawPath(hull, color = Color.White.copy(alpha = 0.7f), style = Stroke(width = 2.5f))
      drawCircle(color = ship.secondaryColor, radius = 5.5f, center = Offset(player.x, player.y - 4f))
    }
  }

  private fun DrawScope.drawEnemy(e: EnemyEntity) {
    val flash = e.hitFlashTimer > 0f
    val color =
      when {
        flash -> Color.White
        e.kind == EnemyKind.BOSS -> CrimsonAlert
        e.kind == EnemyKind.CRUISER -> SolarGold
        e.kind == EnemyKind.SNIPER -> HyperMagenta
        e.kind == EnemyKind.STRIKER -> Color(0xFFFF6B6B)
        else -> Color(0xFF4BE3FF)
      }

    if (e.kind == EnemyKind.BOSS) {
      drawCircle(color = CrimsonAlert.copy(alpha = 0.18f), radius = e.radius * 1.45f, center = Offset(e.x, e.y))
      rotate(degrees = e.phaseTimer * 40f, pivot = Offset(e.x, e.y)) {
        drawRect(
          color = color,
          topLeft = Offset(e.x - e.radius * 0.78f, e.y - e.radius * 0.78f),
          size = Size(e.radius * 1.56f, e.radius * 1.56f),
          style = Stroke(width = 5f),
        )
      }
      drawCircle(color = color, radius = e.radius * 0.65f, center = Offset(e.x, e.y))
      drawCircle(color = SolarGold, radius = e.radius * 0.28f, center = Offset(e.x, e.y))
    } else {
      val deg = e.angle * (180f / PI.toFloat()) + 90f
      rotate(degrees = deg, pivot = Offset(e.x, e.y)) {
        val shape =
          Path().apply {
            moveTo(e.x, e.y - e.radius)
            lineTo(e.x + e.radius * 0.85f, e.y + e.radius * 0.75f)
            lineTo(e.x, e.y + e.radius * 0.35f)
            lineTo(e.x - e.radius * 0.85f, e.y + e.radius * 0.75f)
            close()
          }
        drawPath(shape, color = color)
        drawPath(shape, color = Color.White.copy(alpha = 0.45f), style = Stroke(width = 2f))
      }
      if (e.hp < e.maxHp) {
        val barW = e.radius * 1.6f
        val ratio = (e.hp / e.maxHp).coerceIn(0f, 1f)
        drawRect(
          color = Color.Black.copy(alpha = 0.6f),
          topLeft = Offset(e.x - barW * 0.5f, e.y - e.radius - 12f),
          size = Size(barW, 5f),
        )
        drawRect(
          color = color,
          topLeft = Offset(e.x - barW * 0.5f, e.y - e.radius - 12f),
          size = Size(barW * ratio, 5f),
        )
      }
    }
  }
}
