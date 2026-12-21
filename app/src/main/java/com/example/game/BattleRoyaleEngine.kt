package com.example.game

import com.example.model.GameCatalog
import com.example.model.GameMode
import com.example.model.WeaponSpec
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

const val WORLD_SIZE = 2000f

enum class Stance(val label: String, val speedMult: Float, val spreadMult: Float, val radiusMult: Float) {
    STANDING("STAND", 1.0f, 1.0f, 1.0f),
    SPRINTING("SPRINT", 1.38f, 1.55f, 1.05f),
    CROUCHING("CROUCH", 0.68f, 0.72f, 0.85f),
    PRONE("PRONE", 0.40f, 0.45f, 0.72f)
}

enum class LootKind(val shortLabel: String) {
    WEAPON("WPN"),
    ARMOR("ARM"),
    MEDKIT("MED"),
    AMMO("AMO")
}

data class LootItem(
    val id: Int,
    val kind: LootKind,
    val x: Float,
    val y: Float,
    val weaponId: String? = null,
    val tier: Int = 1,
    val collected: Boolean = false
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
    var armor: Float = 40f,
    val maxArmor: Float = 100f,
    var alive: Boolean = true,
    var downed: Boolean = false,
    var bleedTimerSec: Float = 18f,
    var reviveProgress: Float = 0f,
    var stance: Stance = Stance.STANDING,
    var jumpOffset: Float = 0f,
    var jumpVel: Float = 0f,
    var primaryWeaponId: String = "m4_vector",
    var secondaryWeaponId: String = "nova_12g",
    var activeSlot: Int = 0, // 0 primary, 1 secondary
    var primaryAmmoInMag: Int = 30,
    var secondaryAmmoInMag: Int = 8,
    var reserveAmmo: Int = 90,
    var medkits: Int = 2,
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

data class ObstacleRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val label: String
)

data class MatchSummary(
    val mode: GameMode,
    val placement: Int,
    val totalPlayers: Int,
    val kills: Int,
    val damageDealt: Int,
    val survivalSeconds: Int,
    val revives: Int,
    val victory: Boolean
)

data class GameSnapshot(
    val phase: Int = 1,
    val zoneX: Float = WORLD_SIZE / 2f,
    val zoneY: Float = WORLD_SIZE / 2f,
    val zoneRadius: Float = WORLD_SIZE * 0.56f,
    val targetZoneX: Float = WORLD_SIZE / 2f,
    val targetZoneY: Float = WORLD_SIZE / 2f,
    val targetZoneRadius: Float = WORLD_SIZE * 0.34f,
    val zoneCountdownSec: Float = 24f,
    val zoneShrinking: Boolean = false,
    val aliveCount: Int = 20,
    val totalPlayers: Int = 20,
    val elapsedSec: Float = 0f,
    val combatants: List<Combatant> = emptyList(),
    val loot: List<LootItem> = emptyList(),
    val tracers: List<BulletTracer> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val killFeed: List<KillFeedEntry> = emptyList(),
    val obstacles: List<ObstacleRect> = emptyList(),
    val cameraX: Float = WORLD_SIZE / 2f,
    val cameraY: Float = WORLD_SIZE / 2f,
    val hitmarkerTimer: Float = 0f,
    val damageFlashTimer: Float = 0f,
    val insideStorm: Boolean = false,
    val nearbyLootHint: String? = null,
    val nearbyReviveTarget: String? = null,
    val spectatingName: String? = null,
    val playerEliminated: Boolean = false,
    val matchEnded: Boolean = false,
    val summary: MatchSummary? = null,
    val playerKills: Int = 0,
    val playerDamage: Int = 0,
    val playerRevives: Int = 0,
    val currentPoiName: String = "VERDANT REACH"
)

