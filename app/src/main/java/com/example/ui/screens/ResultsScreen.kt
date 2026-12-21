package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.GameCatalog
import com.example.ui.components.TacticalCard
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.FlareOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.ZoneCyan
import com.example.viewmodel.LastResultsState

@Composable
fun ResultsScreen(
    results: LastResultsState,
    onPlayAgain: () -> Unit,
    onBackToLobby: () -> Unit
) {
    BackHandler(onBack = onBackToLobby)
    val s = results.summary
    val bannerColor = if (s.victory) TrophyGold else if (s.placement <= 5) ZoneCyan else FlareOrange

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to bannerColor.copy(alpha = 0.22f),
                    0.35f to ObsidianVoid,
                    1f to ObsidianVoid
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(14.dp))
        Icon(
            imageVector = Icons.Filled.EmojiEvents,
            contentDescription = null,
            tint = bannerColor,
            modifier = Modifier.size(62.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (s.victory) "BOOYAH!" else "MATCH COMPLETE",
            style = MaterialTheme.typography.displayLarge,
            color = bannerColor,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "RANK #${s.placement} / ${s.totalPlayers}  ·  ${s.mode.label}",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = results.saveStatusMessage ?: "",
            style = MaterialTheme.typography.labelSmall,
            color = SignalEmerald
        )

        Spacer(Modifier.height(22.dp))

        // Match Stats Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ResultStatTile("KILLS", "${s.kills}", FlareOrange, Modifier.weight(1f))
            ResultStatTile("DAMAGE", "${s.damageDealt}", ZoneCyan, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val mins = s.survivalSeconds / 60
            val secs = s.survivalSeconds % 60
            ResultStatTile("SURVIVED", String.format("%d:%02d", mins, secs), TextPrimary, Modifier.weight(1f))
            ResultStatTile("REVIVES", "${s.revives}", SignalEmerald, Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))

        // XP Earned Card
        TacticalCard(accentColor = TrophyGold, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("PROGRESSION GAINED", style = MaterialTheme.typography.labelSmall, color = TrophyGold)
                    Text("Season 01 Match XP", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Text(
                    text = "+${results.xpEarned} XP",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TrophyGold,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (results.newlyUnlockedAchievements.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = "ACHIEVEMENTS UNLOCKED",
                style = MaterialTheme.typography.labelMedium,
                color = SignalEmerald,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(Modifier.height(8.dp))
            results.newlyUnlockedAchievements.forEach { code ->
                val def = GameCatalog.achievements.firstOrNull { it.code == code }
                if (def != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SignalEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(def.title.uppercase(), style = MaterialTheme.typography.labelLarge, color = SignalEmerald)
                                Text(def.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Text("+${def.xpBonus} XP", style = MaterialTheme.typography.labelMedium, color = TrophyGold)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(26.dp))

        Button(
            onClick = onPlayAgain,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = FlareOrange, contentColor = ObsidianVoid),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("results_play_again")
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("DEPLOY AGAIN", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onBackToLobby,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderHairline),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("results_lobby_button")
        ) {
            Text("RETURN TO LOBBY", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ResultStatTile(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    TacticalCard(accentColor = BorderHairline, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineLarge, color = color, fontWeight = FontWeight.Bold)
        }
    }
}
