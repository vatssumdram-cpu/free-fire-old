package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BattleRoyaleEngine
import com.example.game.GameSnapshot
import com.example.game.LootKind
import com.example.game.MatchSummary
import com.example.game.Stance
import com.example.game.WORLD_SIZE
import com.example.model.GameCatalog
import com.example.ui.components.IndiaMapGeometry.drawIndiaLandmass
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
import kotlin.math.sin

@Composable
fun BattleRoyaleGameScreen(
    engine: BattleRoyaleEngine,
    targetFps: Int,
    clothPrimaryHex: Long,
    backpackColorHex: Long,
    onMatchComplete: (MatchSummary) -> Unit
) {
    BackHandler { engine.exitToResults() }

    val playerClothColor = remember(clothPrimaryHex) { Color(clothPrimaryHex) }
    val playerBagColor = remember(backpackColorHex) { Color(backpackColorHex) }

    val stateLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(215, 255, 255, 255)
            textSize = 20f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(4f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }
    val houseTagPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(230, 255, 224, 130)
            textSize = 15f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val dmgPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(3f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }

    var moveVec by remember { mutableStateOf(Offset.Zero) }
    var aimVec by remember { mutableStateOf(Offset.Zero) }
    var isFiring by remember { mutableStateOf(false) }
    var showChatOverlay by remember { mutableStateOf(false) }
    var chatDraft by remember { mutableStateOf("") }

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
            .background(Color(0xFF071A29)),
        contentAlignment = Alignment.Center
    ) {
        // ---- 16:9 WIDESCREEN INDIA 28-STATE ARENA ----
        Box(
            modifier = Modifier
                .aspectRatio(16f / 9f)
                .fillMaxSize()
                .background(Color(0xFF0A2438))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val viewW = size.width
                val viewH = size.height
                val zoom = 1.25f
                val camX = snapshot.cameraX
                val camY = snapshot.cameraY

                fun worldToScreen(wx: Float, wy: Float): Offset = Offset(
                    x = (wx - camX) * zoom + viewW / 2f,
                    y = (wy - camY) * zoom + viewH / 2f
                )

                val topLeft = worldToScreen(0f, 0f)
                val mapSpan = WORLD_SIZE * zoom

                // Stylized India landmass surrounded by Arabian Sea / Bay of Bengal / Indian Ocean
                drawIndiaLandmass(
                    originX = topLeft.x,
                    originY = topLeft.y,
                    mapWidth = mapSpan,
                    mapHeight = mapSpan,
                    oceanColor = Color(0xFF0A2438),
                    landColor = Color(0xFF284A34),
                    borderColor = Color(0xFF86EFAC)
                )

                // Draw biome circles & state names for ALL 28 Indian States
                GameCatalog.indiaStates.forEach { st ->
                    val center = worldToScreen(st.xNorm * WORLD_SIZE, st.yNorm * WORLD_SIZE)
                    if (center.x < -220 || center.x > viewW + 220 || center.y < -220 || center.y > viewH + 220) return@forEach
                    drawCircle(
                        color = Color(st.colorHex).copy(alpha = 0.38f),
                        radius = 128f * zoom,
                        center = center
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = 128f * zoom,
                        center = center,
                        style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        st.name.uppercase(),
                        center.x,
                        center.y - 68f * zoom,
                        stateLabelPaint
                    )
                }

                // Draw Enterable Houses across all 28 Indian states
                snapshot.houses.forEach { h ->
                    val tl = worldToScreen(h.x - h.width / 2f, h.y - h.height / 2f)
                    val br = worldToScreen(h.x + h.width / 2f, h.y + h.height / 2f)
                    if (br.x < -40 || tl.x > viewW + 40 || br.y < -40 || tl.y > viewH + 40) return@forEach

                    // Warm tiled floor inside the house
                    drawRect(
                        color = Color(0xFF5D4037).copy(alpha = 0.88f),
                        topLeft = tl,
                        size = Size(br.x - tl.x, br.y - tl.y)
                    )
                    // Subtle roof color trim
                    drawRect(
                        color = Color(h.roofHex).copy(alpha = 0.45f),
                        topLeft = tl,
                        size = Size(br.x - tl.x, br.y - tl.y),
                        style = Stroke(width = 3f)
                    )
                    // Draw solid walls with open doorway on bottom wall
                    h.walls.forEach { w ->
                        val w1 = worldToScreen(w.left, w.top)
                        val w2 = worldToScreen(w.right, w.bottom)
                        drawRect(
                            color = Color(0xFFCBD5E1),
                            topLeft = w1,
                            size = Size(w2.x - w1.x, w2.y - w1.y)
                        )
                        drawRect(
                            color = ObsidianVoid,
                            topLeft = w1,
                            size = Size(w2.x - w1.x, w2.y - w1.y),
                            style = Stroke(width = 1.5f)
                        )
                    }
                    // House label
                    drawContext.canvas.nativeCanvas.drawText(
                        "HOUSE",
                        (tl.x + br.x) / 2f,
                        tl.y - 8f,
                        houseTagPaint
                    )
                }

                // Weapons & loot pickups inside houses
                snapshot.loot.forEach { item ->
                    val pos = worldToScreen(item.x, item.y)
                    if (pos.x < -30 || pos.x > viewW + 30 || pos.y < -30 || pos.y > viewH + 30) return@forEach
                    val lootColor = when (item.kind) {
                        LootKind.WEAPON -> FlareOrange
                        LootKind.ARMOR -> ArmorBlue
                        LootKind.MEDKIT -> SignalEmerald
                        LootKind.AMMO -> TrophyGold
                        LootKind.BACKPACK -> Color(0xFFA855F7)
                    }
                    drawCircle(lootColor.copy(alpha = 0.30f), radius = 14f, center = pos)
                    drawRect(lootColor, topLeft = Offset(pos.x - 8f, pos.y - 8f), size = Size(16f, 16f))
                    drawRect(ObsidianVoid, topLeft = Offset(pos.x - 8f, pos.y - 8f), size = Size(16f, 16f), style = Stroke(width = 2f))
                }

                // Grenade & Gloo Wall Blast Rings
                snapshot.blasts.forEach { b ->
                    val alpha = (b.lifeSec / b.maxLifeSec).coerceIn(0f, 1f)
                    val radius = b.maxRadius * zoom * (1f - alpha * 0.4f)
                    val c = worldToScreen(b.x, b.y)
                    drawCircle(
                        color = if (b.isShield) ZoneCyan.copy(alpha = alpha * 0.55f) else FlareOrange.copy(alpha = alpha * 0.55f),
                        radius = radius,
                        center = c
                    )
                    drawCircle(
                        color = if (b.isShield) Color.White.copy(alpha = alpha) else AlertCrimson.copy(alpha = alpha),
                        radius = radius,
                        center = c,
                        style = Stroke(width = 4f)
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

                // Combatants (with equipped Vault Cloth + Backpack visible on player!)
                snapshot.combatants.forEach { c ->
                    if (!c.alive) return@forEach
                    val pos = worldToScreen(c.x, c.y)
                    if (pos.x < -40 || pos.x > viewW + 40 || pos.y < -40 || pos.y > viewH + 40) return@forEach

                    val isAlly = c.teamId == 0 && !c.isPlayer
                    val baseColor = when {
                        c.isPlayer -> playerClothColor
                        isAlly -> SignalEmerald
                        c.hitFlashSec > 0f -> Color.White
                        else -> AlertCrimson
                    }
                    val radius = (14f * c.stance.radiusMult) * zoom * 0.72f
                    val jumpLift = c.jumpOffset * 0.35f
                    val bodyCenter = Offset(pos.x, pos.y - jumpLift)

                    drawCircle(Color.Black.copy(alpha = 0.45f), radius = radius * 1.05f, center = Offset(pos.x, pos.y + 4f))

                    if (c.isPlayer && !c.downed) {
                        val dx = cos(c.aimAngleRad)
                        val dy = sin(c.aimAngleRad)
                        drawLine(
                            color = playerClothColor.copy(alpha = 0.42f),
                            start = bodyCenter,
                            end = Offset(bodyCenter.x + dx * 185f, bodyCenter.y + dy * 185f),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                        // Render equipped Vault Backpack right behind the player!
                        val bagCenter = Offset(bodyCenter.x - dx * radius * 0.9f, bodyCenter.y - dy * radius * 0.9f)
                        drawCircle(playerBagColor, radius = radius * 0.56f, center = bagCenter)
                        drawCircle(Color.White, radius = radius * 0.56f, center = bagCenter, style = Stroke(width = 1.6f))
                    }

                    drawCircle(color = if (c.downed) TrophyGold else baseColor, radius = radius, center = bodyCenter)
                    drawCircle(color = Color.White, radius = radius, center = bodyCenter, style = Stroke(width = if (c.isPlayer) 3.5f else 2f))

                    // Weapon barrel
                    val bx = bodyCenter.x + cos(c.aimAngleRad) * (radius + 11f)
                    val by = bodyCenter.y + sin(c.aimAngleRad) * (radius + 11f)
                    drawLine(Color.White, start = bodyCenter, end = Offset(bx, by), strokeWidth = 5f, cap = StrokeCap.Round)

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

                // Floating damage / loot popups
                snapshot.floatingTexts.forEach { ft ->
                    val p = worldToScreen(ft.x, ft.y)
                    dmgPaint.color = when {
                        ft.isHeal -> android.graphics.Color.rgb(34, 197, 94)
                        ft.isCrit -> android.graphics.Color.rgb(250, 204, 21)
                        else -> android.graphics.Color.WHITE
                    }
                    drawContext.canvas.nativeCanvas.drawText(ft.text, p.x, p.y, dmgPaint)
                }

                // Target safe zone
                val tgtCenter = worldToScreen(snapshot.targetZoneX, snapshot.targetZoneY)
                drawCircle(
                    color = Color.White.copy(alpha = 0.65f),
                    radius = snapshot.targetZoneRadius * zoom,
                    center = tgtCenter,
                    style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
                )

                // Storm overlay outside current safe zone
                val zCenter = worldToScreen(snapshot.zoneX, snapshot.zoneY)
                val zRad = snapshot.zoneRadius * zoom
                val stormPath = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(0f, 0f, viewW, viewH))
                    addOval(Rect(zCenter.x - zRad, zCenter.y - zRad, zCenter.x + zRad, zCenter.y + zRad))
                }
                drawPath(stormPath, color = ZoneCyan.copy(alpha = 0.22f))
                drawCircle(ZoneCyan, radius = zRad, center = zCenter, style = Stroke(width = 4f))
            }

            if (snapshot.hitmarkerTimer > 0f) {
                Box(modifier = Modifier.align(Alignment.Center)) {
                    Text("✕", color = FlareOrange, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                }
            }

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
                    // India Tactical Minimap
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianVoid.copy(alpha = 0.9f),
                        border = BorderStroke(1.5.dp, ZoneCyan.copy(alpha = 0.7f)),
                        modifier = Modifier.size(94.dp)
                    ) {
                        Box {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sx = size.width / WORLD_SIZE
                                val sy = size.height / WORLD_SIZE
                                drawIndiaLandmass(0f, 0f, size.width, size.height)
                                drawCircle(
                                    color = ZoneCyan,
                                    radius = snapshot.zoneRadius * sx,
                                    center = Offset(snapshot.zoneX * sx, snapshot.zoneY * sy),
                                    style = Stroke(width = 1.8f)
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.7f),
                                    radius = snapshot.targetZoneRadius * sx,
                                    center = Offset(snapshot.targetZoneX * sx, snapshot.targetZoneY * sy),
                                    style = Stroke(width = 1f)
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
                                text = snapshot.currentStateName.take(14),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = TextPrimary,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .background(ObsidianVoid.copy(alpha = 0.8f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }

                    // Compass + Safe Zone + Alive / 40 + House Indicator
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
                        Surface(shape = RoundedCornerShape(6.dp), color = ObsidianVoid.copy(alpha = 0.68f)) {
                            Text(
                                text = "$headingDeg° $cardinal · ${snapshot.currentStateName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        val zSec = snapshot.zoneCountdownSec.toInt().coerceAtLeast(0)
                        val zText = String.format("%02d:%02d", zSec / 60, zSec % 60)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (snapshot.zoneShrinking) AlertCrimson.copy(alpha = 0.85f) else CarbonSurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, if (snapshot.zoneShrinking) AlertCrimson else ZoneCyan.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = if (snapshot.zoneShrinking) "Zone shrinking · $zText" else "Safe zone in $zText",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HudBadge("ALIVE", "${snapshot.aliveCount}/${snapshot.totalPlayers}", FlareOrange)
                            HudBadge("KILLS", "${snapshot.playerKills}", TextPrimary)
                            if (snapshot.insideHouseState != null) {
                                Surface(shape = RoundedCornerShape(8.dp), color = SignalEmerald.copy(alpha = 0.9f)) {
                                    Text(
                                        text = "IN HOUSE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ObsidianVoid,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Squad Chat + Exit + Kill feed
                    Column(horizontalAlignment = Alignment.End) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = { showChatOverlay = !showChatOverlay },
                                modifier = Modifier
                                    .background(if (showChatOverlay) ZoneCyan else ObsidianVoid.copy(alpha = 0.72f), CircleShape)
                                    .testTag("game_squad_chat_toggle")
                            ) {
                                Icon(Icons.Filled.Chat, contentDescription = "Squad chat", tint = if (showChatOverlay) ObsidianVoid else ZoneCyan)
                            }
                            IconButton(
                                onClick = { engine.exitToResults() },
                                modifier = Modifier
                                    .background(ObsidianVoid.copy(alpha = 0.72f), CircleShape)
                                    .testTag("game_exit_button")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Exit match", tint = TextPrimary)
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        snapshot.killFeed.take(2).forEach { entry ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ObsidianVoid.copy(alpha = 0.78f),
                                modifier = Modifier.padding(vertical = 1.dp)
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

            // ---- IN-MATCH 4-PLAYER SQUAD CHAT OVERLAY ----
            if (showChatOverlay) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, ZoneCyan),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 14.dp)
                        .width(270.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("SQUAD RADIO", style = MaterialTheme.typography.labelMedium, color = ZoneCyan, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        snapshot.squadMessages.takeLast(4).forEach { m ->
                            Text(
                                text = "${m.sender}: ${m.text}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (m.isMine) FlareOrange else TextPrimary,
                                modifier = Modifier.padding(vertical = 1.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            GameCatalog.quickSquadCallouts.forEach { q ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ObsidianVoid,
                                    border = BorderStroke(1.dp, ZoneCyan.copy(alpha = 0.5f)),
                                    modifier = Modifier.clickable { engine.sendSquadMessage(q, true) }
                                ) {
                                    Text(q, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = ZoneCyan, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = chatDraft,
                                onValueChange = { chatDraft = it },
                                placeholder = { Text("Say...", style = MaterialTheme.typography.labelSmall) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = FlareOrange,
                                    unfocusedBorderColor = BorderHairline,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (chatDraft.isNotBlank()) {
                                        engine.sendSquadMessage(chatDraft, false)
                                        chatDraft = ""
                                    }
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = FlareOrange)
                            }
                        }
                    }
                }
            }

            // ---- BOTTOM CONTROLS ----
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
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
                            modifier = Modifier.padding(12.dp),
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
                        Spacer(Modifier.height(6.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        VirtualPad("MOVE", ZoneCyan, { moveVec = it }, {}, Modifier.size(110.dp))

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        ) {
                            if (player != null) {
                                MiniStatusBar(player.armor / player.maxArmor, ArmorBlue)
                                Spacer(Modifier.height(4.dp))
                                MiniStatusBar(player.hp / player.maxHp, if (player.hp > 35f) SignalEmerald else AlertCrimson)
                                Spacer(Modifier.height(5.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    StanceChip("SPR", player.stance == Stance.SPRINTING) { engine.setStance(Stance.SPRINTING) }
                                    StanceChip("CRH", player.stance == Stance.CROUCHING) { engine.setStance(Stance.CROUCHING) }
                                    StanceChip("PRN", player.stance == Stance.PRONE) { engine.setStance(Stance.PRONE) }
                                    StanceChip("JMP", false) { engine.triggerJump() }
                                }
                                Spacer(Modifier.height(5.dp))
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
                                            Text(activeWeapon?.name ?: "M4A1", style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = if (player.reloadTimerSec > 0f) "RELOAD..." else "${player.currentAmmo()}/${player.reserveAmmo}",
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

                        VirtualPad("FIRE", FlareOrange, { aimVec = it }, { isFiring = it }, Modifier.size(110.dp).testTag("fire_pad"))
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
            drawCircle(ObsidianVoid.copy(alpha = 0.56f), radius = r, center = center)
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
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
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
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
private fun MiniStatusBar(fraction: Float, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(9.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(ObsidianVoid.copy(alpha = 0.85f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(9.dp)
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
        Box(modifier = Modifier.padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (selected) ObsidianVoid else TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
