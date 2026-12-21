package com.example.game

import com.example.model.GameCatalog
import com.example.model.GameMode
import com.example.model.SquadChatMessage
import com.example.model.WeaponCategory
import com.example.model.WeaponSpec
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

const val WORLD_SIZE = 2600f

enum class Stance(val label: String, val speedMult: Float, val spreadMult: Float, val radiusMult: Float) {
    STANDING("STAND", 1.0f, 1.0f, 1.0f),
    SPRINTING("SPRINT", 1.38f, 1.50f, 1.05f),
    CROUCHING("CROUCH", 0.68f, 0.72f, 0.85f),
    PRONE("PRONE", 0.42f, 0.45f, 0.72f)
}

enum class LootKind(val shortLabel: String) {
    WEAPON("WPN"),
    ARMOR("ARM"),
    MEDKIT("MED"),
    AMMO("AMO"),
    BACKPACK("BAG")
}

data class LootItem(
    val id: Int,
    val kind: LootKind,
    val x: Float,
    val y: Float,
    val weaponId: String? = null,
    val tier: Int = 1,
    val houseId: Int? = null,
    val collected: Boolean = false
)

data class HouseStructure(
    val id: Int,
    val stateId: String,
    val stateName: String,
    val x: Float, // center X
    val y: Float, // center Y
    val width: Float = 112f,
    val height: Float = 86f,
    val roofHex: Long = 0xFF8B4513L,
    val walls: List<ObstacleRect>
)

data class ObstacleRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val label: String
)

data class Combatant(
    val id: Int,
    val name: String,
    val teamId: Int,
    val isPlayer: Boolean,
    var x: Float,
    var y: Float,
    var aimAngleRad: Float = 0f,
    var hp: Float = 100f,
    val maxHp: Float = 100f,
    var armor: Float = 50f,
    val maxArmor: Float = 100f,
    var alive: Boolean = true,
    var downed: Boolean = false,
    var bleedTimerSec: Float = 18f,
    var reviveProgress: Float = 0f,
    var stance: Stance = Stance.STANDING,
    var jumpOffset: Float = 0f,
    var jumpVel: Float = 0f,
    var primaryWeaponId: String = "m4a1",
    var secondaryWeaponId: String = "mp40",
    var activeSlot: Int = 0, // 0 primary, 1 secondary
    var primaryAmmoInMag: Int = 30,
    var secondaryAmmoInMag: Int = 28,
    var reserveAmmo: Int = 140,
    var medkits: Int = 2,
    var backpackLevel: Int = 1,
    var reloadTimerSec: Float = 0f,
    var fireCooldownSec: Float = 0f,
    var healTimerSec: Float = 0f,
    var aiTargetX: Float = WORLD_SIZE / 2f,
    var aiTargetY: Float = WORLD_SIZE / 2f,
    var aiDecisionTimer: Float = 0f,
    var hitFlashSec: Float = 0f,
    var kills: Int = 0,
    var damageDealt: Int = 0
) {
    fun currentWeaponId(): String = if (activeSlot == 0) primaryWeaponId else secondaryWeaponId
    fun currentWeapon(): WeaponSpec = GameCatalog.weaponById(currentWeaponId())
    fun currentAmmo(): Int = if (activeSlot == 0) primaryAmmoInMag else secondaryAmmoInMag
    fun setCurrentAmmo(value: Int) {
        if (activeSlot == 0) primaryAmmoInMag = value else secondaryAmmoInMag = value
    }
}

data class BulletTracer(
    val id: Int,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val isPlayerTeam: Boolean,
    var lifeSec: Float,
    val maxLifeSec: Float = 0.14f
)

data class BlastRing(
    val id: Int,
    val x: Float,
    val y: Float,
    val maxRadius: Float,
    var lifeSec: Float,
    val maxLifeSec: Float = 0.45f,
    val isShield: Boolean = false
)

data class FloatingText(
    val id: Int,
    val text: String,
    var x: Float,
    var y: Float,
    val isCrit: Boolean,
    val isHeal: Boolean,
    var lifeSec: Float = 0.85f
)

data class KillFeedEntry(
    val id: Int,
    val killer: String,
    val victim: String,
    val weaponName: String,
    val isZone: Boolean,
    var lifeSec: Float = 5.5f
)

data class MatchSummary(
    val mode: GameMode,
    val placement: Int,
    val totalPlayers: Int,
    val kills: Int,
    val damageDealt: Int,
    val survivalSeconds: Int,
    val revives: Int,
    val victory: Boolean,
    val rpDelta: Int = 0,
    val stateVisited: String = "INDIA"
)

