package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PilotRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(
    context: Context
  ) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  fun observeProfile(userId: String): Flow<PilotProfile?> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user mismatch for profile stream." }
    val path = "users/$uid"
    emitAll(
      db.collection("users")
        .document(uid)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              PilotProfile::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeRuns(userId: String): Flow<List<MissionRun>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user mismatch for mission runs stream." }
    val path = "users/$uid/runs"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("runs")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(20)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            MissionRun::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun ensureProfileExists(userId: String, defaultCallsign: String?): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch." }
      val docRef = db.collection("users").document(uid)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        val sanitizedCallsign =
          (defaultCallsign?.trim()?.takeIf { it.isNotEmpty() } ?: "VANGUARD")
            .take(24)
        val payload =
          mapOf(
            "userId" to uid,
            "callsign" to sanitizedCallsign,
            "credits" to 150L,
            "highScore" to 0L,
            "bestWave" to 0L,
            "totalKills" to 0L,
            "runsCompleted" to 0L,
            "selectedShipId" to ShipId.VALKYRIE.id,
            "unlockedShips" to listOf(ShipId.VALKYRIE.id),
            "hullLevel" to 0L,
            "weaponsLevel" to 0L,
            "thrustersLevel" to 0L,
            "magnetLevel" to 0L,
            "salvageLevel" to 0L,
            "soundEnabled" to true,
            "hapticsEnabled" to true,
            "screenShakeEnabled" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun recordRun(
    userId: String,
    currentProfile: PilotProfile,
    shipId: ShipId,
    sectorId: SectorId,
    score: Long,
    waveReached: Int,
    kills: Int,
    creditsEarned: Long,
    durationSeconds: Long,
    victory: Boolean,
    weaponsSummary: String,
  ): Result<Unit> {
    val profilePath = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch." }

      val safeScore = score.coerceIn(0L, 1_000_000_000L)
      val safeWave = waveReached.toLong().coerceIn(1L, 10_000L)
      val safeKills = kills.toLong().coerceIn(0L, 100_000_000L)
      val safeCredits = creditsEarned.coerceIn(0L, 100_000_000L)
      val safeDuration = durationSeconds.coerceIn(0L, 86_400L)
      val safeSummary = weaponsSummary.take(160)

      val profileRef = db.collection("users").document(uid)
      val runRef = profileRef.collection("runs").document()

      val batch = db.batch()
      batch.set(
        runRef,
        mapOf(
          "userId" to uid,
          "shipId" to shipId.id,
          "sectorId" to sectorId.id,
          "score" to safeScore,
          "waveReached" to safeWave,
          "kills" to safeKills,
          "creditsEarned" to safeCredits,
          "durationSeconds" to safeDuration,
          "victory" to victory,
          "weaponsSummary" to safeSummary,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        profileRef,
        mapOf(
          "credits" to (currentProfile.credits + safeCredits).coerceAtMost(1_000_000_000L),
          "highScore" to maxOf(currentProfile.highScore, safeScore),
          "bestWave" to maxOf(currentProfile.bestWave, safeWave),
          "totalKills" to (currentProfile.totalKills + safeKills).coerceAtMost(1_000_000_000L),
          "runsCompleted" to (currentProfile.runsCompleted + 1L).coerceAtMost(1_000_000L),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, profilePath)
      Result.failure(e)
    }
  }

  suspend fun upgradeModule(
    userId: String,
    currentProfile: PilotProfile,
    module: HangarModule,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch." }

      val currentLevel = currentProfile.levelFor(module)
      require(currentLevel < module.maxLevel) { "${module.title} is already at max level." }
      val cost = module.costForNextLevel(currentLevel)
      require(currentProfile.credits >= cost) { "Insufficient Salvage Credits." }

      val fieldName =
        when (module) {
          HangarModule.HULL -> "hullLevel"
          HangarModule.WEAPONS -> "weaponsLevel"
          HangarModule.THRUSTERS -> "thrustersLevel"
          HangarModule.MAGNET -> "magnetLevel"
          HangarModule.SALVAGE -> "salvageLevel"
        }

      db.collection("users")
        .document(uid)
        .update(
          mapOf(
            "credits" to (currentProfile.credits - cost),
            fieldName to (currentLevel + 1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun selectOrUnlockShip(
    userId: String,
    currentProfile: PilotProfile,
    spec: StarfighterSpec,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch." }

      val alreadyUnlocked = currentProfile.unlockedShips.contains(spec.shipId.id)
      val payload =
        if (alreadyUnlocked) {
          mapOf(
            "selectedShipId" to spec.shipId.id,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        } else {
          require(currentProfile.credits >= spec.unlockCost) {
            "Need ${spec.unlockCost} Credits to unlock ${spec.name}."
          }
          val updatedList = (currentProfile.unlockedShips + spec.shipId.id).distinct().take(10)
          mapOf(
            "credits" to (currentProfile.credits - spec.unlockCost),
            "selectedShipId" to spec.shipId.id,
            "unlockedShips" to updatedList,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        }

      db.collection("users").document(uid).update(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updatePreferences(
    userId: String,
    callsign: String,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    screenShakeEnabled: Boolean,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch." }
      val trimmed = callsign.trim()
      require(trimmed.length in 1..24) { "Callsign must be between 1 and 24 characters." }

      db.collection("users")
        .document(uid)
        .update(
          mapOf(
            "callsign" to trimmed,
            "soundEnabled" to soundEnabled,
            "hapticsEnabled" to hapticsEnabled,
            "screenShakeEnabled" to screenShakeEnabled,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteRun(userId: String, runId: String): Result<Unit> {
    val path = "users/$userId/runs/$runId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch." }
      require(runId.isNotBlank()) { "Run ID must not be blank." }
      db.collection("users").document(uid).collection("runs").document(runId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }
}
