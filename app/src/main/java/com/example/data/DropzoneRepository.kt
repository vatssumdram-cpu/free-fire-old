package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AchievementRecord
import com.example.model.GameCatalog
import com.example.model.LeaderboardEntry
import com.example.model.MatchRecord
import com.example.model.PlayerProfile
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

class DropzoneRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val loggable = firestoreError ?: (error as? Exception)
                    if (loggable != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(loggable, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatches(userId: String): Flow<List<MatchRecord>> = flow {
        val path = "users/$userId/matches"
        emitAll(
            db.collection("users").document(userId).collection("matches")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val loggable = firestoreError ?: (error as? Exception)
                    if (loggable != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(loggable, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAchievements(userId: String): Flow<List<AchievementRecord>> = flow {
        val path = "users/$userId/achievements"
        emitAll(
            db.collection("users").document(userId).collection("achievements")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AchievementRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val loggable = firestoreError ?: (error as? Exception)
                    if (loggable != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(loggable, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboards"
        emitAll(
            db.collection("leaderboards")
                .whereEqualTo("publicBoard", true)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.rating }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val loggable = firestoreError ?: (error as? Exception)
                    if (loggable != null && auth.currentUser != null) {
                        handleFirestoreError(loggable, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(userId: String, rawDisplayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeCallsign = sanitizeCallsign(rawDisplayName ?: "Operator")
                val payload = mapOf(
                    "userId" to uid,
                    "callsign" to safeCallsign,
                    "level" to 1L,
                    "xp" to 0L,
                    "wins" to 0L,
                    "matchesPlayed" to 0L,
                    "kills" to 0L,
                    "damageDealt" to 0L,
                    "revives" to 0L,
                    "selectedMode" to "SOLO",
                    "selectedOperatorId" to "vanguard",
                    "selectedSkinId" to "obsidian_ops",
                    "primaryWeaponId" to "m4_vector",
                    "secondaryWeaponId" to "nova_12g",
                    "graphicsProfile" to "HD",
                    "targetFps" to 60L,
                    "batterySaver" to false,
                    "masterVolume" to 85L,
                    "sfxVolume" to 90L,
                    "musicVolume" to 55L,
                    "sensitivity" to 100L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()

                val lbPayload = mapOf(
                    "userId" to uid,
                    "callsign" to safeCallsign,
                    "level" to 1L,
                    "wins" to 0L,
                    "kills" to 0L,
                    "matchesPlayed" to 0L,
                    "rating" to 1000L,
                    "publicBoard" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("leaderboards").document(uid).set(lbPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(userId: String, updates: Map<String, Any>): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeUpdates = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(safeUpdates).await()

            val newCallsign = updates["callsign"] as? String
            if (newCallsign != null) {
                db.collection("leaderboards").document(uid).update(
                    mapOf(
                        "callsign" to sanitizeCallsign(newCallsign),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(
        userId: String,
        currentProfile: PlayerProfile,
        mode: String,
        placement: Int,
        totalPlayers: Int,
        kills: Int,
        damageDealt: Int,
        survivalSeconds: Int,
        revives: Int,
        existingAchievementCodes: Set<String>
    ): Result<List<String>> {
        val path = "users/$userId/matches"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }

            val safeMode = if (mode in listOf("SOLO", "DUO", "SQUAD")) mode else "SOLO"
            val clampedPlacement = placement.coerceIn(1, totalPlayers.coerceIn(1, 60))
            val clampedTotal = totalPlayers.coerceIn(1, 60)
            val clampedKills = kills.coerceIn(0, 60)
            val clampedDmg = damageDealt.coerceIn(0, 50000)
            val clampedSurvival = survivalSeconds.coerceIn(0, 3600)
            val clampedRevives = revives.coerceIn(0, 20)

            val baseXp = when {
                clampedPlacement == 1 -> 280
                clampedPlacement <= 5 -> 160
                clampedPlacement <= 10 -> 100
                else -> 50
            }
            val newlyUnlocked = mutableListOf<String>()
            fun checkUnlock(code: String, condition: Boolean) {
                if (condition && code !in existingAchievementCodes && code !in newlyUnlocked) {
                    newlyUnlocked.add(code)
                }
            }
            checkUnlock("first_drop", true)
            checkUnlock("first_elim", clampedKills >= 1)
            checkUnlock("top_five", clampedPlacement <= 5)
            checkUnlock("first_win", clampedPlacement == 1)
            checkUnlock("sharp_shooter", clampedKills >= 3)
            checkUnlock("field_medic", clampedRevives >= 1)

            val achievementBonus = newlyUnlocked.sumOf { code ->
                GameCatalog.achievements.firstOrNull { it.code == code }?.xpBonus ?: 0
            }
            val xpEarned = (baseXp + clampedKills * 45 + clampedRevives * 35 + (clampedSurvival / 10) + achievementBonus)
                .coerceIn(0, 10000)

            val matchRef = db.collection("users").document(uid).collection("matches").document()
            val matchPayload = mapOf(
                "mode" to safeMode,
                "placement" to clampedPlacement.toLong(),
                "totalPlayers" to clampedTotal.toLong(),
                "kills" to clampedKills.toLong(),
                "damageDealt" to clampedDmg.toLong(),
                "survivalSeconds" to clampedSurvival.toLong(),
                "xpEarned" to xpEarned.toLong(),
                "revives" to clampedRevives.toLong(),
                "createdAt" to FieldValue.serverTimestamp()
            )

            val newXp = currentProfile.xp + xpEarned
            val newLevel = GameCatalog.levelFromXp(newXp).toLong()
            val newWins = currentProfile.wins + if (clampedPlacement == 1) 1L else 0L
            val newMatches = currentProfile.matchesPlayed + 1L
            val newKills = currentProfile.kills + clampedKills
            val newDmg = currentProfile.damageDealt + clampedDmg
            val newRevives = currentProfile.revives + clampedRevives

            val rating = (1000L + newWins * 120L + newKills * 18L + newMatches * 8L).coerceIn(0L, 100000L)

            val batch = db.batch()
            batch.set(matchRef, matchPayload)

            val userRef = db.collection("users").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "xp" to newXp,
                    "level" to newLevel,
                    "wins" to newWins,
                    "matchesPlayed" to newMatches,
                    "kills" to newKills,
                    "damageDealt" to newDmg,
                    "revives" to newRevives,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            newlyUnlocked.forEach { code ->
                val achRef = db.collection("users").document(uid).collection("achievements").document(code)
                batch.set(
                    achRef,
                    mapOf(
                        "code" to code,
                        "unlockedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val lbRef = db.collection("leaderboards").document(uid)
            batch.set(
                lbRef,
                mapOf(
                    "userId" to uid,
                    "callsign" to sanitizeCallsign(currentProfile.callsign),
                    "level" to newLevel,
                    "wins" to newWins,
                    "kills" to newKills,
                    "matchesPlayed" to newMatches,
                    "rating" to rating,
                    "publicBoard" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(newlyUnlocked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    companion object {
        fun sanitizeCallsign(raw: String): String {
            val trimmed = raw.trim().replace(Regex("\\s+"), " ")
            return when {
                trimmed.length < 2 -> "Operator"
                trimmed.length > 24 -> trimmed.take(24)
                else -> trimmed
            }
        }
    }
}
