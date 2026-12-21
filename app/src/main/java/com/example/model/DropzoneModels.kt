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
    val callsign: String = "Survivor",
    val level: Long = 1L,
    val xp: Long = 0L,
    val wins: Long = 0L,
    val matchesPlayed: Long = 0L,
    val kills: Long = 0L,
    val damageDealt: Long = 0L,
    val revives: Long = 0L,
    val selectedMode: String = "SQUAD",
    val selectedOperatorId: String = "vanguard",
    val selectedSkinId: String = "obsidian_ops",
    val primaryWeaponId: String = "m4a1",
    val secondaryWeaponId: String = "mp40",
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
    val mode: String = "SQUAD",
    val placement: Long = 40L,
    val totalPlayers: Long = 40L,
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
    val callsign: String = "Survivor",
    val level: Long = 1L,
    val wins: Long = 0L,
    val kills: Long = 0L,
    val matchesPlayed: Long = 0L,
    val rating: Long = 1000L,
    val publicBoard: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// ---------------- ENUMS & CATALOG ----------------

enum class GameMode(
    val id: String,
    val label: String,
    val teamSize: Int,
    val summary: String,
    val reviveEnabled: Boolean,
    val isRanked: Boolean = false,
    val requiresLogin: Boolean = false
) {
    SOLO("SOLO", "SOLO", 1, "40 players · Every survivor for themselves", false),
    DUO("DUO", "DUO", 2, "20 teams of 2 · Knockdowns & ally revives", true),
    SQUAD("SQUAD", "SQUAD", 4, "10 teams of 4 · India map + squad chat", true),
    RANKED_SQUAD("RANKED_SQUAD", "RANKED", 4, "4-player team · Upgrade Rank LV.1–LV.8", true, true, true);

    val firestoreMode: String
        get() = if (this == RANKED_SQUAD) "SQUAD" else id

    companion object {
        fun fromId(raw: String): GameMode = entries.firstOrNull { it.id == raw } ?: SQUAD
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

enum class WeaponCategory(val label: String, val shortTag: String) {
    ASSAULT_RIFLE("Assault Rifle", "AR"),
    SMG("SMG", "SMG"),
    SHOTGUN("Shotgun", "SG"),
    SNIPER_RIFLE("Sniper Rifle", "SR"),
    LMG("LMG", "LMG"),
    PISTOL("Pistol", "PST"),
    MELEE("Melee", "MLE"),
    THROWABLE("Throwable", "THR")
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
    val recoilRating: Int,
    val description: String,
    val attachments: List<String>
)

data class VaultCloth(
    val id: String,
    val name: String,
    val style: String,
    val rarity: String,
    val primaryHex: Long,
    val accentHex: Long,
    val description: String
)

data class VaultBackpack(
    val id: String,
    val name: String,
    val levelTag: String,
    val rarity: String,
    val colorHex: Long,
    val trimHex: Long,
    val extraAmmo: Int,
    val extraMedkits: Int,
    val description: String
)

data class RankTier(
    val level: Int,
    val name: String,
    val minRp: Int,
    val maxRp: Int,
    val colorHex: Long,
    val reward: String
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

data class IndiaStatePoi(
    val id: String,
    val name: String,
    val shortName: String,
    val region: String,
    val xNorm: Float, // 0..1 on India tactical map
    val yNorm: Float,
    val lootTier: String,
    val houseCount: Int,
    val colorHex: Long
)

data class SquadChatMessage(
    val id: String,
    val sender: String,
    val text: String,
    val isMine: Boolean,
    val isQuickRadio: Boolean = false,
    val timestampLabel: String = "NOW"
)

data class RankProgress(
    val tier: RankTier,
    val nextTier: RankTier?,
    val points: Int,
    val progressFraction: Float
)

object GameCatalog {
    const val TOTAL_PLAYERS = 40

    // All weapons across ALL 8 categories — 100% free & unlocked!
    val weapons = listOf(
        // Assault Rifles
        WeaponSpec("m4a1", "M4A1", WeaponCategory.ASSAULT_RIFLE, 23, 112L, 30, 1550L, 500f, 3.8f, recoilRating = 26, description = "Balanced rifle built for any state firefight.", attachments = listOf("2x Scope", "Silencer", "Ext. Mag", "Foregrip")),
        WeaponSpec("ak47", "AK-47", WeaponCategory.ASSAULT_RIFLE, 32, 148L, 30, 1800L, 480f, 5.5f, recoilRating = 48, description = "Classic heavy hitter with strong armor punch.", attachments = listOf("Red Dot", "Muzzle", "Fast Mag", "Grip")),
        WeaponSpec("scar", "SCAR", WeaponCategory.ASSAULT_RIFLE, 26, 128L, 30, 1620L, 490f, 4.1f, recoilRating = 32, description = "Steady automatic rifle favored in mid-range duels.", attachments = listOf("4x Scope", "Compensator", "Ext. Mag", "Bipod")),
        WeaponSpec("groza", "GROZA", WeaponCategory.ASSAULT_RIFLE, 31, 108L, 30, 1750L, 520f, 3.5f, recoilRating = 30, description = "High-velocity airdrop rifle with rapid damage.", attachments = listOf("Holo", "Suppressor", "Drum Mag", "Stock")),
        // SMGs
        WeaponSpec("mp40", "MP40", WeaponCategory.SMG, 18, 72L, 28, 1300L, 280f, 6.8f, recoilRating = 24, description = "Blazing fire rate built for clearing houses fast.", attachments = listOf("Laser", "Fast Mag", "Stock")),
        WeaponSpec("ump", "UMP", WeaponCategory.SMG, 21, 95L, 32, 1450L, 330f, 5.2f, recoilRating = 28, description = "Reliable armor-piercing SMG for close-to-mid push.", attachments = listOf("Red Dot", "Silencer", "Foregrip", "Mag")),
        WeaponSpec("p90", "P90", WeaponCategory.SMG, 17, 78L, 50, 1650L, 300f, 6.0f, recoilRating = 25, description = "50-round high-capacity spray SMG.", attachments = listOf("Reflex", "Suppressor", "Laser")),
        // Shotguns
        WeaponSpec("m1014", "M1014", WeaponCategory.SHOTGUN, 17, 460L, 6, 1850L, 200f, 18f, pellets = 5, recoilRating = 62, description = "Iconic semi-auto house-clearing shotgun.", attachments = listOf("Choke", "Shell Rack", "Stock")),
        WeaponSpec("m1887", "M1887", WeaponCategory.SHOTGUN, 22, 620L, 2, 1350L, 190f, 15f, pellets = 5, recoilRating = 70, description = "Double-barrel blaster with massive close burst.", attachments = listOf("Sawed Barrel", "Leather Grip")),
        WeaponSpec("spas12", "SPAS12", WeaponCategory.SHOTGUN, 15, 360L, 8, 1700L, 210f, 19f, pellets = 5, recoilRating = 55, description = "Fast pump-action shotgun for indoor fights.", attachments = listOf("Choke", "Laser", "Extended Tube")),
        // Sniper Rifles
        WeaponSpec("awm", "AWM", WeaponCategory.SNIPER_RIFLE, 92, 980L, 5, 2200L, 860f, 0.6f, recoilRating = 74, description = "King of snipers — devastating headshot power.", attachments = listOf("8x Scope", "Silencer", "Quick Bolt", "Bipod")),
        WeaponSpec("kar98k", "KAR98K", WeaponCategory.SNIPER_RIFLE, 74, 880L, 5, 2050L, 780f, 0.9f, recoilRating = 68, description = "Agile bolt-action rifle with crisp accuracy.", attachments = listOf("6x Scope", "Muzzle", "Cheek Pad")),
        WeaponSpec("sks", "SKS DMR", WeaponCategory.SNIPER_RIFLE, 46, 390L, 12, 1900L, 680f, 1.5f, recoilRating = 42, description = "Semi-auto marksman rifle for rapid long shots.", attachments = listOf("4x Scope", "Flash Hider", "Ext. Mag", "Grip")),
        // LMGs
        WeaponSpec("m249", "M249", WeaponCategory.LMG, 24, 102L, 100, 2600L, 480f, 6.2f, recoilRating = 52, description = "100-round heavy squad suppressor machine gun.", attachments = listOf("Holo", "Heavy Bipod", "Box Mag")),
        WeaponSpec("m60", "M60", WeaponCategory.LMG, 27, 130L, 60, 2350L, 470f, 5.8f, recoilRating = 50, description = "High-damage LMG perfect against enemy squads.", attachments = listOf("2x Optic", "Compensator", "Stock")),
        // Pistols
        WeaponSpec("desert_eagle", "DESERT EAGLE", WeaponCategory.PISTOL, 48, 360L, 7, 1250L, 380f, 2.8f, recoilRating = 58, description = "Heavy sidearm with sniper-like single-tap punch.", attachments = listOf("Iron Sights", "Heavy Barrel")),
        WeaponSpec("g18", "G18", WeaponCategory.PISTOL, 15, 86L, 15, 1100L, 250f, 7.5f, recoilRating = 34, description = "Full-auto pocket pistol for fast backup fire.", attachments = listOf("Ext. Mag", "Suppressor")),
        // Melee
        WeaponSpec("pan", "STEEL PAN", WeaponCategory.MELEE, 58, 420L, 99, 100L, 95f, 1.0f, recoilRating = 8, description = "Classic melee pan — blocks rear fire & hits hard.", attachments = listOf("Deflect Shield")),
        WeaponSpec("katana", "KATANA", WeaponCategory.MELEE, 68, 390L, 99, 100L, 110f, 1.0f, recoilRating = 10, description = "Swift close-range blade for indoor ambushes.", attachments = listOf("Edge Polish")),
        // Throwables
        WeaponSpec("frag_grenade", "FRAG GRENADE", WeaponCategory.THROWABLE, 82, 850L, 3, 900L, 360f, 2.0f, recoilRating = 18, description = "Explosive grenade that clears enemy houses.", attachments = listOf("Timed Fuse", "Blast Ring")),
        WeaponSpec("gloo_wall", "GLOO SHIELD", WeaponCategory.THROWABLE, 10, 600L, 3, 900L, 220f, 1.0f, recoilRating = 10, description = "Deploys instant protective cover armor shield.", attachments = listOf("Ice Barrier", "Instant Armor"))
    )

    fun weaponById(id: String): WeaponSpec = weapons.firstOrNull { it.id == id } ?: weapons.first()

    // Vault: Clothes (ALL FREE)
    val vaultClothes = listOf(
        VaultCloth("classic_tee", "Classic Survivor Tee", "STREET", "FREE", 0xFFFF8F00L, 0xFF212121L, "Original white & saffron survival jersey."),
        VaultCloth("street_hoodie", "Mumbai Street Hoodie", "URBAN", "FREE", 0xFF38BDF8L, 0xFF0F172AL, "Lightweight street hoodie with reflective strips."),
        VaultCloth("commando_jacket", "Ghat Commando Jacket", "TACTICAL", "FREE", 0xFF22C55EL, 0xFF14532DL, "Forest-ready combat vest for jungle flanks."),
        VaultCloth("royal_sherwani", "Jaipur Royal Coat", "HERITAGE", "FREE", 0xFFE11D48L, 0xFFFBBF24L, "Crimson & gold ceremonial battle coat."),
        VaultCloth("saffron_striker", "Saffron Striker", "RARE", "FREE", 0xFFFF6B1AL, 0xFFFFFFFFL, "High-visibility squad captain jacket."),
        VaultCloth("cyber_ninja", "Bengal Shadow Suit", "EPIC", "FREE", 0xFF8B5CF6L, 0xFF111827L, "Stealth obsidian suit with violet energy seams."),
        VaultCloth("himalaya_parka", "Ladakh Snow Parka", "RARE", "FREE", 0xFFE2E8F0L, 0xFF0284C7L, "Thermal alpine coat built for northern peaks."),
        VaultCloth("legend_gold", "Legend Gold Armor", "LEGEND", "FREE", 0xFFF59E0BL, 0xFF451A03L, "Champion gold-plated survivor outfit.")
    )

    fun clothById(id: String): VaultCloth = vaultClothes.firstOrNull { it.id == id } ?: vaultClothes.first()

    // Vault: Backpacks (ALL FREE)
    val vaultBackpacks = listOf(
        VaultBackpack("scout_lv1", "Scout Canvas Pack", "LV.1", "FREE", 0xFF94A3B8L, 0xFF334155L, 20, 0, "Light canvas pack for fast rotations."),
        VaultBackpack("tactical_lv2", "Tactical Field Rig", "LV.2", "FREE", 0xFF22C55EL, 0xFF064E3BL, 40, 1, "Balanced ammo pouches & extra medkit strap."),
        VaultBackpack("tiger_lv3", "Royal Tiger Pack", "LV.3", "FREE", 0xFFFF6B1AL, 0xFF431407L, 60, 1, "Bold orange armored bag with maximum space."),
        VaultBackpack("dragon_wings", "Monsoon Dragon Pack", "LV.3", "FREE", 0xFFEF4444L, 0xFFFBBF24L, 60, 2, "Winged red crest pack with bonus healing kit."),
        VaultBackpack("neon_jet", "Cyber Pulse Pack", "LV.3", "FREE", 0xFF38BDF8L, 0xFF1E3A8AL, 70, 1, "Glowing cyan thruster bag for sleek style."),
        VaultBackpack("heritage_pack", "Tricolor Heritage Bag", "LV.3", "FREE", 0xFFF59E0BL, 0xFF16A34AL, 75, 2, "Full-capacity collector pack representing India.")
    )

    fun backpackById(id: String): VaultBackpack = vaultBackpacks.firstOrNull { it.id == id } ?: vaultBackpacks.first()

    // 8-Tier Rank System (LV.1 to LV.8)
    val rankTiers = listOf(
        RankTier(1, "BRONZE", 0, 199, 0xFFCD7F32L, "Classic Bronze Emblem"),
        RankTier(2, "SILVER", 200, 499, 0xFFCBD5E1L, "Silver Survivor Frame"),
        RankTier(3, "GOLD", 500, 899, 0xFFF59E0BL, "Gold Squad Banner"),
        RankTier(4, "PLATINUM", 900, 1399, 0xFF38BDF8L, "Platinum Tactical Title"),
        RankTier(5, "DIAMOND", 1400, 1999, 0xFF60A5FAL, "Diamond Weapon Aura"),
        RankTier(6, "HEROIC", 2000, 2799, 0xFFEF4444L, "Heroic India Jacket"),
        RankTier(7, "GRANDMASTER", 2800, 3799, 0xFFA855F7L, "Grandmaster Crest"),
        RankTier(8, "LEGEND", 3800, 99999, 0xFFFACC15L, "Mythic India Legend Crown")
    )

    fun rankForPoints(rp: Int): RankProgress {
        val safeRp = rp.coerceAtLeast(0)
        val idx = rankTiers.indexOfLast { safeRp >= it.minRp }.coerceAtLeast(0)
        val cur = rankTiers[idx]
        val next = rankTiers.getOrNull(idx + 1)
        val frac = if (next == null) 1f else {
            ((safeRp - cur.minRp).toFloat() / (next.minRp - cur.minRp).coerceAtLeast(1)).coerceIn(0f, 1f)
        }
        return RankProgress(cur, next, safeRp, frac)
    }

    val operators = listOf(
        OperatorSpec("vanguard", "VANGUARD", "Assault Specialist", "Frontline India map drop-leader built for house clearing and squad pushes."),
        OperatorSpec("kestrel", "KESTREL", "Recon Marksman", "Precision scout specializing in long-range ridge overwatch across states."),
        OperatorSpec("bulwark", "BULWARK", "Squad Medic", "Team support specialist keeping 4-player squads revived inside the zone.")
    )

    val skins = listOf(
        CosmeticSkin("obsidian_ops", "Obsidian Ops", "FREE", 0xFFFF6B1AL, 1, "Matte carbon tactical armor with flare-orange beacons."),
        CosmeticSkin("arctic_zone", "Cyan Telemetry", "FREE", 0xFF38BDF8L, 1, "Storm-ready ice rim trim with crisp white plates."),
        CosmeticSkin("verdant_recon", "Verdant Recon", "FREE", 0xFF22C55EL, 1, "Canopy green finish inspired by Western Ghats."),
        CosmeticSkin("solar_apex", "Solar Apex", "FREE", 0xFFF59E0BL, 1, "Championship amber weave unlocked free for everyone."),
        CosmeticSkin("crimson_ghost", "Crimson Sector", "FREE", 0xFFEF4444L, 1, "High-contrast red hazard plating.")
    )

    fun skinById(id: String): CosmeticSkin = skins.firstOrNull { it.id == id } ?: skins.first()

    val achievements = listOf(
        AchievementDef("first_drop", "First Drop", "Complete your first match on the India Map.", 150),
        AchievementDef("first_elim", "First Contact", "Eliminate an opponent inside or outside a house.", 200),
        AchievementDef("top_five", "Storm Runner", "Finish inside the Top 5 of 40 players.", 300),
        AchievementDef("first_win", "BOOYAH! Champion", "Win a 40-player India Map match (#1).", 500),
        AchievementDef("sharp_shooter", "Trigger Discipline", "Score 3+ eliminations in a single match.", 350),
        AchievementDef("field_medic", "Squad Lifesaver", "Revive a teammate in Duo or 4-Player Squad.", 250)
    )

    val seasonRewards = listOf(
        SeasonReward(1, "Bronze Emblem", "RANK 1"),
        SeasonReward(2, "Silver Frame", "RANK 2"),
        SeasonReward(3, "Gold Banner", "RANK 3"),
        SeasonReward(4, "Platinum Title", "RANK 4"),
        SeasonReward(5, "Diamond Aura", "RANK 5"),
        SeasonReward(6, "Heroic Jacket", "RANK 6"),
        SeasonReward(7, "GM Crest", "RANK 7"),
        SeasonReward(8, "Legend Crown", "RANK 8")
    )

    // ALL 28 Indian States accurately positioned inside normalized India silhouette (0..1)
    val indiaStates = listOf(
        IndiaStatePoi("hp", "Himachal Pradesh", "HP", "North", 0.37f, 0.21f, "MED", 1, 0xFF3B6E4CL),
        IndiaStatePoi("pb", "Punjab", "PB", "North", 0.31f, 0.25f, "HIGH", 1, 0xFF4D7C3FL),
        IndiaStatePoi("uk", "Uttarakhand", "UK", "North", 0.42f, 0.25f, "MED", 1, 0xFF2F6B4FL),
        IndiaStatePoi("hr", "Haryana", "HR", "North", 0.35f, 0.30f, "HIGH", 1, 0xFF567D46L),
        IndiaStatePoi("rj", "Rajasthan", "RJ", "West", 0.24f, 0.38f, "HIGH", 2, 0xFFB08952L),
        IndiaStatePoi("up", "Uttar Pradesh", "UP", "North", 0.46f, 0.36f, "HIGH", 2, 0xFF4F7A42L),
        IndiaStatePoi("br", "Bihar", "BR", "East", 0.59f, 0.39f, "HIGH", 1, 0xFF4A7844L),
        IndiaStatePoi("sk", "Sikkim", "SK", "Northeast", 0.67f, 0.31f, "LOW", 1, 0xFF366C52L),
        IndiaStatePoi("ar", "Arunachal Pradesh", "AR", "Northeast", 0.82f, 0.28f, "MED", 1, 0xFF2E6B47L),
        IndiaStatePoi("as", "Assam", "AS", "Northeast", 0.77f, 0.36f, "HIGH", 1, 0xFF3B7A4AL),
        IndiaStatePoi("nl", "Nagaland", "NL", "Northeast", 0.84f, 0.38f, "LOW", 1, 0xFF2F6D45L),
        IndiaStatePoi("mn", "Manipur", "MN", "Northeast", 0.83f, 0.44f, "LOW", 1, 0xFF326F49L),
        IndiaStatePoi("mz", "Mizoram", "MZ", "Northeast", 0.80f, 0.50f, "LOW", 1, 0xFF2C6A47L),
        IndiaStatePoi("tr", "Tripura", "TR", "Northeast", 0.75f, 0.48f, "LOW", 1, 0xFF35744BL),
        IndiaStatePoi("ml", "Meghalaya", "ML", "Northeast", 0.73f, 0.40f, "MED", 1, 0xFF3D7B4EL),
        IndiaStatePoi("wb", "West Bengal", "WB", "East", 0.64f, 0.47f, "HIGH", 1, 0xFF447B4CL),
        IndiaStatePoi("jh", "Jharkhand", "JH", "East", 0.58f, 0.47f, "MED", 1, 0xFF4C7540L),
        IndiaStatePoi("od", "Odisha", "OD", "East", 0.56f, 0.57f, "HIGH", 1, 0xFF497D4EL),
        IndiaStatePoi("cg", "Chhattisgarh", "CG", "Central", 0.49f, 0.54f, "MED", 1, 0xFF426E3FL),
        IndiaStatePoi("mp", "Madhya Pradesh", "MP", "Central", 0.38f, 0.47f, "HIGH", 2, 0xFF6B7F44L),
        IndiaStatePoi("gj", "Gujarat", "GJ", "West", 0.19f, 0.50f, "HIGH", 2, 0xFF9E844EL),
        IndiaStatePoi("mh", "Maharashtra", "MH", "West", 0.31f, 0.61f, "HIGH", 2, 0xFF6B7A41L),
        IndiaStatePoi("ga", "Goa", "GA", "West", 0.25f, 0.70f, "HIGH", 1, 0xFF3F8A5FL),
        IndiaStatePoi("ts", "Telangana", "TS", "South", 0.42f, 0.65f, "HIGH", 1, 0xFF5D7A43L),
        IndiaStatePoi("ap", "Andhra Pradesh", "AP", "South", 0.44f, 0.74f, "HIGH", 1, 0xFF527E4BL),
        IndiaStatePoi("ka", "Karnataka", "KA", "South", 0.32f, 0.74f, "HIGH", 1, 0xFF437A48L),
        IndiaStatePoi("kl", "Kerala", "KL", "South", 0.33f, 0.85f, "MED", 1, 0xFF2E7D4EL),
        IndiaStatePoi("tn", "Tamil Nadu", "TN", "South", 0.40f, 0.84f, "HIGH", 2, 0xFF4D7B47L)
    )

    // Backwards-compatible alias for any callers
    val islandPois: List<IndiaStatePoi> get() = indiaStates

    val quickSquadCallouts = listOf(
        "Follow me!",
        "Enemy in house!",
        "Need medkit!",
        "Weapons here!",
        "Stay in safe zone!",
        "Rush together!"
    )

    val indiaBotNames = listOf(
        "ARJUN", "KABIR", "PRIYA", "ROHAN", "VIKRAM", "ANANYA", "SIDDHARTH", "MEERA",
        "RAJ", "DEV", "ISHA", "KARAN", "SNEHA", "AMIT", "NEHA", "RAHUL",
        "TIGER", "SHER", "GARUDA", "YODDHA", "VEER", "SHIV", "ARYA", "MAYA",
        "ADITYA", "POOJA", "SUNIL", "DIVYA", "NIKHIL", "RIYA", "MANISH", "KAVYA",
        "VARUN", "TANVI", "DEEPAK", "ANJALI", "VISHAL", "KARTIK", "SHREYA", "OM"
    )

    fun levelFromXp(xp: Long): Int = ((xp / 500L) + 1L).coerceIn(1L, 500L).toInt()
    fun xpIntoLevel(xp: Long): Int = (xp % 500L).toInt()
    fun xpPerLevel(): Int = 500
}
