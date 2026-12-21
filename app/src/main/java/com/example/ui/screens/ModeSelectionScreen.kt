package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameCatalog
import com.example.model.GameMode
import com.example.ui.components.IndiaMapGeometry.drawIndiaLandmass
import com.example.ui.components.ScreenSectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.FlareOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.ZoneCyan

@Composable
fun ModeSelectionScreen(
    selectedModeId: String,
    isGuest: Boolean,
    onSelectMode: (GameMode) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("mode_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            ScreenSectionHeader(eyebrow = "India Map · 40 Players · All 28 States", title = "Select Game Mode")
        }

        Spacer(Modifier.height(12.dp))

        GameMode.entries.forEach { mode ->
            val selected = mode.id == selectedModeId
            val lockedForGuest = mode.requiresLogin && isGuest
            val icon = when (mode) {
                GameMode.SOLO -> Icons.Filled.Person
                GameMode.DUO -> Icons.Filled.Group
                GameMode.SQUAD -> Icons.Filled.Groups
                GameMode.RANKED_SQUAD -> Icons.Filled.EmojiEvents
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) FlareOrange.copy(alpha = 0.14f) else SlateContainer,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) FlareOrange else if (mode.isRanked) TrophyGold.copy(alpha = 0.5f) else BorderHairline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clickable { onSelectMode(mode) }
                    .testTag("select_mode_${mode.id.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) FlareOrange else if (mode.isRanked) TrophyGold.copy(alpha = 0.2f) else ObsidianVoid),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (lockedForGuest) Icons.Filled.Lock else icon,
                            contentDescription = null,
                            tint = if (selected) ObsidianVoid else if (mode.isRanked) TrophyGold else ZoneCyan,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (mode.isRanked) "${mode.label} 4-PLAYER SQUAD" else "${mode.label} · 40 PLAYERS",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (mode.isRanked) TrophyGold else TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(mode.summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text(
                            text = when {
                                lockedForGuest -> "GOOGLE / FACEBOOK LOGIN REQUIRED FOR RANKED"
                                mode.isRanked -> "2X RANK POINTS · UPGRADE TO LV.8 LEGEND"
                                mode.reviveEnabled -> "REVIVES + SQUAD COMMUNICATION ENABLED"
                                else -> "FREE OFFLINE & ONLINE · 40 SURVIVORS"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lockedForGuest) FlareOrange else if (mode.isRanked) TrophyGold else SignalEmerald
                        )
                    }
                    if (selected) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = FlareOrange, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("INDIA MAP · ALL 28 STATES & LOOT HOUSES", style = MaterialTheme.typography.labelMedium, color = ZoneCyan)
        Spacer(Modifier.height(8.dp))

        TacticalCard(accentColor = ZoneCyan.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(10.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawIndiaLandmass(0f, 0f, size.width, size.height)
                        GameCatalog.indiaStates.forEach { st ->
                            val cx = st.xNorm * size.width
                            val cy = st.yNorm * size.height
                            drawCircle(color = Color(st.colorHex).copy(alpha = 0.85f), radius = 12f, center = Offset(cx, cy))
                            drawCircle(
                                color = if (st.lootTier == "HIGH") FlareOrange else SignalEmerald,
                                radius = 4f,
                                center = Offset(cx, cy)
                            )
                        }
                    }
                    Text(
                        text = "28 STATES · EVERY HOUSE HAS WEAPONS",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .background(ObsidianVoid.copy(alpha = 0.78f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Spacer(Modifier.height(12.dp))
                GameCatalog.indiaStates.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { st ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ObsidianVoid,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${st.shortName} · ${st.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${st.houseCount}H · ${st.lootTier}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (st.lootTier == "HIGH") FlareOrange else ZoneCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}
