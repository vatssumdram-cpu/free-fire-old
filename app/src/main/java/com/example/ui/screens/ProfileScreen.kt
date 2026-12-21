package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AchievementRecord
import com.example.model.GameCatalog
import com.example.model.MatchRecord
import com.example.model.PlayerProfile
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

@Composable
fun ProfileScreen(
    profile: PlayerProfile,
    matches: List<MatchRecord>,
    achievements: List<AchievementRecord>,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    val unlockedSet = achievements.map { it.code }.toSet()
    val xpInto = GameCatalog.xpIntoLevel(profile.xp)
    val xpPer = GameCatalog.xpPerLevel()
    val kdRatio = if (profile.matchesPlayed > 0L) {
        String.format("%.2f", profile.kills.toDouble() / (profile.matchesPlayed - profile.wins).coerceAtLeast(1L))
    } else "0.00"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        ScreenSectionHeader(
            eyebrow = "Career Record & Progression",
            title = profile.callsign,
            trailing = {
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("profile_settings_button")) {
                    Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = TextPrimary)
                }
            }
        )

        Spacer(Modifier.height(10.dp))

        // Level Header Card
        TacticalCard(accentColor = FlareOrange.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(FlareOrange.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${profile.level}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = FlareOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("LEVEL ${profile.level} OPERATOR", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("${profile.xp} Total XP · Season 01", style = MaterialTheme.typography.labelSmall, color = ZoneCyan)
                    }
                }
                Spacer(Modifier.height(12.dp))
                TacticalStatBar(
                    label = "Next Level Progress",
                    valueText = "$xpInto / $xpPer XP",
                    fraction = xpInto.toFloat() / xpPer.toFloat(),
                    barColor = FlareOrange
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Lifetime Stats Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CareerStat("WINS", "${profile.wins}", TrophyGold, Modifier.weight(1f))
            CareerStat("MATCHES", "${profile.matchesPlayed}", TextPrimary, Modifier.weight(1f))
            CareerStat("KILLS", "${profile.kills}", FlareOrange, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CareerStat("K/D", kdRatio, ZoneCyan, Modifier.weight(1f))
            CareerStat("DAMAGE", "${profile.damageDealt}", TextPrimary, Modifier.weight(1f))
            CareerStat("REVIVES", "${profile.revives}", SignalEmerald, Modifier.weight(1f))
        }

        Spacer(Modifier.height(18.dp))
        Text("8-TIER RANK REWARDS TRACK", style = MaterialTheme.typography.labelMedium, color = TrophyGold)
        Spacer(Modifier.height(8.dp))

        GameCatalog.seasonRewards.chunked(4).forEach { chunk ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chunk.forEach { reward ->
                    val earned = profile.level >= reward.tier
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (earned) TrophyGold.copy(alpha = 0.16f) else ObsidianVoid,
                        border = BorderStroke(1.dp, if (earned) TrophyGold else BorderHairline),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("LV.${reward.tier}", style = MaterialTheme.typography.labelSmall, color = if (earned) TrophyGold else TextMuted)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = reward.kind,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (earned) TextPrimary else TextMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("ACHIEVEMENTS (${unlockedSet.size}/${GameCatalog.achievements.size})", style = MaterialTheme.typography.labelMedium, color = SignalEmerald)
        Spacer(Modifier.height(8.dp))

        GameCatalog.achievements.forEach { ach ->
            val unlocked = ach.code in unlockedSet
            TacticalCard(
                accentColor = if (unlocked) SignalEmerald else BorderHairline,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Filled.CheckCircle else Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = if (unlocked) SignalEmerald else TextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ach.title.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (unlocked) TextPrimary else TextMuted)
                        Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Text("+${ach.xpBonus} XP", style = MaterialTheme.typography.labelSmall, color = if (unlocked) TrophyGold else TextMuted)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("RECENT MATCHES", style = MaterialTheme.typography.labelMedium, color = ZoneCyan)
        Spacer(Modifier.height(8.dp))

        if (matches.isEmpty()) {
            TacticalCard(accentColor = BorderHairline, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No matches recorded yet. Tap START in the Lobby to drop into the 40-player India Map.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            matches.take(8).forEach { m ->
                TacticalCard(
                    accentColor = if (m.placement == 1L) TrophyGold else BorderHairline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "#${m.placement} / ${m.totalPlayers} · ${m.mode}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (m.placement == 1L) TrophyGold else TextPrimary
                            )
                            Text(
                                text = "${m.kills} kills · ${m.damageDealt} dmg",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Text("+${m.xpEarned} XP", style = MaterialTheme.typography.labelMedium, color = SignalEmerald)
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("SIGN OUT", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun CareerStat(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    TacticalCard(accentColor = BorderHairline, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}
