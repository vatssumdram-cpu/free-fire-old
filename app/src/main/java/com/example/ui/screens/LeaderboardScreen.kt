package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.GameCatalog
import com.example.model.LeaderboardEntry
import com.example.ui.components.ScreenSectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalStatBar
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.FlareOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.ZoneCyan
import com.example.viewmodel.UiState

@Composable
fun LeaderboardScreen(
    currentUserId: String,
    rankPoints: Int,
    leaderboardState: UiState<List<LeaderboardEntry>>
) {
    val rank = GameCatalog.rankForPoints(rankPoints)
    val tierColor = Color(rank.tier.colorHex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        ScreenSectionHeader(
            eyebrow = "8-Tier Rank Ladder & Cloud Board",
            title = "Rank System (LV.1–LV.8)"
        )
        Spacer(Modifier.height(10.dp))

        // Player Current Rank Card
        TacticalCard(accentColor = tierColor, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(tierColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "L${rank.tier.level}",
                            style = MaterialTheme.typography.titleLarge,
                            color = tierColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${rank.tier.name} · LEVEL ${rank.tier.level}/8", style = MaterialTheme.typography.titleLarge, color = tierColor, fontWeight = FontWeight.Bold)
                        Text(rank.tier.reward, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Text("$rankPoints RP", style = MaterialTheme.typography.headlineMedium, color = TrophyGold, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                TacticalStatBar(
                    label = rank.nextTier?.let { "Next: LV.${it.level} ${it.name}" } ?: "MAX RANK REACHED",
                    valueText = rank.nextTier?.let { "$rankPoints / ${it.minRp} RP" } ?: "LEGEND",
                    fraction = rank.progressFraction,
                    barColor = tierColor
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // All 8 Rank Tiers horizontal strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GameCatalog.rankTiers.forEach { t ->
                val reached = rank.tier.level >= t.level
                val c = Color(t.colorHex)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (reached) c.copy(alpha = 0.18f) else ObsidianVoid,
                    border = BorderStroke(1.dp, if (t.level == rank.tier.level) c else if (reached) c.copy(alpha = 0.5f) else BorderHairline)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("LV.${t.level}", style = MaterialTheme.typography.labelSmall, color = if (reached) c else TextMuted, fontWeight = FontWeight.Bold)
                        Text(t.name, style = MaterialTheme.typography.labelSmall, color = if (reached) TextPrimary else TextMuted)
                        Text("${t.minRp} RP", style = MaterialTheme.typography.labelSmall, color = if (reached) SignalEmerald else TextMuted)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("GLOBAL SURVIVORS", style = MaterialTheme.typography.labelMedium, color = ZoneCyan)
        Spacer(Modifier.height(6.dp))

        when (leaderboardState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = FlareOrange)
                }
            }
            is UiState.Error -> {
                TacticalCard(accentColor = AlertCrimson, modifier = Modifier.fillMaxWidth()) {
                    Text(leaderboardState.message, style = MaterialTheme.typography.bodyMedium, color = AlertCrimson, modifier = Modifier.padding(16.dp))
                }
            }
            is UiState.Success -> {
                val entries = leaderboardState.data
                if (entries.isEmpty()) {
                    TacticalCard(accentColor = BorderHairline, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(38.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("NO RANKED OPERATORS YET", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("Play a Ranked 4-player match on the India Map to climb all 8 levels!", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(entries, key = { _, item -> item.userId.ifBlank { item.id } }) { index, entry ->
                            val place = index + 1
                            val isMe = entry.userId == currentUserId
                            val placeColor = when (place) {
                                1 -> TrophyGold
                                2 -> Color(0xFFCBD5E1)
                                3 -> Color(0xFFD97706)
                                else -> TextMuted
                            }
                            TacticalCard(
                                accentColor = if (isMe) FlareOrange else if (place == 1) TrophyGold.copy(alpha = 0.6f) else BorderHairline,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(placeColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("#$place", style = MaterialTheme.typography.labelLarge, color = placeColor, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isMe) "${entry.callsign.uppercase()} (YOU)" else entry.callsign.uppercase(),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = if (isMe) FlareOrange else TextPrimary
                                        )
                                        Text("LV.${entry.level} · ${entry.wins}W · ${entry.kills}K · ${entry.matchesPlayed}M", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${entry.rating}", style = MaterialTheme.typography.titleLarge, color = ZoneCyan, fontWeight = FontWeight.Bold)
                                        Text("PTS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}
