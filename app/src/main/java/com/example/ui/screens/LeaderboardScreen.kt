package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.LeaderboardEntry
import com.example.ui.components.ScreenSectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.FlareOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.ZoneCyan
import com.example.viewmodel.UiState

@Composable
fun LeaderboardScreen(
    currentUserId: String,
    leaderboardState: UiState<List<LeaderboardEntry>>
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        ScreenSectionHeader(
            eyebrow = "Live Cloud Rankings",
            title = "Global Leaderboard"
        )
        Spacer(Modifier.height(10.dp))

        when (leaderboardState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = FlareOrange)
                }
            }
            is UiState.Error -> {
                TacticalCard(accentColor = AlertCrimson, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = leaderboardState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AlertCrimson,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            is UiState.Success -> {
                val entries = leaderboardState.data
                if (entries.isEmpty()) {
                    TacticalCard(accentColor = BorderHairline, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("NO RANKED OPERATORS YET", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text("Finish a match to claim the #1 spot on Verdant Reach.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(entries, key = { _, item -> item.userId.ifBlank { item.id } }) { index, entry ->
                            val rank = index + 1
                            val isMe = entry.userId == currentUserId
                            val rankColor = when (rank) {
                                1 -> TrophyGold
                                2 -> Color(0xFFCBD5E1)
                                3 -> Color(0xFFD97706)
                                else -> TextMuted
                            }
                            TacticalCard(
                                accentColor = if (isMe) FlareOrange else if (rank == 1) TrophyGold.copy(alpha = 0.6f) else BorderHairline,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(rankColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "#$rank",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = rankColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isMe) "${entry.callsign.uppercase()} (YOU)" else entry.callsign.uppercase(),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = if (isMe) FlareOrange else TextPrimary
                                        )
                                        Text(
                                            text = "LV.${entry.level} · ${entry.wins}W · ${entry.kills}K · ${entry.matchesPlayed}M",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${entry.rating}",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = ZoneCyan,
                                            fontWeight = FontWeight.Bold
                                        )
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