data class GameSnapshot(
    val phase: Int = 1,
    val zoneX: Float = WORLD_SIZE / 2f,
    val zoneY: Float = WORLD_SIZE / 2f,
    val zoneRadius: Float = WORLD_SIZE * 0.50f,
    val targetZoneX: Float = WORLD_SIZE * 0.46f,
    val targetZoneY: Float = WORLD_SIZE * 0.50f,
    val targetZoneRadius: Float = WORLD_SIZE * 0.30f,
    val zoneCountdownSec: Float = 24f,
    val zoneShrinking: Boolean = false,
    val aliveCount: Int = GameCatalog.TOTAL_PLAYERS,
    val totalPlayers: Int = GameCatalog.TOTAL_PLAYERS,
    val elapsedSec: Float = 0f,
    val combatants: List<Combatant> = emptyList(),
    val loot: List<LootItem> = emptyList(),
    val houses: List<HouseStructure> = emptyList(),
    val tracers: List<BulletTracer> = emptyList(),
    val blasts: List<BlastRing> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val killFeed: List<KillFeedEntry> = emptyList(),
    val obstacles: List<ObstacleRect> = emptyList(),
    val cameraX: Float = WORLD_SIZE / 2f,
    val cameraY: Float = WORLD_SIZE / 2f,
    val hitmarkerTimer: Float = 0f,
    val damageFlashTimer: Float = 0f,
    val insideStorm: Boolean = false,
    val insideHouseState: String? = null,
    val nearbyLootHint: String? = null,
    val nearbyReviveTarget: String? = null,
    val spectatingName: String? = null,
    val playerEliminated: Boolean = false,
    val matchEnded: Boolean = false,
    val summary: MatchSummary? = null,
    val playerKills: Int = 0,
    val playerDamage: Int = 0,
    val playerRevives: Int = 0,
    val currentStateName: String = "MADHYA PRADESH",
    val squadMessages: List<SquadChatMessage> = emptyList()
)

