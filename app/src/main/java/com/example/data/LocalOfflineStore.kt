package com.example.data

import android.content.Context
import com.example.model.GameCatalog
import com.example.model.PlayerProfile

/**
 * Lightweight zero-dependency local store so offline/free play saves Vault clothes,
 * backpacks, weapon loadouts, career stats, and 8-tier Rank Points across app restarts.
 */
class LocalOfflineStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("old_ff_offline_prefs", Context.MODE_PRIVATE)

    fun loadClothId(): String = prefs.getString("selected_cloth_id", GameCatalog.vaultClothes.first().id)
        ?: GameCatalog.vaultClothes.first().id

    fun saveClothId(id: String) {
        prefs.edit().putString("selected_cloth_id", id).apply()
    }

    fun loadBackpackId(): String = prefs.getString("selected_backpack_id", GameCatalog.vaultBackpacks.first().id)
        ?: GameCatalog.vaultBackpacks.first().id

    fun saveBackpackId(id: String) {
        prefs.edit().putString("selected_backpack_id", id).apply()
    }

    fun loadRankPoints(): Int = prefs.getInt("rank_points", 0).coerceAtLeast(0)

    fun saveRankPoints(rp: Int) {
        prefs.edit().putInt("rank_points", rp.coerceAtLeast(0)).apply()
    }

    fun loadGuestProfile(uid: String, defaultName: String): PlayerProfile = PlayerProfile(
        id = uid,
        userId = uid,
        callsign = prefs.getString("guest_callsign", defaultName) ?: defaultName,
        level = prefs.getLong("guest_level", 1L),
        xp = prefs.getLong("guest_xp", 0L),
        wins = prefs.getLong("guest_wins", 0L),
        matchesPlayed = prefs.getLong("guest_matches", 0L),
        kills = prefs.getLong("guest_kills", 0L),
        damageDealt = prefs.getLong("guest_damage", 0L),
        revives = prefs.getLong("guest_revives", 0L),
        selectedMode = prefs.getString("guest_mode", "SQUAD") ?: "SQUAD",
        selectedOperatorId = prefs.getString("guest_op", "vanguard") ?: "vanguard",
        selectedSkinId = prefs.getString("guest_skin", "obsidian_ops") ?: "obsidian_ops",
        primaryWeaponId = prefs.getString("guest_wp1", "m4a1") ?: "m4a1",
        secondaryWeaponId = prefs.getString("guest_wp2", "mp40") ?: "mp40",
        graphicsProfile = prefs.getString("guest_gfx", "HD") ?: "HD",
        targetFps = prefs.getLong("guest_fps", 60L),
        batterySaver = prefs.getBoolean("guest_bat", false),
        masterVolume = prefs.getLong("guest_mv", 85L),
        sfxVolume = prefs.getLong("guest_sv", 90L),
        musicVolume = prefs.getLong("guest_mus", 55L),
        sensitivity = prefs.getLong("guest_sens", 100L)
    )

    fun saveGuestProfile(p: PlayerProfile) {
        prefs.edit()
            .putString("guest_callsign", p.callsign)
            .putLong("guest_level", p.level)
            .putLong("guest_xp", p.xp)
            .putLong("guest_wins", p.wins)
            .putLong("guest_matches", p.matchesPlayed)
            .putLong("guest_kills", p.kills)
            .putLong("guest_damage", p.damageDealt)
            .putLong("guest_revives", p.revives)
            .putString("guest_mode", p.selectedMode)
            .putString("guest_op", p.selectedOperatorId)
            .putString("guest_skin", p.selectedSkinId)
            .putString("guest_wp1", p.primaryWeaponId)
            .putString("guest_wp2", p.secondaryWeaponId)
            .putString("guest_gfx", p.graphicsProfile)
            .putLong("guest_fps", p.targetFps)
            .putBoolean("guest_bat", p.batterySaver)
            .putLong("guest_mv", p.masterVolume)
            .putLong("guest_sv", p.sfxVolume)
            .putLong("guest_mus", p.musicVolume)
            .putLong("guest_sens", p.sensitivity)
            .apply()
    }
}
