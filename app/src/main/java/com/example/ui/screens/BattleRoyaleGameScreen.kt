package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BattleRoyaleEngine
import com.example.game.GameSnapshot
import com.example.game.LootKind
import com.example.game.MatchSummary
import com.example.game.Stance
import com.example.game.WORLD_SIZE
import com.example.model.GameCatalog
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ArmorBlue
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.FlareOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.ZoneCyan
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BattleRoyaleGameScreen(
    engine: BattleRoyaleEngine,
    targetFps: Int,
    skinAccentHex: Long,
    onMatchComplete: (MatchSummary) -> Unit
) {
    BackHandler { engine.exitToResults() }

    val mapBitmap = ImageBitmap.imageResource(id = R.drawable.img_island_map)
    val playerAccent = remember(skinAccentHex) { Color(skinAccentHex) }

    var moveVec by remember { mutableStateOf(Offset.Zero) }
    var aimVec by remember { mutableStateOf(Offset.Zero) }
    var isFiring by remember { mutableStateOf(false) }

    var snapshot by remember { mutableStateOf(GameSnapshot()) }
    var matchDispatched by remember { mutableStateOf(false) }

    val frameIntervalNanos = remember(targetFps) { 1_000_000_000L / targetFps.coerceIn(30, 120) }

    LaunchedEffect(engine) {
        var lastNanos = 0L
        var accNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val rawDt = (now - lastNanos).coerceAtMost(60_000_000L)
                lastNanos = now
                accNanos += rawDt
                if (accNanos >= frameIntervalNanos) {
                    val dtSec = accNanos / 1_000_000_000f
                    accNanos = 0L
                    val next = engine.step(
                        dtSec = dtSec,
                        moveX = moveVec.x,
                        moveY = moveVec.y,
                        aimX = aimVec.x,
                        aimY = aimVec.y,
                        isFiring = isFiring
                    )
                    snapshot = next
                    if (next.matchEnded && next.summary != null && !matchDispatched) {
                        matchDispatched = true
                        onMatchComplete(next.summary)
                    }
                }
            }
        }
    }

    val player = snapshot.combatants.firstOrNull { it.isPlayer }
    val activeWeapon = player?.currentWeapon()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        // ---- 16:9 WIDESCREEN TACTICAL ISLAND ARENA ----
        Box(
            modifier = Modifier
                .aspectRatio(16f / 9f)
                .fillMaxSize()
                .background(Color(0xFF0A141F))
        ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val viewW = size.width
            val viewH = size.height
            val zoom = 1.28f
            val camX = snapshot.cameraX
            val camY = snapshot.cameraY

            fun worldToScreen(wx: Float, wy: Float): Offset = Offset(
                x = (wx - camX) * zoom + viewW / 2f,
                y = (wy - camY) * zoom + viewH / 2f
            )

            // Draw generated Verdant Reach Island satellite map
            val topLeft = worldToScreen(0f, 0f)
            val scaledSize = WORLD_SIZE * zoom
            drawImage(
                image = mapBitmap,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(mapBitmap.width, mapBitmap.height),
                dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
                dstSize = IntSize(scaledSize.roundToInt(), scaledSize.roundToInt())
            )

            // Subtle tactical compound structures for clear collision readability
            snapshot.obstacles.forEach { o ->
                val p1 = worldToScreen(o.left, o.top)
                val p2 = worldToScreen(o.right, o.bottom)
                drawRect(
                    color = Color(0xFF1F2937).copy(alpha = 0.72f),
                    topLeft = p1,
                    size = Size(p2.x - p1.x, p2.y - p1.y)
                )
                drawRect(
                    color = BorderHairline.copy(alpha = 0.9f),
                    topLeft = p1,
                    size = Size(p2.x - p1.x, p2.y - p1.y),
                    style = Stroke(width = 2.5f)
                )
            }

            // Loot items
            snapshot.loot.forEach { item ->
                val pos = worldToScreen(item.x, item.y)
                if (pos.x < -30 || pos.x > viewW + 30 || pos.y < -30 || pos.y > viewH + 30) return@forEach
                val lootColor = when (item.kind) {
                    LootKind.WEAPON -> FlareOrange
                    LootKind.ARMOR -> ArmorBlue
                    LootKind.MEDKIT -> SignalEmerald
                    LootKind.AMMO -> TrophyGold
                }
                drawCircle(lootColor.copy(alpha = 0.25f), radius = 15f * zoom * 0.75f, center = pos)
                drawRect(
                    color = lootColor,
                    topLeft = Offset(pos.x - 8f, pos.y - 8f),
                    size = Size(16f, 16f)
                )
                drawRect(
                    color = ObsidianVoid,
                    topLeft = Offset(pos.x - 8f, pos.y - 8f),
                    size = Size(16f, 16f),
                    style = Stroke(width = 2f)
                )
            }

            // Bullet tracers
            snapshot.tracers.forEach { t ->
                val alpha = (t.lifeSec / t.maxLifeSec).coerceIn(0f, 1f)
                drawLine(
                    color = if (t.isPlayerTeam) TrophyGold.copy(alpha = alpha) else AlertCrimson.copy(alpha = alpha),
                    start = worldToScreen(t.startX, t.startY),
                    end = worldToScreen(t.endX, t.endY),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
            }

            // Combatants
            snapshot.combatants.forEach { c ->
                if (!c.alive) return@forEach
                val pos = worldToScreen(c.x, c.y)
                if (pos.x < -40 || pos.x > viewW + 40 || pos.y < -40 || pos.y > viewH + 40) return@forEach

                val isAlly = c.teamId == 0 && !c.isPlayer
                val baseColor = when {
                    c.isPlayer -> playerAccent
                    isAlly -> SignalEmerald
                    c.hitFlashSec > 0f -> Color.White
                    else -> AlertCrimson
                }
                val radius = (14f * c.stance.radiusMult) * zoom * 0.7f
                val jumpLift = c.jumpOffset * 0.35f

                // Ground shadow
                drawCircle(
                    color = Color.Black.copy(alpha = 0.45f),
                    radius = radius * 1.05f,
                    center = Offset(pos.x, pos.y + 4f)
                )

                // Aim laser for player
                if (c.isPlayer && !c.downed) {
                    val dirX = cos(c.aimAngleRad)
                    val dirY = sin(c.aimAngleRad)
                    drawLine(
                        color = playerAccent.copy(alpha = 0.38f),
                        start = Offset(pos.x, pos.y - jumpLift),
                        end = Offset(pos.x + dirX * 190f, pos.y - jumpLift + dirY * 190f),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                }

                // Body
                val bodyCenter = Offset(pos.x, pos.y - jumpLift)
                drawCircle(
                    color = if (c.downed) TrophyGold else baseColor,
                    radius = radius,
                    center = bodyCenter
                )
                drawCircle(
                    color = Color.White,
                    radius = radius,
                    center = bodyCenter,
                    style = Stroke(width = if (c.isPlayer) 3.5f else 2f)
                )

                // Weapon barrel
                val bx = bodyCenter.x + cos(c.aimAngleRad) * (radius + 11f)
                val by = bodyCenter.y + sin(c.aimAngleRad) * (radius + 11f)
                drawLine(
                    color = Color.White,
                    start = bodyCenter,
                    end = Offset(bx, by),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )

                // Compact HP bar above wounded/enemy combatants
                if (!c.isPlayer || c.downed) {
                    val bw = 34f
                    val bh = 5f
                    val bx0 = bodyCenter.x - bw / 2f
                    val by0 = bodyCenter.y - radius - 14f
                    drawRect(ObsidianVoid.copy(alpha = 0.8f), Offset(bx0, by0), Size(bw, bh))
                    drawRect(
                        color = if (isAlly) SignalEmerald else AlertCrimson,
                        topLeft = Offset(bx0, by0),
                        size = Size(bw * (c.hp / c.maxHp).coerceIn(0f, 1f), bh)
                    )
                }
            }

            // Target safe zone (dashed white)
            val tgtCenter = worldToScreen(snapshot.targetZoneX, snapshot.targetZoneY)
            drawCircle(
                color = Color.White.copy(alpha = 0.65f),
                radius = snapshot.targetZoneRadius * zoom,
                center = tgtCenter,
                style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
            )

            // Storm overlay outside current safe zone (even-odd mask)
            val zCenter = worldToScreen(snapshot.zoneX, snapshot.zoneY)
            val zRad = snapshot.zoneRadius * zoom
            val stormPath = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(0f, 0f, viewW, viewH))
                addOval(Rect(zCenter.x - zRad, zCenter.y - zRad, zCenter.x + zRad, zCenter.y + zRad))
            }
            drawPath(stormPath, color = ZoneCyan.copy(alpha = 0.22f))
            drawCircle(
                color = ZoneCyan,
                radius = zRad,
                center = zCenter,
                style = Stroke(width = 4f)
            )
        }

        // Hitmarker center reticle
        if (snapshot.hitmarkerTimer > 0f) {
            Box(modifier = Modifier.align(Alignment.Center)) {
                Text("✕", color = FlareOrange, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Damage / Storm red vignette border
        if (snapshot.damageFlashTimer > 0f || snapshot.insideStorm) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (snapshot.damageFlashTimer > 0f) AlertCrimson.copy(alpha = 0.16f)
                        else ZoneCyan.copy(alpha = 0.12f)
                    )
            )
        }

        // ---- TOP HUD BAR ----
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Tactical Minimap
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianVoid.copy(alpha = 0.9f),
                    border = BorderStroke(1.5.dp, ZoneCyan.copy(alpha = 0.65f)),
                    modifier = Modifier.size(92.dp)
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_island_map),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val sx = size.width / WORLD_SIZE
                            val sy = size.height / WORLD_SIZE
                            drawCircle(
                                color = ZoneCyan,
                                radius = snapshot.zoneRadius * sx,
                                center = Offset(snapshot.zoneX * sx, snapshot.zoneY * sy),
                                style = Stroke(width = 2f)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.7f),
                                radius = snapshot.targetZoneRadius * sx,
                                center = Offset(snapshot.targetZoneX * sx, snapshot.targetZoneY * sy),
                                style = Stroke(width = 1.2f)
                            )
                            snapshot.combatants.forEach { c ->
                                if (!c.alive) return@forEach
                                if (c.isPlayer || c.teamId == 0) {
                                    drawCircle(
                                        color = if (c.isPlayer) FlareOrange else SignalEmerald,
                                        radius = if (c.isPlayer) 4f else 3f,
                                        center = Offset(c.x * sx, c.y * sy)
                                    )
                                }
                            }
                        }
                        Text(
                            text = snapshot.currentPoiName.take(12),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = TextPrimary,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .background(ObsidianVoid.copy(alpha = 0.75f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }

                // Classic 2018 Compass Strip + Safe Zone Countdown Banner
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val headingDeg = player?.let {
                        (((Math.toDegrees(it.aimAngleRad.toDouble()) + 90.0) % 360.0) + 360.0) % 360.0
                    }?.toInt() ?: 0
                    val cardinal = when {
                        headingDeg < 23 || headingDeg >= 338 -> "N"
                        headingDeg < 68 -> "NE"
                        headingDeg < 113 -> "E"
                        headingDeg < 158 -> "SE"
                        headingDeg < 203 -> "S"
                        headingDeg < 248 -> "SW"
                        headingDeg < 293 -> "W"
                        else -> "NW"
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ObsidianVoid.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${(headingDeg + 330) % 360}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                text = "$headingDeg° $cardinal",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text("${(headingDeg + 30) % 360}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    val zSec = snapshot.zoneCountdownSec.toInt().coerceAtLeast(0)
                    val zText = String.format("%02d:%02d", zSec / 60, zSec % 60)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (snapshot.zoneShrinking) AlertCrimson.copy(alpha = 0.85f) else CarbonSurface.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, if (snapshot.zoneShrinking) AlertCrimson else ZoneCyan.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = if (snapshot.zoneShrinking) "Safe zone shrinking · $zText" else "Safe zone will appear in $zText",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HudBadge("ALIVE", "${snapshot.aliveCount}", FlareOrange)
                        HudBadge("KILLS", "${snapshot.playerKills}", TextPrimary)
                    }
                }

                // Exit button + Kill feed
                Column(horizontalAlignment = Alignment.End) {
                    IconButton(
                        onClick = { engine.exitToResults() },
                        modifier = Modifier
                            .background(ObsidianVoid.copy(alpha = 0.72f), CircleShape)
                            .testTag("game_exit_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Exit match", tint = TextPrimary)
                    }
                    Spacer(Modifier.height(4.dp))
                    snapshot.killFeed.take(2).forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ObsidianVoid.copy(alpha = 0.78f),
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = "${entry.killer} › ${entry.victim}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (entry.isZone) ZoneCyan else TextPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // ---- BOTTOM CONTROLS & HUD ----
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (snapshot.playerEliminated) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, ZoneCyan),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SPECTATING", style = MaterialTheme.typography.labelSmall, color = ZoneCyan)
                            Text(snapshot.spectatingName ?: "SURVIVOR", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { engine.cycleSpectate() },
                                colors = ButtonDefaults.buttonColors(containerColor = ZoneCyan, contentColor = ObsidianVoid),
                                modifier = Modifier.height(48.dp)
                            ) { Text("NEXT") }
                            Button(
                                onClick = { engine.exitToResults() },
                                colors = ButtonDefaults.buttonColors(containerColor = FlareOrange, contentColor = ObsidianVoid),
                                modifier = Modifier.height(48.dp)
                            ) { Text("RESULTS") }
                        }
                    }
                }
            } else {
                // Contextual Pickup / Revive chip
                val actionLabel = snapshot.nearbyReviveTarget?.let { "REVIVE $it" } ?: snapshot.nearbyLootHint
                if (actionLabel != null) {
                    Button(
                        onClick = { engine.interactPickupOrRevive() },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (snapshot.nearbyReviveTarget != null) SignalEmerald else TrophyGold,
                            contentColor = ObsidianVoid
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("game_interact_button")
                    ) {
                        Text(actionLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // Controls Row: Move Joystick | Center Actions/Bars | Aim+Fire Pad
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Left Move Joystick
                    VirtualPad(
                        label = "MOVE",
                        accent = ZoneCyan,
                        onVectorChange = { moveVec = it },
                        onActiveChange = {},
                        modifier = Modifier.size(116.dp)
                    )

                    // Center Status & Stances
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    ) {
                        // Armor & HP bars
                        if (player != null) {
                            MiniStatusBar("ARMOR", player.armor / player.maxArmor, ArmorBlue)
                            Spacer(Modifier.height(4.dp))
                            MiniStatusBar(
                                if (player.downed) "DOWNED" else "HP",
                                player.hp / player.maxHp,
                                if (player.hp > 35f) SignalEmerald else AlertCrimson
                            )
                            Spacer(Modifier.height(6.dp))

                            // Stance Row
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                StanceChip("SPR", player.stance == Stance.SPRINTING) { engine.setStance(Stance.SPRINTING) }
                                StanceChip("CRH", player.stance == Stance.CROUCHING) { engine.setStance(Stance.CROUCHING) }
                                StanceChip("PRN", player.stance == Stance.PRONE) { engine.setStance(Stance.PRONE) }
                                StanceChip("JMP", false) { engine.triggerJump() }
                            }
                            Spacer(Modifier.height(6.dp))

                            // Weapon & Action strip
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ObsidianVoid.copy(alpha = 0.88f),
                                border = BorderStroke(1.dp, BorderHairline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { engine.switchWeapon() }) {
                                        Icon(Icons.Filled.SwapHoriz, contentDescription = "Switch weapon", tint = ZoneCyan, modifier = Modifier.size(20.dp))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = activeWeapon?.name ?: "M4",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (player.reloadTimerSec > 0f) "RELOAD..."
                                            else "${player.currentAmmo()}/${player.reserveAmmo}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = FlareOrange
                                        )
                                    }
                                    IconButton(onClick = { engine.triggerReload() }) {
                                        Icon(Icons.Filled.Refresh, contentDescription = "Reload", tint = TextPrimary, modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = { engine.triggerHeal() }) {
                                        Icon(
                                            Icons.Filled.Healing,
                                            contentDescription = "Use medkit",
                                            tint = if (player.medkits > 0) SignalEmerald else TextSecondary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Right Aim + Auto-Fire Pad
                    VirtualPad(
                        label = "FIRE",
                        accent = FlareOrange,
                        onVectorChange = { aimVec = it },
                        onActiveChange = { isFiring = it },
                        modifier = Modifier
                            .size(116.dp)
                            .testTag("fire_pad")
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun VirtualPad(
    label: String,
    accent: Color,
    onVectorChange: (Offset) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                val maxR = size.width * 0.36f
                detectDragGestures(
                    onDragStart = {
                        active = true
                        onActiveChange(true)
                    },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        active = false
                        onVectorChange(Offset.Zero)
                        onActiveChange(false)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        active = false
                        onVectorChange(Offset.Zero)
                        onActiveChange(false)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val len = hypot(raw.x, raw.y)
                        val clamped = if (len > maxR) Offset(raw.x / len * maxR, raw.y / len * maxR) else raw
                        knobOffset = clamped
                        onVectorChange(Offset(clamped.x / maxR, clamped.y / maxR))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 4f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = ObsidianVoid.copy(alpha = 0.56f),
                radius = r,
                center = center
            )
            drawCircle(
                color = if (active) accent else accent.copy(alpha = 0.55f),
                radius = r,
                center = center,
                style = Stroke(width = if (active) 4f else 2.5f)
            )
            drawCircle(
                color = accent.copy(alpha = if (active) 0.9f else 0.45f),
                radius = r * 0.40f,
                center = center + knobOffset
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun HudBadge(label: String, value: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ObsidianVoid.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, BorderHairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
private fun MiniStatusBar(label: String, fraction: Float, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(ObsidianVoid.copy(alpha = 0.85f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(10.dp)
                .background(color)
        )
    }
}

@Composable
private fun StanceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (selected) FlareOrange else ObsidianVoid.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, if (selected) FlareOrange else BorderHairline),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (selected) ObsidianVoid else TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