class BattleRoyaleEngine(
    val mode: GameMode,
    private val playerName: String,
    private val primaryWeaponId: String,
    private val secondaryWeaponId: String,
    private val equippedBackpackId: String,
    private val sensitivityPct: Int,
    private val onShotFired: (String) -> Unit,
    private val onHitConfirmed: () -> Unit,
    private val onLootPicked: () -> Unit,
    private val onReloadTriggered: () -> Unit,
    private val onZoneAlert: () -> Unit
) {
    private val rng = Random(System.currentTimeMillis())
    private var nextTracerId = 1
    private var nextBlastId = 1
    private var nextTextId = 1
    private var nextFeedId = 1
    private var nextMsgId = 1

    private val houses = mutableListOf<HouseStructure>()
    private val obstacles = mutableListOf<ObstacleRect>()
    private val combatants = mutableListOf<Combatant>()
    private val loot = mutableListOf<LootItem>()
    private val tracers = mutableListOf<BulletTracer>()
    private val blasts = mutableListOf<BlastRing>()
    private val floatingTexts = mutableListOf<FloatingText>()
    private val killFeed = mutableListOf<KillFeedEntry>()
    private val squadMessages = mutableListOf<SquadChatMessage>()

    private var phase = 1
    private var zoneX = WORLD_SIZE * 0.48f
    private var zoneY = WORLD_SIZE * 0.50f
    private var zoneRadius = WORLD_SIZE * 0.48f
    private var targetZoneX = WORLD_SIZE * (0.38f + rng.nextFloat() * 0.22f)
    private var targetZoneY = WORLD_SIZE * (0.40f + rng.nextFloat() * 0.22f)
    private var targetZoneRadius = WORLD_SIZE * 0.28f
    private var zoneCountdownSec = 22f
    private var zoneShrinking = false
    private var elapsedSec = 0f

    private var hitmarkerTimer = 0f
    private var damageFlashTimer = 0f
    private var playerRevives = 0
    private var matchEnded = false
    private var summary: MatchSummary? = null
    private var spectateTargetId: Int? = null
    private var playerPlacement: Int? = null
    private var lastStateName = "MADHYA PRADESH"

    private val roofColors = listOf(0xFF9A3412L, 0xFF7C2D12L, 0xFF92400EL, 0xFF3F6212L, 0xFF1E3A8AL, 0xFF831843L)

    init {
        buildHousesAcrossAllStates()
        spawnCombatants()
        spawnHouseAndStateLoot()
        if (mode.teamSize > 1) {
            squadMessages.add(
                SquadChatMessage(
                    id = "sq_${nextMsgId++}",
                    sender = combatants.firstOrNull { it.teamId == 0 && !it.isPlayer }?.name ?: "ARJUN",
                    text = "India Map live! Enter houses to loot weapons!",
                    isMine = false,
                    isQuickRadio = true
                )
            )
        }
    }

    private fun buildHousesAcrossAllStates() {
        var hid = 1
        GameCatalog.indiaStates.forEach { state ->
            val sx = state.xNorm * WORLD_SIZE
            val sy = state.yNorm * WORLD_SIZE
            val count = state.houseCount
            for (hIdx in 0 until count) {
                val offsetX = if (count == 2) (if (hIdx == 0) -66f else 66f) else 0f
                val offsetY = if (count == 2) (if (hIdx == 0) -24f else 28f) else 0f
                val hx = (sx + offsetX).coerceIn(220f, WORLD_SIZE - 220f)
                val hy = (sy + offsetY).coerceIn(220f, WORLD_SIZE - 220f)
                val w = 104f
                val h = 78f
                val t = 9f
                val doorHalf = 22f // Wide open doorway on bottom wall so player can walk inside!
                val left = hx - w / 2f
                val right = hx + w / 2f
                val top = hy - h / 2f
                val bottom = hy + h / 2f

                val walls = listOf(
                    ObstacleRect(left, top, right, top + t, "${state.shortName}-N"),
                    ObstacleRect(left, top, left + t, bottom, "${state.shortName}-W"),
                    ObstacleRect(right - t, top, right, bottom, "${state.shortName}-E"),
                    ObstacleRect(left, bottom - t, hx - doorHalf, bottom, "${state.shortName}-SW"),
                    ObstacleRect(hx + doorHalf, bottom - t, right, bottom, "${state.shortName}-SE")
                )
                val roof = roofColors[(hid + hIdx) % roofColors.size]
                houses.add(HouseStructure(hid++, state.id, state.name, hx, hy, w, h, roof, walls))
                obstacles.addAll(walls)
            }
        }
    }

    private fun spawnCombatants() {
        val total = GameCatalog.TOTAL_PLAYERS // 40 players!
        val teamSize = mode.teamSize
        val playerTeam = 0

        val backpack = GameCatalog.backpackById(equippedBackpackId)
        val pWeapon = GameCatalog.weaponById(primaryWeaponId)
        val sWeapon = GameCatalog.weaponById(secondaryWeaponId)

        // Player spawns right outside a house in Madhya Pradesh (heart of India!)
        val centerHouse = houses.firstOrNull { it.stateId == "mp" } ?: houses.first()
        val playerSpawn = findSafePoint(centerHouse.x, centerHouse.y + 82f, 24f)

        combatants.add(
            Combatant(
                id = 0,
                name = playerName.ifBlank { "Survivor" },
                teamId = playerTeam,
                isPlayer = true,
                x = playerSpawn.first,
                y = playerSpawn.second,
                primaryWeaponId = pWeapon.id,
                secondaryWeaponId = sWeapon.id,
                primaryAmmoInMag = pWeapon.magazineSize,
                secondaryAmmoInMag = sWeapon.magazineSize,
                reserveAmmo = 120 + backpack.extraAmmo,
                armor = 50f,
                medkits = 2 + backpack.extraMedkits,
                backpackLevel = backpack.levelTag.lastOrNull()?.digitToIntOrNull() ?: 1
            )
        )

        val weaponPool = GameCatalog.weapons
        val names = GameCatalog.indiaBotNames
        for (i in 1 until total) {
            val team = i / teamSize
            val isAlly = team == playerTeam
            val baseX: Float
            val baseY: Float
            if (isAlly) {
                val angle = (i * 2.1f)
                baseX = playerSpawn.first + cos(angle) * 74f
                baseY = playerSpawn.second + sin(angle) * 58f
            } else {
                val st = GameCatalog.indiaStates[i % GameCatalog.indiaStates.size]
                baseX = st.xNorm * WORLD_SIZE + (rng.nextFloat() - 0.5f) * 140f
                baseY = st.yNorm * WORLD_SIZE + (rng.nextFloat() - 0.5f) * 140f
            }
            val pos = findSafePoint(baseX, baseY, 55f)
            val wp = weaponPool[rng.nextInt(weaponPool.size)]
            val sp = weaponPool[rng.nextInt(weaponPool.size)]
            val rawName = names[i % names.size]
            combatants.add(
                Combatant(
                    id = i,
                    name = if (isAlly) "SQUAD-$rawName" else rawName,
                    teamId = team,
                    isPlayer = false,
                    x = pos.first,
                    y = pos.second,
                    primaryWeaponId = wp.id,
                    secondaryWeaponId = sp.id,
                    primaryAmmoInMag = wp.magazineSize,
                    secondaryAmmoInMag = sp.magazineSize,
                    reserveAmmo = 160,
                    armor = if (isAlly) 60f else (20f + rng.nextInt(3) * 20f),
                    aiTargetX = WORLD_SIZE * 0.46f + (rng.nextFloat() - 0.5f) * 700f,
                    aiTargetY = WORLD_SIZE * 0.50f + (rng.nextFloat() - 0.5f) * 700f
                )
            )
        }
    }

    private fun spawnHouseAndStateLoot() {
        var id = 1
        val allWeapons = GameCatalog.weapons

        // GUARANTEED weapon + survival item INSIDE EVERY HOUSE across all 28 Indian states!
        houses.forEachIndexed { idx, house ->
            val weapon1 = allWeapons[idx % allWeapons.size]
            val weapon2 = allWeapons[(idx * 5 + 3) % allWeapons.size]
            loot.add(
                LootItem(
                    id = id++,
                    kind = LootKind.WEAPON,
                    x = house.x - 24f,
                    y = house.y - 10f,
                    weaponId = weapon1.id,
                    tier = 3,
                    houseId = house.id
                )
            )
            loot.add(
                LootItem(
                    id = id++,
                    kind = LootKind.WEAPON,
                    x = house.x + 24f,
                    y = house.y - 10f,
                    weaponId = weapon2.id,
                    tier = 2,
                    houseId = house.id
                )
            )
            val bonusKind = when (idx % 4) {
                0 -> LootKind.ARMOR
                1 -> LootKind.MEDKIT
                2 -> LootKind.AMMO
                else -> LootKind.BACKPACK
            }
            loot.add(
                LootItem(
                    id = id++,
                    kind = bonusKind,
                    x = house.x,
                    y = house.y + 16f,
                    tier = if (bonusKind == LootKind.BACKPACK) 3 else 2,
                    houseId = house.id
                )
            )
        }

        // Extra outdoor loot near player spawn
        val p = combatants.first()
        loot.add(LootItem(id++, LootKind.MEDKIT, p.x - 42f, p.y + 10f, tier = 1))
        loot.add(LootItem(id++, LootKind.AMMO, p.x + 42f, p.y + 10f, tier = 1))
    }

    private fun findSafePoint(cx: Float, cy: Float, jitter: Float): Pair<Float, Float> {
        repeat(14) {
            val px = (cx + (rng.nextFloat() - 0.5f) * jitter * 2f).coerceIn(220f, WORLD_SIZE - 220f)
            val py = (cy + (rng.nextFloat() - 0.5f) * jitter * 2f).coerceIn(220f, WORLD_SIZE - 220f)
            if (!hitsObstacle(px, py, 18f)) return px to py
        }
        return cx.coerceIn(220f, WORLD_SIZE - 220f) to cy.coerceIn(220f, WORLD_SIZE - 220f)
    }

    private fun hitsObstacle(x: Float, y: Float, radius: Float): Boolean {
        return obstacles.any { o ->
            x + radius > o.left && x - radius < o.right && y + radius > o.top && y - radius < o.bottom
        }
    }

    fun step(
        dtSec: Float,
        moveX: Float,
        moveY: Float,
        aimX: Float,
        aimY: Float,
        isFiring: Boolean
    ): GameSnapshot {
        val dt = dtSec.coerceIn(0.001f, 0.05f)
        if (!matchEnded) {
            elapsedSec += dt
            updateSafeZone(dt)
            updatePlayer(dt, moveX, moveY, aimX, aimY, isFiring)
            updateBots(dt)
            updateEffects(dt)
            checkMatchOutcome()
        } else {
            updateEffects(dt)
        }

        val player = combatants.first()
        val focus = when {
            player.alive -> player
            spectateTargetId != null -> combatants.firstOrNull { it.id == spectateTargetId && it.alive }
                ?: combatants.firstOrNull { it.alive }
            else -> combatants.firstOrNull { it.alive } ?: player
        }
        spectateTargetId = if (!player.alive) focus?.id else null

        val nearbyLoot = if (player.alive) findNearbyLoot(player) else null
        val nearbyRevive = if (player.alive && mode.reviveEnabled) findDownedAlly(player) else null
        val insideHouse = houses.firstOrNull { h ->
            player.x in (h.x - h.width / 2f)..(h.x + h.width / 2f) &&
                player.y in (h.y - h.height / 2f)..(h.y + h.height / 2f)
        }?.stateName

        val distFromZone = hypot(player.x - zoneX, player.y - zoneY)
        val insideStorm = distFromZone > zoneRadius
        val aliveCount = combatants.count { it.alive }

        val stateName = GameCatalog.indiaStates.minByOrNull {
            hypot(player.x - it.xNorm * WORLD_SIZE, player.y - it.yNorm * WORLD_SIZE)
        }?.name?.uppercase() ?: "INDIA"
        lastStateName = stateName

        return GameSnapshot(
            phase = phase,
            zoneX = zoneX,
            zoneY = zoneY,
            zoneRadius = zoneRadius,
            targetZoneX = targetZoneX,
            targetZoneY = targetZoneY,
            targetZoneRadius = targetZoneRadius,
            zoneCountdownSec = zoneCountdownSec,
            zoneShrinking = zoneShrinking,
            aliveCount = aliveCount,
            totalPlayers = combatants.size,
            elapsedSec = elapsedSec,
            combatants = combatants.map { it.copy() },
            loot = loot.filter { !it.collected }.toList(),
            houses = houses,
            tracers = tracers.toList(),
            blasts = blasts.toList(),
            floatingTexts = floatingTexts.toList(),
            killFeed = killFeed.toList(),
            obstacles = obstacles,
            cameraX = focus?.x ?: WORLD_SIZE / 2f,
            cameraY = focus?.y ?: WORLD_SIZE / 2f,
            hitmarkerTimer = hitmarkerTimer,
            damageFlashTimer = damageFlashTimer,
            insideStorm = insideStorm && player.alive,
            insideHouseState = insideHouse,
            nearbyLootHint = nearbyLoot?.let { item ->
                when (item.kind) {
                    LootKind.WEAPON -> "EQUIP ${GameCatalog.weaponById(item.weaponId ?: "m4a1").name}"
                    LootKind.ARMOR -> "ARMOR LV.${item.tier}"
                    LootKind.MEDKIT -> "MEDKIT +55 HP"
                    LootKind.AMMO -> "AMMO +45"
                    LootKind.BACKPACK -> "BAG LV.${item.tier} +AMMO"
                }
            },
            nearbyReviveTarget = nearbyRevive?.name,
            spectatingName = if (!player.alive && !matchEnded) focus?.name else null,
            playerEliminated = !player.alive,
            matchEnded = matchEnded,
            summary = summary,
            playerKills = player.kills,
            playerDamage = player.damageDealt,
            playerRevives = playerRevives,
            currentStateName = stateName,
            squadMessages = squadMessages.takeLast(8)
        )
    }

    fun sendSquadMessage(rawText: String, isQuickRadio: Boolean = false) {
        val text = rawText.trim().take(80)
        if (text.isEmpty()) return
        val player = combatants.first()
        squadMessages.add(
            SquadChatMessage(
                id = "sq_${nextMsgId++}",
                sender = player.name.uppercase(),
                text = text,
                isMine = true,
                isQuickRadio = isQuickRadio
            )
        )
        if (squadMessages.size > 20) squadMessages.removeAt(0)

        // Alive squadmate gives contextual radio confirmation
        val ally = combatants.firstOrNull { !it.isPlayer && it.alive && it.teamId == player.teamId }
        if (ally != null) {
            val reply = when {
                text.contains("medkit", ignoreCase = true) -> "On my way with medkit!"
                text.contains("house", ignoreCase = true) -> "Copy! Checking house near $lastStateName."
                text.contains("enemy", ignoreCase = true) -> "I see them! Providing cover fire."
                text.contains("zone", ignoreCase = true) -> "Rotating into safe zone now!"
                text.contains("weapon", ignoreCase = true) -> "Heading there to loot!"
                else -> "Copy that! Moving with you."
            }
            squadMessages.add(
                SquadChatMessage(
                    id = "sq_${nextMsgId++}",
                    sender = ally.name.removePrefix("SQUAD-"),
                    text = reply,
                    isMine = false,
                    isQuickRadio = true
                )
            )
            if (squadMessages.size > 20) squadMessages.removeAt(0)
        }
    }

    private fun updateSafeZone(dt: Float) {
        if (!zoneShrinking) {
            zoneCountdownSec -= dt
            if (zoneCountdownSec <= 0f) {
                zoneShrinking = true
                zoneCountdownSec = 20f
                onZoneAlert()
            }
        } else {
            zoneCountdownSec -= dt
            val progress = (dt / max(zoneCountdownSec + dt, 0.5f)).coerceIn(0f, 1f)
            zoneX += (targetZoneX - zoneX) * progress
            zoneY += (targetZoneY - zoneY) * progress
            zoneRadius += (targetZoneRadius - zoneRadius) * progress
            if (zoneCountdownSec <= 0f) {
                zoneX = targetZoneX
                zoneY = targetZoneY
                zoneRadius = targetZoneRadius
                zoneShrinking = false
                phase = (phase + 1).coerceAtMost(5)
                zoneCountdownSec = 16f
                targetZoneRadius = max(70f, zoneRadius * 0.56f)
                val shift = zoneRadius * 0.25f
                targetZoneX = (zoneX + (rng.nextFloat() - 0.5f) * shift).coerceIn(380f, WORLD_SIZE - 380f)
                targetZoneY = (zoneY + (rng.nextFloat() - 0.5f) * shift).coerceIn(380f, WORLD_SIZE - 380f)
            }
        }

        val stormDps = 2.6f + phase * 1.8f
        combatants.forEach { c ->
            if (!c.alive) return@forEach
            val d = hypot(c.x - zoneX, c.y - zoneY)
            if (d > zoneRadius) {
                c.hp -= stormDps * dt
                if (c.isPlayer) damageFlashTimer = max(damageFlashTimer, 0.16f)
                if (c.hp <= 0f) {
                    eliminateCombatant(c, null, "THE STORM", isZone = true)
                }
            }
        }
    }

    private fun updatePlayer(dt: Float, moveX: Float, moveY: Float, aimX: Float, aimY: Float, isFiring: Boolean) {
        val player = combatants.first()
        if (!player.alive) return

        tickTimers(player, dt)

        if (player.downed) {
            player.bleedTimerSec -= dt
            if (player.bleedTimerSec <= 0f) {
                eliminateCombatant(player, null, "BLEED OUT", isZone = false)
            }
            return
        }

        val magMove = hypot(moveX, moveY).coerceAtMost(1f)
        if (magMove > 0.08f) {
            val sensScale = (0.85f + (sensitivityPct / 100f) * 0.2f).coerceIn(0.85f, 1.2f)
            val speed = 185f * player.stance.speedMult * sensScale
            moveWithCollision(player, (moveX / max(magMove, 1f)) * speed * dt, (moveY / max(magMove, 1f)) * speed * dt)
            if (hypot(aimX, aimY) < 0.15f) {
                player.aimAngleRad = atan2(moveY, moveX)
            }
        }

        if (hypot(aimX, aimY) > 0.15f) {
            player.aimAngleRad = atan2(aimY, aimX)
        }

        if (player.healTimerSec > 0f) {
            player.healTimerSec -= dt
            if (player.healTimerSec <= 0f && player.medkits > 0) {
                player.medkits -= 1
                player.hp = min(player.maxHp, player.hp + 55f)
                floatingTexts.add(FloatingText(nextTextId++, "+55 HP", player.x, player.y - 24f, false, true))
                onLootPicked()
            }
        }

        // Auto-pickup ammo, armor, medkits, and backpacks when walking over them
        loot.filter { !it.collected }.forEach { item ->
            if (hypot(player.x - item.x, player.y - item.y) < 30f && item.kind != LootKind.WEAPON) {
                applyLoot(player, item)
            }
        }

        if (isFiring) {
            tryFire(player)
        }
    }

    private fun updateBots(dt: Float) {
        val aliveList = combatants.filter { it.alive }
        val player = combatants.first()
        combatants.forEach { bot ->
            if (bot.isPlayer || !bot.alive) return@forEach
            tickTimers(bot, dt)

            if (bot.downed) {
                bot.bleedTimerSec -= dt
                if (bot.bleedTimerSec <= 0f) {
                    eliminateCombatant(bot, null, "BLEED OUT", isZone = false)
                }
                return@forEach
            }

            bot.aiDecisionTimer -= dt
            val distZone = hypot(bot.x - zoneX, bot.y - zoneY)
            if (distZone > zoneRadius * 0.86f) {
                bot.aiTargetX = targetZoneX + (rng.nextFloat() - 0.5f) * (targetZoneRadius * 0.6f)
                bot.aiTargetY = targetZoneY + (rng.nextFloat() - 0.5f) * (targetZoneRadius * 0.6f)
            } else if (bot.aiDecisionTimer <= 0f) {
                bot.aiDecisionTimer = 2.0f + rng.nextFloat() * 2.2f
                val angle = rng.nextFloat() * (2f * PI.toFloat())
                val r = rng.nextFloat() * min(zoneRadius * 0.72f, 520f)
                bot.aiTargetX = (zoneX + cos(angle) * r).coerceIn(220f, WORLD_SIZE - 220f)
                bot.aiTargetY = (zoneY + sin(angle) * r).coerceIn(220f, WORLD_SIZE - 220f)
            }

            val enemy = aliveList
                .filter { it.teamId != bot.teamId && !it.downed }
                .minByOrNull { hypot(it.x - bot.x, it.y - bot.y) }
            val enemyDist = enemy?.let { hypot(it.x - bot.x, it.y - bot.y) } ?: Float.MAX_VALUE

            val moveTx: Float
            val moveTy: Float
            if (bot.teamId == player.teamId && player.alive && hypot(player.x - bot.x, player.y - bot.y) > 130f && enemyDist > 320f) {
                moveTx = player.x + (bot.id % 3 - 1) * 48f
                moveTy = player.y - 32f
            } else if (enemy != null && enemyDist in 130f..360f && distZone <= zoneRadius * 0.85f) {
                moveTx = bot.x + (rng.nextFloat() - 0.5f) * 80f
                moveTy = bot.y + (rng.nextFloat() - 0.5f) * 80f
            } else {
                moveTx = bot.aiTargetX
                moveTy = bot.aiTargetY
            }

            val dx = moveTx - bot.x
            val dy = moveTy - bot.y
            val dist = hypot(dx, dy)
            if (dist > 14f) {
                val spd = 112f
                moveWithCollision(bot, (dx / dist) * spd * dt, (dy / dist) * spd * dt)
            }

            if (enemy != null && enemyDist < min(bot.currentWeapon().rangeWorld * 0.85f, 380f)) {
                val angleToEnemy = atan2(enemy.y - bot.y, enemy.x - bot.x)
                bot.aimAngleRad = angleToEnemy + (rng.nextFloat() - 0.5f) * 0.25f
                if (bot.currentAmmo() <= 0 && bot.reloadTimerSec <= 0f) {
                    startReload(bot)
                } else if (rng.nextFloat() < 0.075f) {
                    tryFire(bot)
                }
            } else if (dist > 14f) {
                bot.aimAngleRad = atan2(dy, dx)
            }
        }
    }

    private fun tickTimers(c: Combatant, dt: Float) {
        if (c.fireCooldownSec > 0f) c.fireCooldownSec = max(0f, c.fireCooldownSec - dt)
        if (c.hitFlashSec > 0f) c.hitFlashSec = max(0f, c.hitFlashSec - dt)
        if (c.jumpOffset > 0f || c.jumpVel != 0f) {
            c.jumpOffset += c.jumpVel * dt
            c.jumpVel -= 520f * dt
            if (c.jumpOffset <= 0f) {
                c.jumpOffset = 0f
                c.jumpVel = 0f
            }
        }
        if (c.reloadTimerSec > 0f) {
            c.reloadTimerSec -= dt
            if (c.reloadTimerSec <= 0f) {
                val mag = c.currentWeapon().magazineSize
                val needed = mag - c.currentAmmo()
                val loaded = min(needed, c.reserveAmmo)
                c.setCurrentAmmo(c.currentAmmo() + loaded)
                c.reserveAmmo -= loaded
            }
        }
    }

    private fun moveWithCollision(c: Combatant, dx: Float, dy: Float) {
        val radius = 14f * c.stance.radiusMult
        val nx = (c.x + dx).coerceIn(190f, WORLD_SIZE - 190f)
        if (!hitsObstacle(nx, c.y, radius) || c.jumpOffset > 10f) c.x = nx
        val ny = (c.y + dy).coerceIn(190f, WORLD_SIZE - 190f)
        if (!hitsObstacle(c.x, ny, radius) || c.jumpOffset > 10f) c.y = ny
    }

    private fun tryFire(shooter: Combatant) {
        if (shooter.reloadTimerSec > 0f || shooter.fireCooldownSec > 0f || shooter.downed) return
        val weapon = shooter.currentWeapon()
        if (shooter.currentAmmo() <= 0) {
            startReload(shooter)
            return
        }
        shooter.setCurrentAmmo(shooter.currentAmmo() - 1)
        shooter.fireCooldownSec = weapon.fireRateMs / 1000f

        // Special handling for Throwables (Frag Grenade & Gloo Shield)
        if (weapon.category == WeaponCategory.THROWABLE) {
            if (weapon.id == "gloo_wall") {
                shooter.armor = min(shooter.maxArmor, shooter.armor + 40f)
                blasts.add(BlastRing(nextBlastId++, shooter.x, shooter.y, 70f, 0.45f, 0.45f, isShield = true))
                if (shooter.isPlayer) {
                    floatingTexts.add(FloatingText(nextTextId++, "GLOO +40 ARMOR", shooter.x, shooter.y - 24f, false, true))
                    onLootPicked()
                }
            } else {
                val tx = shooter.x + cos(shooter.aimAngleRad) * 180f
                val ty = shooter.y + sin(shooter.aimAngleRad) * 180f
                blasts.add(BlastRing(nextBlastId++, tx, ty, 125f, 0.48f, 0.48f, isShield = false))
                if (shooter.isPlayer) onShotFired(weapon.category.name)
                combatants.filter { it.alive && it.teamId != shooter.teamId }.forEach { victim ->
                    if (hypot(victim.x - tx, victim.y - ty) <= 125f) {
                        applyDamage(shooter, victim, weapon.damage.toFloat(), weapon.name)
                    }
                }
            }
            if (shooter.currentAmmo() == 0 && shooter.reserveAmmo > 0) startReload(shooter)
            return
        }

        if (shooter.isPlayer) onShotFired(weapon.category.name)

        repeat(weapon.pellets) {
            val spreadRad = Math.toRadians((weapon.spreadDeg * shooter.stance.spreadMult).toDouble()).toFloat()
            val angle = shooter.aimAngleRad + (rng.nextFloat() - 0.5f) * spreadRad * 2f
            val dirX = cos(angle)
            val dirY = sin(angle)
            val startX = shooter.x + dirX * 16f
            val startY = shooter.y + dirY * 16f
            var hitX = startX + dirX * weapon.rangeWorld
            var hitY = startY + dirY * weapon.rangeWorld

            val step = 12f
            var dist = step
            while (dist <= weapon.rangeWorld) {
                val px = startX + dirX * dist
                val py = startY + dirY * dist
                if (weapon.category != WeaponCategory.MELEE && hitsObstacle(px, py, 2f)) {
                    hitX = px
                    hitY = py
                    break
                }
                val victim = combatants.firstOrNull { c ->
                    c.alive && c.teamId != shooter.teamId && hypot(c.x - px, c.y - py) < 18f * c.stance.radiusMult
                }
                if (victim != null) {
                    hitX = px
                    hitY = py
                    val dmgMult = if (shooter.isPlayer) 1.0f else 0.36f
                    val falloff = (1f - (dist / weapon.rangeWorld) * 0.25f).coerceIn(0.65f, 1f)
                    val totalDmg = (weapon.damage * dmgMult * falloff).coerceAtLeast(4f)
                    applyDamage(shooter, victim, totalDmg, weapon.name)
                    break
                }
                dist += step
            }
            tracers.add(BulletTracer(nextTracerId++, startX, startY, hitX, hitY, shooter.teamId == 0, 0.13f))
        }

        if (shooter.currentAmmo() == 0 && shooter.reserveAmmo > 0) {
            startReload(shooter)
        }
    }

    private fun applyDamage(attacker: Combatant, victim: Combatant, rawDmg: Float, weaponName: String) {
        val armorAbsorb = if (victim.armor > 0f) min(victim.armor, rawDmg * 0.45f) else 0f
        victim.armor = max(0f, victim.armor - armorAbsorb)
        val hpDmg = rawDmg - armorAbsorb
        victim.hp -= hpDmg
        victim.hitFlashSec = 0.15f

        val intDmg = rawDmg.toInt().coerceAtLeast(1)
        attacker.damageDealt += intDmg

        if (attacker.isPlayer) {
            hitmarkerTimer = 0.16f
            onHitConfirmed()
            floatingTexts.add(
                FloatingText(
                    id = nextTextId++,
                    text = "-$intDmg",
                    x = victim.x + (rng.nextFloat() - 0.5f) * 16f,
                    y = victim.y - 20f,
                    isCrit = rawDmg >= 40f,
                    isHeal = false
                )
            )
        }
        if (victim.isPlayer) {
            damageFlashTimer = 0.24f
        }

        if (victim.hp <= 0f) {
            val hasLivingTeammate = mode.reviveEnabled && combatants.any {
                it.alive && !it.downed && it.teamId == victim.teamId && it.id != victim.id
            }
            if (hasLivingTeammate && !victim.downed) {
                victim.downed = true
                victim.hp = 35f
                victim.bleedTimerSec = 18f
            } else {
                eliminateCombatant(victim, attacker, weaponName, isZone = false)
            }
        }
    }

    private fun eliminateCombatant(victim: Combatant, killer: Combatant?, weaponName: String, isZone: Boolean) {
        if (!victim.alive) return
        val remainingBefore = combatants.count { it.alive }
        victim.alive = false
        victim.downed = false
        victim.hp = 0f
        if (victim.isPlayer && playerPlacement == null) {
            playerPlacement = remainingBefore
        }
        if (killer != null && killer.id != victim.id) {
            killer.kills += 1
        }
        killFeed.add(
            0,
            KillFeedEntry(
                id = nextFeedId++,
                killer = killer?.name ?: "STORM",
                victim = victim.name,
                weaponName = weaponName,
                isZone = isZone
            )
        )
        if (killFeed.size > 4) killFeed.removeAt(killFeed.lastIndex)
    }

    private fun applyLoot(c: Combatant, item: LootItem) {
        val idx = loot.indexOfFirst { it.id == item.id }
        if (idx == -1) return
        loot[idx] = item.copy(collected = true)
        when (item.kind) {
            LootKind.ARMOR -> {
                c.armor = min(c.maxArmor, c.armor + item.tier * 28f)
                if (c.isPlayer) floatingTexts.add(FloatingText(nextTextId++, "+ARMOR LV.${item.tier}", c.x, c.y - 24f, false, true))
            }
            LootKind.MEDKIT -> {
                c.medkits += 1
                if (c.isPlayer) floatingTexts.add(FloatingText(nextTextId++, "+1 MEDKIT", c.x, c.y - 24f, false, true))
            }
            LootKind.AMMO -> {
                c.reserveAmmo += 45
                if (c.isPlayer) floatingTexts.add(FloatingText(nextTextId++, "+45 AMMO", c.x, c.y - 24f, false, true))
            }
            LootKind.BACKPACK -> {
                c.backpackLevel = max(c.backpackLevel, item.tier)
                c.reserveAmmo += 60
                c.medkits += 1
                if (c.isPlayer) floatingTexts.add(FloatingText(nextTextId++, "BAG LV.${item.tier}!", c.x, c.y - 24f, true, true))
            }
            LootKind.WEAPON -> {
                val wp = GameCatalog.weaponById(item.weaponId ?: return)
                if (c.activeSlot == 0) {
                    c.primaryWeaponId = wp.id
                    c.primaryAmmoInMag = wp.magazineSize
                } else {
                    c.secondaryWeaponId = wp.id
                    c.secondaryAmmoInMag = wp.magazineSize
                }
                c.reserveAmmo += wp.magazineSize * 2
                if (c.isPlayer) floatingTexts.add(FloatingText(nextTextId++, "EQUIP ${wp.name}", c.x, c.y - 24f, true, false))
            }
        }
        if (c.isPlayer) onLootPicked()
    }

    private fun updateEffects(dt: Float) {
        if (hitmarkerTimer > 0f) hitmarkerTimer = max(0f, hitmarkerTimer - dt)
        if (damageFlashTimer > 0f) damageFlashTimer = max(0f, damageFlashTimer - dt)

        val tIter = tracers.iterator()
        while (tIter.hasNext()) {
            val t = tIter.next()
            t.lifeSec -= dt
            if (t.lifeSec <= 0f) tIter.remove()
        }
        val bIter = blasts.iterator()
        while (bIter.hasNext()) {
            val b = bIter.next()
            b.lifeSec -= dt
            if (b.lifeSec <= 0f) bIter.remove()
        }
        val fIter = floatingTexts.iterator()
        while (fIter.hasNext()) {
            val f = fIter.next()
            f.y -= 28f * dt
            f.lifeSec -= dt
            if (f.lifeSec <= 0f) fIter.remove()
        }
        val kIter = killFeed.iterator()
        while (kIter.hasNext()) {
            val k = kIter.next()
            k.lifeSec -= dt
            if (k.lifeSec <= 0f) kIter.remove()
        }
    }

    private fun checkMatchOutcome() {
        val aliveTeams = combatants.filter { it.alive }.map { it.teamId }.toSet()
        val player = combatants.first()
        if (aliveTeams.size <= 1) {
            finishMatch(victory = player.teamId in aliveTeams && player.alive)
        }
    }

    fun finishMatch(victory: Boolean) {
        if (matchEnded) return
        matchEnded = true
        val player = combatants.first()
        val placement = when {
            victory -> 1
            playerPlacement != null -> playerPlacement!!
            else -> combatants.count { it.alive }.coerceAtLeast(1)
        }
        val baseRp = when {
            placement == 1 -> 120
            placement <= 5 -> 75
            placement <= 10 -> 45
            placement <= 20 -> 25
            else -> 12
        }
        val modeMult = if (mode.isRanked) 2 else 1
        val rpDelta = (baseRp + player.kills * 18 + playerRevives * 15) * modeMult

        summary = MatchSummary(
            mode = mode,
            placement = placement,
            totalPlayers = combatants.size,
            kills = player.kills,
            damageDealt = player.damageDealt,
            survivalSeconds = elapsedSec.toInt(),
            revives = playerRevives,
            victory = placement == 1,
            rpDelta = rpDelta,
            stateVisited = lastStateName
        )
    }

    fun exitToResults() {
        val player = combatants.first()
        finishMatch(victory = player.alive && combatants.filter { it.alive }.map { it.teamId }.toSet().size <= 1)
    }

    fun triggerReload() {
        val player = combatants.first()
        if (player.alive && !player.downed) startReload(player)
    }

    private fun startReload(c: Combatant) {
        val wp = c.currentWeapon()
        if (c.reloadTimerSec > 0f || c.currentAmmo() >= wp.magazineSize || c.reserveAmmo <= 0) return
        c.reloadTimerSec = wp.reloadMs / 1000f
        if (c.isPlayer) onReloadTriggered()
    }

    fun switchWeapon() {
        val player = combatants.first()
        if (!player.alive) return
        player.activeSlot = if (player.activeSlot == 0) 1 else 0
        player.reloadTimerSec = 0f
        onReloadTriggered()
    }

    fun setStance(stance: Stance) {
        val player = combatants.first()
        if (!player.alive || player.downed) return
        player.stance = if (player.stance == stance && stance != Stance.STANDING) Stance.STANDING else stance
    }

    fun triggerJump() {
        val player = combatants.first()
        if (!player.alive || player.downed || player.jumpOffset > 0f) return
        player.stance = Stance.STANDING
        player.jumpVel = 240f
    }

    fun triggerHeal() {
        val player = combatants.first()
        if (!player.alive || player.downed || player.medkits <= 0 || player.hp >= player.maxHp || player.healTimerSec > 0f) return
        player.healTimerSec = 1.5f
    }

    private fun findNearbyLoot(player: Combatant): LootItem? =
        loot.filter { !it.collected }.minByOrNull { hypot(it.x - player.x, it.y - player.y) }
            ?.takeIf { hypot(it.x - player.x, it.y - player.y) < 58f }

    private fun findDownedAlly(player: Combatant): Combatant? =
        combatants.firstOrNull {
            !it.isPlayer && it.alive && it.downed && it.teamId == player.teamId &&
                hypot(it.x - player.x, it.y - player.y) < 76f
        }

    fun interactPickupOrRevive() {
        val player = combatants.first()
        if (!player.alive || player.downed) return
        val downed = findDownedAlly(player)
        if (downed != null) {
            downed.downed = false
            downed.hp = 60f
            downed.reviveProgress = 0f
            playerRevives += 1
            floatingTexts.add(FloatingText(nextTextId++, "REVIVED!", downed.x, downed.y - 24f, true, true))
            onLootPicked()
            return
        }
        val item = findNearbyLoot(player)
        if (item != null) {
            applyLoot(player, item)
        }
    }

    fun cycleSpectate() {
        val alive = combatants.filter { it.alive }
        if (alive.isEmpty()) return
        val idx = alive.indexOfFirst { it.id == spectateTargetId }
        spectateTargetId = alive[(idx + 1) % alive.size].id
    }
}