class BattleRoyaleEngine(
    val mode: GameMode,
    private val playerName: String,
    private val primaryWeaponId: String,
    private val secondaryWeaponId: String,
    private val sensitivityPct: Int,
    private val onShotFired: (String) -> Unit,
    private val onHitConfirmed: () -> Unit,
    private val onLootPicked: () -> Unit,
    private val onReloadTriggered: () -> Unit,
    private val onZoneAlert: () -> Unit
) {
    private val rng = Random(System.currentTimeMillis())
    private var nextTracerId = 1
    private var nextTextId = 1
    private var nextFeedId = 1

    private val obstacles = listOf(
        // Military compound walls/hangars (matches top-left of img_island_map)
        ObstacleRect(320f, 340f, 410f, 430f, "Hangar"),
        ObstacleRect(550f, 520f, 650f, 595f, "Barracks"),
        // Ironbridge City blocks (matches lower-center of img_island_map)
        ObstacleRect(840f, 1140f, 920f, 1220f, "Tower"),
        ObstacleRect(940f, 1260f, 1020f, 1340f, "Plaza"),
        ObstacleRect(1080f, 1160f, 1165f, 1245f, "Bank"),
        ObstacleRect(1100f, 1310f, 1190f, 1385f, "Depot"),
        // Harbor Industrial crates (matches right side of img_island_map)
        ObstacleRect(1480f, 1020f, 1580f, 1105f, "Crane"),
        ObstacleRect(1560f, 1180f, 1665f, 1245f, "Containers"),
        // Coastal Village cottages
        ObstacleRect(320f, 1140f, 390f, 1210f, "Cottage"),
        ObstacleRect(430f, 1240f, 495f, 1300f, "Pier Shed")
    )

    private val combatants = mutableListOf<Combatant>()
    private val loot = mutableListOf<LootItem>()
    private val tracers = mutableListOf<BulletTracer>()
    private val floatingTexts = mutableListOf<FloatingText>()
    private val killFeed = mutableListOf<KillFeedEntry>()

    private var phase = 1
    private var zoneX = WORLD_SIZE / 2f
    private var zoneY = WORLD_SIZE / 2f
    private var zoneRadius = WORLD_SIZE * 0.56f
    private var targetZoneX = WORLD_SIZE * (0.42f + rng.nextFloat() * 0.16f)
    private var targetZoneY = WORLD_SIZE * (0.42f + rng.nextFloat() * 0.16f)
    private var targetZoneRadius = WORLD_SIZE * 0.32f
    private var zoneCountdownSec = 18f
    private var zoneShrinking = false
    private var elapsedSec = 0f

    private var hitmarkerTimer = 0f
    private var damageFlashTimer = 0f
    private var playerRevives = 0
    private var matchEnded = false
    private var summary: MatchSummary? = null
    private var spectateTargetId: Int? = null
    private var playerPlacement: Int? = null

    private val botNames = listOf(
        "Spectre", "Kestrel", "Ghost", "Nomad", "Viper", "Sable", "Raven",
        "Atlas", "Drift", "Echo", "Flint", "Cipher", "Apex", "Zero",
        "Rogue", "Talon", "Wraith", "Bison", "Cobalt", "Pulse"
    )

    init {
        spawnCombatants()
        spawnLoot()
    }

    private fun spawnCombatants() {
        val total = 20
        val teamSize = mode.teamSize
        val playerTeam = 0

        // Player drops near Ironbridge outskirts for immediate action & loot
        val pWeapon = GameCatalog.weaponById(primaryWeaponId)
        val sWeapon = GameCatalog.weaponById(secondaryWeaponId)
        val playerSpawn = findSafePoint(880f, 1040f, 120f)
        combatants.add(
            Combatant(
                id = 0,
                name = playerName.ifBlank { "Operator" },
                teamId = playerTeam,
                isPlayer = true,
                x = playerSpawn.first,
                y = playerSpawn.second,
                primaryWeaponId = pWeapon.id,
                secondaryWeaponId = sWeapon.id,
                primaryAmmoInMag = pWeapon.magazineSize,
                secondaryAmmoInMag = sWeapon.magazineSize,
                reserveAmmo = 120,
                armor = 50f,
                medkits = 2
            )
        )

        val weaponPool = GameCatalog.weapons
        for (i in 1 until total) {
            val team = i / teamSize
            val isAlly = team == playerTeam
            val baseX: Float
            val baseY: Float
            if (isAlly) {
                baseX = playerSpawn.first + (rng.nextFloat() - 0.5f) * 140f
                baseY = playerSpawn.second + (rng.nextFloat() - 0.5f) * 140f
            } else {
                val poi = GameCatalog.islandPois[rng.nextInt(GameCatalog.islandPois.size)]
                baseX = poi.xNorm * WORLD_SIZE + (rng.nextFloat() - 0.5f) * 280f
                baseY = poi.yNorm * WORLD_SIZE + (rng.nextFloat() - 0.5f) * 280f
            }
            val pos = findSafePoint(baseX, baseY, 60f)
            val wp = weaponPool[rng.nextInt(weaponPool.size)]
            val sp = weaponPool[rng.nextInt(weaponPool.size)]
            combatants.add(
                Combatant(
                    id = i,
                    name = if (isAlly) "ALLY-${botNames[i % botNames.size].uppercase()}" else botNames[i % botNames.size].uppercase(),
                    teamId = team,
                    isPlayer = false,
                    x = pos.first,
                    y = pos.second,
                    primaryWeaponId = wp.id,
                    secondaryWeaponId = sp.id,
                    primaryAmmoInMag = wp.magazineSize,
                    secondaryAmmoInMag = sp.magazineSize,
                    reserveAmmo = 150,
                    armor = if (isAlly) 50f else (20f + rng.nextInt(3) * 20f),
                    aiTargetX = WORLD_SIZE / 2f + (rng.nextFloat() - 0.5f) * 600f,
                    aiTargetY = WORLD_SIZE / 2f + (rng.nextFloat() - 0.5f) * 600f
                )
            )
        }
    }

    private fun spawnLoot() {
        var id = 1
        // Guarantee a couple pickups right near the player
        val player = combatants.first()
        loot.add(LootItem(id++, LootKind.ARMOR, player.x + 70f, player.y - 45f, tier = 2))
        loot.add(LootItem(id++, LootKind.MEDKIT, player.x - 65f, player.y + 40f, tier = 1))
        loot.add(LootItem(id++, LootKind.AMMO, player.x + 40f, player.y + 75f, tier = 1))

        GameCatalog.islandPois.forEach { poi ->
            val count = if (poi.lootTier == "HIGH") 7 else 4
            repeat(count) {
                val lx = (poi.xNorm * WORLD_SIZE + (rng.nextFloat() - 0.5f) * 260f).coerceIn(220f, WORLD_SIZE - 220f)
                val ly = (poi.yNorm * WORLD_SIZE + (rng.nextFloat() - 0.5f) * 260f).coerceIn(220f, WORLD_SIZE - 220f)
                val roll = rng.nextInt(100)
                val kind = when {
                    roll < 30 -> LootKind.WEAPON
                    roll < 55 -> LootKind.ARMOR
                    roll < 78 -> LootKind.AMMO
                    else -> LootKind.MEDKIT
                }
                val wpId = if (kind == LootKind.WEAPON) GameCatalog.weapons[rng.nextInt(GameCatalog.weapons.size)].id else null
                loot.add(LootItem(id++, kind, lx, ly, weaponId = wpId, tier = if (poi.lootTier == "HIGH") 3 else 2))
            }
        }
    }

    private fun findSafePoint(cx: Float, cy: Float, jitter: Float): Pair<Float, Float> {
        repeat(12) {
            val px = (cx + (rng.nextFloat() - 0.5f) * jitter * 2f).coerceIn(240f, WORLD_SIZE - 240f)
            val py = (cy + (rng.nextFloat() - 0.5f) * jitter * 2f).coerceIn(240f, WORLD_SIZE - 240f)
            if (!hitsObstacle(px, py, 20f)) return px to py
        }
        return cx.coerceIn(240f, WORLD_SIZE - 240f) to cy.coerceIn(240f, WORLD_SIZE - 240f)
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

        val distFromZone = hypot(player.x - zoneX, player.y - zoneY)
        val insideStorm = distFromZone > zoneRadius
        val aliveTeamsOrPlayers = combatants.count { it.alive }

        val poi = GameCatalog.islandPois.minByOrNull {
            hypot(player.x - it.xNorm * WORLD_SIZE, player.y - it.yNorm * WORLD_SIZE)
        }?.name ?: "VERDANT REACH"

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
            aliveCount = aliveTeamsOrPlayers,
            totalPlayers = combatants.size,
            elapsedSec = elapsedSec,
            combatants = combatants.map { it.copy() },
            loot = loot.filter { !it.collected }.toList(),
            tracers = tracers.toList(),
            floatingTexts = floatingTexts.toList(),
            killFeed = killFeed.toList(),
            obstacles = obstacles,
            cameraX = focus?.x ?: WORLD_SIZE / 2f,
            cameraY = focus?.y ?: WORLD_SIZE / 2f,
            hitmarkerTimer = hitmarkerTimer,
            damageFlashTimer = damageFlashTimer,
            insideStorm = insideStorm && player.alive,
            nearbyLootHint = nearbyLoot?.let { item ->
                when (item.kind) {
                    LootKind.WEAPON -> "PICK UP ${GameCatalog.weaponById(item.weaponId ?: "m4_vector").name}"
                    LootKind.ARMOR -> "ARMOR LV.${item.tier}"
                    LootKind.MEDKIT -> "MEDKIT +50 HP"
                    LootKind.AMMO -> "AMMO +45"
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
            currentPoiName = poi
        )
    }

    private fun updateSafeZone(dt: Float) {
        if (!zoneShrinking) {
            zoneCountdownSec -= dt
            if (zoneCountdownSec <= 0f) {
                zoneShrinking = true
                zoneCountdownSec = 18f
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
                targetZoneRadius = max(55f, zoneRadius * 0.56f)
                val shift = zoneRadius * 0.25f
                targetZoneX = (zoneX + (rng.nextFloat() - 0.5f) * shift).coerceIn(300f, WORLD_SIZE - 300f)
                targetZoneY = (zoneY + (rng.nextFloat() - 0.5f) * shift).coerceIn(300f, WORLD_SIZE - 300f)
            }
        }

        // Apply storm damage outside zone
        val stormDps = 2.8f + phase * 1.9f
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
            val speed = 175f * player.stance.speedMult * sensScale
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

        // Auto-pickup ammo/armor if walking directly over them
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
                bot.aiDecisionTimer = 1.8f + rng.nextFloat() * 2.2f
                val angle = rng.nextFloat() * (2f * PI.toFloat())
                val r = rng.nextFloat() * min(zoneRadius * 0.72f, 450f)
                bot.aiTargetX = (zoneX + cos(angle) * r).coerceIn(220f, WORLD_SIZE - 220f)
                bot.aiTargetY = (zoneY + sin(angle) * r).coerceIn(220f, WORLD_SIZE - 220f)
            }

            // Nearest enemy
            val enemy = aliveList
                .filter { it.teamId != bot.teamId && !it.downed }
                .minByOrNull { hypot(it.x - bot.x, it.y - bot.y) }
            val enemyDist = enemy?.let { hypot(it.x - bot.x, it.y - bot.y) } ?: Float.MAX_VALUE

            // Move toward ally if player/ally is close (Duo/Squad cohesion)
            val player = combatants.first()
            val moveTx: Float
            val moveTy: Float
            if (bot.teamId == player.teamId && player.alive && hypot(player.x - bot.x, player.y - bot.y) > 150f && enemyDist > 340f) {
                moveTx = player.x + 55f
                moveTy = player.y - 35f
            } else if (enemy != null && enemyDist in 140f..360f && distZone <= zoneRadius * 0.85f) {
                // Strafe slightly in combat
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
                val spd = 115f
                moveWithCollision(bot, (dx / dist) * spd * dt, (dy / dist) * spd * dt)
            }

            if (enemy != null && enemyDist < min(bot.currentWeapon().rangeWorld * 0.85f, 380f)) {
                val angleToEnemy = atan2(enemy.y - bot.y, enemy.x - bot.x)
                bot.aimAngleRad = angleToEnemy + (rng.nextFloat() - 0.5f) * 0.24f
                if (bot.currentAmmo() <= 0 && bot.reloadTimerSec <= 0f) {
                    startReload(bot)
                } else if (rng.nextFloat() < 0.085f) {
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
        val radius = 16f * c.stance.radiusMult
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
        if (shooter.isPlayer) onShotFired(weapon.category.name)

        repeat(weapon.pellets) {
            val spreadRad = Math.toRadians((weapon.spreadDeg * shooter.stance.spreadMult).toDouble()).toFloat()
            val angle = shooter.aimAngleRad + (rng.nextFloat() - 0.5f) * spreadRad * 2f
            val dirX = cos(angle)
            val dirY = sin(angle)
            val startX = shooter.x + dirX * 18f
            val startY = shooter.y + dirY * 18f
            var hitX = startX + dirX * weapon.rangeWorld
            var hitY = startY + dirY * weapon.rangeWorld

            // Check closest ray intersection against enemies or obstacles
            val step = 12f
            var dist = step
            while (dist <= weapon.rangeWorld) {
                val px = startX + dirX * dist
                val py = startY + dirY * dist
                if (hitsObstacle(px, py, 2f)) {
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
                    val dmgMult = if (shooter.isPlayer) 1.0f else 0.42f // fair mobile pacing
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
                c.armor = min(c.maxArmor, c.armor + item.tier * 25f)
                if (c.isPlayer) floatingTexts.add(FloatingText(nextTextId++, "+ARMOR", c.x, c.y - 24f, false, true))
            }
            LootKind.MEDKIT -> {
                c.medkits += 1
                if (c.isPlayer) floatingTexts.add(FloatingText(nextTextId++, "+1 MEDKIT", c.x, c.y - 24f, false, true))
            }
            LootKind.AMMO -> {
                c.reserveAmmo += 45
                if (c.isPlayer) floatingTexts.add(FloatingText(nextTextId++, "+45 AMMO", c.x, c.y - 24f, false, true))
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
                c.reserveAmmo += wp.magazineSize
                if (c.isPlayer) floatingTexts.add(FloatingText(nextTextId++, wp.name, c.x, c.y - 24f, true, false))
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
        if (aliveTeams.size <= 1 || (!player.alive && mode == GameMode.SOLO && spectateTargetId == null)) {
            if (aliveTeams.size <= 1) {
                finishMatch(victory = player.teamId in aliveTeams && player.alive)
            }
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
        summary = MatchSummary(
            mode = mode,
            placement = placement,
            totalPlayers = combatants.size,
            kills = player.kills,
            damageDealt = player.damageDealt,
            survivalSeconds = elapsedSec.toInt(),
            revives = playerRevives,
            victory = placement == 1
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
        player.healTimerSec = 1.6f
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
