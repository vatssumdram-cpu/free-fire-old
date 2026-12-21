package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// ---------------- FIRESTORE DOMAIN MODELS ----------------

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val callsign: String = "Operator",
    val level: Long = 1L,
    val xp: Long = 0L,
    val wins: Long = 0L,
    val matchesPlayed: Long = 0L,
    val kills: Long = 0L,
    val damageDealt: Long = 0L,
    val revives: Long = 0L,
    val selectedMode: String = "SOLO",
    val selectedOperatorId: String = "vanguard",
    val selectedSkinId: String = "obsidian_ops",
    val primaryWeaponId: String = "m4_vector",
    val secondaryWeaponId: String = "nova_12g",
    val graphicsProfile: String = "HD",
    val targetFps: Long = 60L,
    val batterySaver: Boolean = false,
    val masterVolume: Long = 85L,
    val sfxVolume: Long = 90L,
    val musicVolume: Long = 55L,
    val sensitivity: Long = 100L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val mode: String = "SOLO",
    val placement: Long = 20L,
    val totalPlayers: Long = 20L,
    val kills: Long = 0L,
    val damageDealt: Long = 0L,
    val survivalSeconds: Long = 0L,
    val xpEarned: Long = 0L,
    val revives: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AchievementRecord(
    @DocumentId val id: String = "",
    val code: String = "",
    @ServerTimestamp val unlockedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val callsign: String = "Operator",
    val level: Long = 1L,
    val wins: Long = 0L,
    val kills: Long = 0L,
    val matchesPlayed: Long = 0L,
    val rating: Long = 1000L,
    val publicBoard: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// ---------------- ENUMS & CATALOG ----------------

enum class GameMode(val id: String, val label: String, val teamSize: Int, val summary: String, val reviveEnabled: Boolean) {
    SOLO("SOLO", "SOLO", 1, "20 players · Every operator for themselves", false),
    DUO("DUO", "DUO", 2, "10 teams of 2 · Knockdowns & ally revives", true),
    SQUAD("SQUAD", "SQUAD", 4, "5 teams of 4 · Coordinated tactical survival", true);

    companion object {
        fun fromId(raw: String): GameMode = entries.firstOrNull { it.id == raw } ?: SOLO
    }
}

enum class GraphicsProfile(val id: String, val label: String, val summary: String) {
    SMOOTH("SMOOTH", "Smooth", "Lowest battery & thermal load"),
    BALANCED("BALANCED", "Balanced", "Crisp edges with steady thermals"),
    HD("HD", "HD", "Enhanced lighting & particle trails"),
    ULTRA("ULTRA", "Ultra", "Full shadows, tracers & fog effects");

    companion object {
        fun fromId(raw: String): GraphicsProfile = entries.firstOrNull { it.id == raw } ?: HD
    }
}

enum class WeaponCategory(val label: String) {
    ASSAULT_RIFLE("Assault Rifle"),
    SHOTGUN("Shotgun"),
    SNIPER_RIFLE("Sniper Rifle")
}

data class WeaponSpec(
    val id: String,
    val name: String,
    val category: WeaponCategory,
    val damage: Int,
    val fireRateMs: Long,
    val magazineSize: Int,
    val reloadMs: Long,
    val rangeWorld: Float,
    val spreadDeg: Float,
    val pellets: Int = 1,
    val recoilRating: Int, // 0-100 display
    val description: String,
    val attachments: List<String>
)

data class OperatorSpec(
    val id: String,
    val name: String,
    val role: String,
    val bio: String
)

data class CosmeticSkin(
    val id: String,
    val name: String,
    val rarity: String,
    val accentHex: Long,
    val unlockLevel: Int,
    val description: String
)

data class AchievementDef(
    val code: String,
    val title: String,
    val description: String,
    val xpBonus: Int
)

data class SeasonReward(
    val tier: Int,
    val title: String,
    val kind: String
)

data class IslandPoi(
    val id: String,
    val name: String,
    val xNorm: Float, // 0..1 on Verdant Reach map
    val yNorm: Float,
    val lootTier: String
)

object GameCatalog {
    val weapons = listOf(
        WeaponSpec(
            id = "m4_vector",
            name = "M4-VECTOR",
            category = WeaponCategory.ASSAULT_RIFLE,
            damage = 22,
            fireRateMs = 115L,
            magazineSize = 30,
            reloadMs = 1600L,
            rangeWorld = 480f,
            spreadDeg = 4.2f,
            recoilRating = 28,
            description = "Balanced modular rifle built for mid-range firefights.",
            attachments = listOf("Holo Optic", "Compensator", "Ext. Mag", "Angled Grip")
        ),
        WeaponSpec(
            id = "ak9_storm",
            name = "AK-9 STORM",
            category = WeaponCategory.ASSAULT_RIFLE,
            damage = 29,
            fireRateMs = 148L,
            magazineSize = 26,
            reloadMs = 1850L,
            rangeWorld = 460f,
            spreadDeg = 5.8f,
            recoilRating = 46,
            description = "Hard-hitting tactical carbine with heavy armor punch.",
            attachments = listOf("Red Dot", "Muzzle Brake", "Fast Mag", "Vert. Grip")
        ),
        WeaponSpec(
            id = "nova_12g",
            name = "NOVA 12G",
            category = WeaponCategory.SHOTGUN,
            damage = 16,
            fireRateMs = 540L,
            magazineSize = 8,
            reloadMs = 1900L,
            rangeWorld = 210f,
            spreadDeg = 18f,
            pellets = 5,
            recoilRating = 65,
            description = "Pump-action CQB devastator firing 5 pellet spreads.",
            attachments = listOf("Iron Sights", "Choke", "Shell Rack", "Laser")
        ),
        WeaponSpec(
            id = "breacher_m8",
            name = "BREACHER M8",
            category = WeaponCategory.SHOTGUN,
            damage = 12,
            fireRateMs = 310L,
            magazineSize = 10,
            reloadMs = 1750L,
            rangeWorld = 195f,
            spreadDeg = 20f,
            pellets = 5,
            recoilRating = 58,
            description = "Semi-auto urban shotgun ideal for clearing compounds.",
            attachments = listOf("Reflex", "Duckbill", "Drum Tube", "Tac Stock")
        ),
        WeaponSpec(
            id = "spectre_308",
            name = "SPECTRE .308",
            category = WeaponCategory.SNIPER_RIFLE,
            damage = 78,
            fireRateMs = 980L,
            magazineSize = 5,
            reloadMs = 2200L,
            rangeWorld = 780f,
            spreadDeg = 0.8f,
            recoilRating = 72,
            description = "Bolt-action precision rifle for ridge-line eliminations.",
            attachments = listOf("6x Scope", "Suppressor", "Quick Bolt", "Bipod")
        ),
        WeaponSpec(
            id = "kestrel_dmr",
            name = "KESTREL DMR",
            category = WeaponCategory.SNIPER_RIFLE,
            damage = 46,
            fireRateMs = 420L,
            magazineSize = 12,
            reloadMs = 1950L,
            rangeWorld = 670f,
            spreadDeg = 1.6f,
            recoilRating = 44,
            description = "Marksman rifle trading single-shot impact for rapid follow-ups.",
            attachments = listOf("4x Optic", "Flash Hider", "Ext. Mag", "Cheek Pad")
        )
    )

    fun weaponById(id: String): WeaponSpec = weapons.firstOrNull { it.id == id } ?: weapons.first()

    val operators = listOf(
        OperatorSpec(
            id = "vanguard",
            name = "VANGUARD",
            role = "Assault Specialist",
            bio = "Original Verdant Reach drop-leader equipped for all-terrain engagements. Purely cosmetic selection — equal competitive stats."
        ),
        OperatorSpec(
            id = "kestrel",
            name = "KESTREL",
            role = "Recon Marksman",
            bio = "Long-range scout specializing in compound overwatch and ridge rotations. Identical hitbox and movement speed."
        ),
        OperatorSpec(
            id = "bulwark",
            name = "BULWARK",
            role = "Squad Medic",
            bio = "Frontline breach specialist keeping Duo and Squad formations moving inside the storm."
        )
    )

    val skins = listOf(
        CosmeticSkin("obsidian_ops", "Obsidian Ops", "STANDARD", 0xFFFF6B1AL, 1, "Matte carbon tactical armor with flare-orange beacons."),
        CosmeticSkin("arctic_zone", "Cyan Telemetry", "RARE", 0xFF38BDF8L, 2, "Storm-ready ice rim trim with crisp white plates."),
        CosmeticSkin("verdant_recon", "Verdant Recon", "RARE", 0xFF22C55EL, 4, "Pine canopy finish inspired by northern ridge squads."),
        CosmeticSkin("solar_apex", "Solar Apex", "EPIC", 0xFFF59E0BL, 6, "Championship amber weave awarded to veteran survivors."),
        CosmeticSkin("crimson_ghost", "Crimson Sector", "LEGENDARY", 0xFFEF4444L, 10, "High-contrast red hazard plating from Season 1 finale.")
    )

    fun skinById(id: String): CosmeticSkin = skins.firstOrNull { it.id == id } ?: skins.first()

    val achievements = listOf(
        AchievementDef("first_drop", "First Drop", "Complete your first match on Verdant Reach.", 150),
        AchievementDef("first_elim", "First Contact", "Eliminate an opponent in a live match.", 200),
        AchievementDef("top_five", "Storm Runner", "Finish inside the Top 5.", 300),
        AchievementDef("first_win", "Last Standing", "Win a match with #1 placement.", 500),
        AchievementDef("sharp_shooter", "Trigger Discipline", "Score 3+ eliminations in a single match.", 350),
        AchievementDef("field_medic", "No One Left Behind", "Revive a teammate in Duo or Squad mode.", 250)
    )

    val seasonRewards = listOf(
        SeasonReward(1, "Obsidian Ops Suit", "COSMETIC"),
        SeasonReward(2, "Cyan Telemetry Trim", "COSMETIC"),
        SeasonReward(3, "Dropzone Calling Card", "BADGE"),
        SeasonReward(4, "Verdant Recon Coat", "COSMETIC"),
        SeasonReward(5, "Iron Bridge Emblem", "BADGE"),
        SeasonReward(6, "Solar Apex Visor", "COSMETIC"),
        SeasonReward(8, "Storm Survivor Banner", "BANNER"),
        SeasonReward(10, "Crimson Sector Armor", "COSMETIC")
    )

    // Coordinates match the generated img_island_map satellite artwork!
    val islandPois = listOf(
        IslandPoi("military", "MILITARY COMPOUND", 0.25f, 0.26f, "HIGH"),
        IslandPoi("mountains", "NORTH RIDGE", 0.60f, 0.21f, "MED"),
        IslandPoi("village", "COASTAL VILLAGE", 0.19f, 0.60f, "MED"),
        IslandPoi("city", "IRONBRIDGE CITY", 0.50f, 0.63f, "HIGH"),
        IslandPoi("industrial", "HARBOR INDUSTRIAL", 0.82f, 0.56f, "HIGH"),
        IslandPoi("forest", "PINES CROSSING", 0.43f, 0.44f, "LOW")
    )

    fun levelFromXp(xp: Long): Int = ((xp / 500L) + 1L).coerceIn(1L, 500L).toInt()
    fun xpIntoLevel(xp: Long): Int = (xp % 500L).toInt()
    fun xpPerLevel(): Int = 500
}
