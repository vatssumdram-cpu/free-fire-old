package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.GameCatalog
import com.example.model.GameMode
import com.example.model.PlayerProfile
import com.example.model.SquadChatMessage
import com.example.ui.components.IndiaMapGeometry.drawIndiaLandmass
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.DaylightSkyHorizon
import com.example.ui.theme.DaylightSkyTop
import com.example.ui.theme.FlareOrange
import com.example.ui.theme.IslandMeadow
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.ZoneCyan

@Composable
fun LobbyScreen(
    profile: PlayerProfile,
    selectedClothId: String,
    selectedBackpackId: String,
    rankPoints: Int,
    squadNames: List<String>,
    squadChat: List<SquadChatMessage>,
    onSendSquadChat: (String, Boolean) -> Unit,
    onDeploy: () -> Unit,
    onOpenModeSelect: () -> Unit,
    onOpenLoadout: () -> Unit,
    onOpenOperators: () -> Unit,
    onOpenSettings: () -> Unit,
    isGuest: Boolean = false
) {
    val mode = GameMode.fromId(profile.selectedMode)
    val cloth = GameCatalog.clothById(selectedClothId)
    val backpack = GameCatalog.backpackById(selectedBackpackId)
    val rank = GameCatalog.rankForPoints(rankPoints)
    val rankColor = Color(rank.tier.colorHex)
    val primaryWp = GameCatalog.weaponById(profile.primaryWeaponId)

    var showSquadChat by remember { mutableStateOf(false) }
    var draftMsg by remember { mutableStateOf("") }

    if (showSquadChat) {
        AlertDialog(
            onDismissRequest = { showSquadChat = false },
            containerColor = CarbonSurface,
            title = {
                Text(
                    "4-PLAYER SQUAD CHAT",
                    style = MaterialTheme.typography.titleLarge,
                    color = FlareOrange,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Team: ${profile.callsign.uppercase()} · ${squadNames.joinToString(" · ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalEmerald
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 180.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianVoid)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(squadChat) { msg ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (msg.isMine) FlareOrange.copy(alpha = 0.22f) else CarbonSurface
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                    Text(
                                        msg.sender,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (msg.isMine) FlareOrange else ZoneCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(msg.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GameCatalog.quickSquadCallouts.forEach { q ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianVoid,
                                border = BorderStroke(1.dp, ZoneCyan.copy(alpha = 0.6f)),
                                modifier = Modifier.clickable { onSendSquadChat(q, true) }
                            ) {
                                Text(q, style = MaterialTheme.typography.labelSmall, color = ZoneCyan, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = draftMsg,
                            onValueChange = { draftMsg = it },
                            placeholder = { Text("Message squad...", style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FlareOrange,
                                unfocusedBorderColor = BorderHairline,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                if (draftMsg.isNotBlank()) {
                                    onSendSquadChat(draftMsg, false)
                                    draftMsg = ""
                                }
                            },
                            modifier = Modifier.background(FlareOrange, CircleShape)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = ObsidianVoid)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSquadChat = false }) {
                    Text("CLOSE", color = TextPrimary)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_lobby_banner),
            contentDescription = stringResource(R.string.cd_lobby_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to DaylightSkyTop.copy(alpha = 0.50f),
                        0.45f to DaylightSkyHorizon.copy(alpha = 0.24f),
                        0.82f to IslandMeadow.copy(alpha = 0.34f),
                        1f to ObsidianVoid.copy(alpha = 0.90f)
                    )
                )
        )

        // Centered Character Stage showing equipped Outfit & Backpack color aura
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxHeight(0.88f)
                .width(240.dp)
                .clickable(onClick = onOpenOperators),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(160.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(cloth.primaryHex).copy(alpha = 0.35f), Color.Transparent)
                        )
                    )
            )
            Image(
                painter = painterResource(id = R.drawable.img_operator_vanguard),
                contentDescription = stringResource(R.string.cd_operator_art),
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomCenter,
                modifier = Modifier.fillMaxSize()
            )
            // Small floating equipped outfit & backpack pill at feet
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = CarbonSurface.copy(alpha = 0.88f), border = BorderStroke(1.dp, Color(cloth.primaryHex))) {
                    Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Checkroom, contentDescription = null, tint = Color(cloth.primaryHex), modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(cloth.style, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextPrimary)
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = CarbonSurface.copy(alpha = 0.88f), border = BorderStroke(1.dp, Color(backpack.colorHex))) {
                    Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Backpack, contentDescription = null, tint = Color(backpack.colorHex), modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(backpack.levelTag, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextPrimary)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ---- TOP BAR WITH 8-TIER RANK BADGE ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CarbonSurface.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, rankColor.copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(rankColor.copy(alpha = 0.24f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "L${rank.tier.level}",
                                style = MaterialTheme.typography.labelLarge,
                                color = rankColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "${profile.callsign.uppercase()} · ${rank.tier.name}",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isGuest) "FREE OFFLINE · $rankPoints RP" else "RANK LV.${rank.tier.level}/8 · $rankPoints RP",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isGuest) SignalEmerald else TrophyGold
                            )
                        }
                    }
                }

                // 4-Player Squad Quick Status Pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CarbonSurface.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, ZoneCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .clickable { showSquadChat = true }
                        .testTag("lobby_squad_chat_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Groups, contentDescription = null, tint = SignalEmerald, modifier = Modifier.size(16.dp))
                        Text("SQUAD 4/4", style = MaterialTheme.typography.labelSmall, color = SignalEmerald, fontWeight = FontWeight.Bold)
                        Icon(Icons.Filled.Chat, contentDescription = "Squad chat", tint = ZoneCyan, modifier = Modifier.size(15.dp))
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CarbonSurface.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, BorderHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("W ${profile.wins}", style = MaterialTheme.typography.labelSmall, color = TrophyGold, fontWeight = FontWeight.Bold)
                            Text("K ${profile.kills}", style = MaterialTheme.typography.labelSmall, color = ZoneCyan, fontWeight = FontWeight.Bold)
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .background(CarbonSurface.copy(alpha = 0.84f), CircleShape)
                            .testTag("open_settings_button")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = TextPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // ---- MIDDLE LEFT MENU & RIGHT MAP/START ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.width(136.dp)
                ) {
                    ClassicLobbySideItem("VAULT (FREE)", Icons.Filled.Inventory2, onOpenLoadout, "lobby_loadout_card")
                    ClassicLobbySideItem("CHARACTER", Icons.Filled.Shield, onOpenOperators, "lobby_character_item")
                    ClassicLobbySideItem("MODES / 40P", if (mode == GameMode.SOLO) Icons.Filled.Person else Icons.Filled.Groups, onOpenModeSelect, "lobby_mode_item")
                    ClassicLobbySideItem("SQUAD CHAT", Icons.Filled.Chat, { showSquadChat = true }, "lobby_chat_item")
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ObsidianVoid.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, BorderHairline.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                            Text("EQUIPPED GUN", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = FlareOrange)
                            Text(primaryWp.name, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1)
                        }
                    }
                }

                Column(
                    modifier = Modifier.width(198.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Spacer(Modifier.weight(1f))

                    // India Map (28 States · 40 Players) Preview Card
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CarbonSurface.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, if (mode.isRanked) TrophyGold else BorderHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenModeSelect)
                            .testTag("mode_selector_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            ) {
                                drawIndiaLandmass(0f, 0f, size.width, size.height)
                                GameCatalog.indiaStates.forEach { st ->
                                    drawCircle(
                                        color = if (st.lootTier == "HIGH") FlareOrange else ZoneCyan,
                                        radius = 1.6f,
                                        center = Offset(st.xNorm * size.width, st.yNorm * size.height)
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${if (mode.isRanked) "RANKED" else "FREE"} · ${mode.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (mode.isRanked) TrophyGold else FlareOrange,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "India · 28 States · 40P",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Button(
                        onClick = onDeploy,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FlareOrange, contentColor = ObsidianVoid),
                        border = BorderStroke(1.5.dp, Color(0xFFFFE57F)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("deploy_now_button")
                    ) {
                        Text(
                            text = stringResource(R.string.deploy_now),
                            style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 2.sp),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassicLobbySideItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = CarbonSurface.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, BorderHairline.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = FlareOrange, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
