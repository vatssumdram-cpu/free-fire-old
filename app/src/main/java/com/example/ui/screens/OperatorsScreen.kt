package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GameCatalog
import com.example.model.PlayerProfile
import com.example.ui.components.FairPlayBadge
import com.example.ui.components.ScreenSectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.FlareOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OperatorsScreen(
    profile: PlayerProfile,
    onSelectOperator: (String) -> Unit,
    onSelectSkin: (String) -> Unit
) {
    val activeSkin = GameCatalog.skinById(profile.selectedSkinId)
    val accent = Color(activeSkin.accentHex)
    val activeOp = GameCatalog.operators.firstOrNull { it.id == profile.selectedOperatorId }
        ?: GameCatalog.operators.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        ScreenSectionHeader(
            eyebrow = "Customization · No Pay-To-Win",
            title = "Operators & Skins",
            trailing = { FairPlayBadge() }
        )

        Spacer(Modifier.height(10.dp))

        // Operator Visual Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.25f), CarbonSurface, ObsidianVoid)
                    )
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_operator_vanguard),
                contentDescription = stringResource(R.string.cd_operator_art),
                contentScale = ContentScale.Fit,
                colorFilter = if (activeSkin.id == "arctic_zone") {
                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.4f) })
                } else null,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to ObsidianVoid.copy(alpha = 0.92f)
                        )
                    )
                    .padding(14.dp)
            ) {
                Column {
                    Text(
                        text = "${activeOp.name} · ${activeSkin.name.uppercase()}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = activeOp.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("SELECT OPERATOR", style = MaterialTheme.typography.labelMedium, color = FlareOrange)
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GameCatalog.operators.forEach { op ->
                val selected = op.id == profile.selectedOperatorId
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) FlareOrange.copy(alpha = 0.16f) else SlateContainer,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) FlareOrange else BorderHairline),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectOperator(op.id) }
                        .testTag("operator_${op.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = op.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) FlareOrange else TextPrimary
                        )
                        Text(
                            text = op.role,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("COSMETIC SUIT FINISHES", style = MaterialTheme.typography.labelMedium, color = FlareOrange)
        Spacer(Modifier.height(8.dp))

        GameCatalog.skins.forEach { skin ->
            val unlocked = profile.level >= skin.unlockLevel
            val selected = skin.id == profile.selectedSkinId
            val skinColor = Color(skin.accentHex)

            TacticalCard(
                accentColor = if (selected) skinColor else BorderHairline,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clickable(enabled = unlocked) { onSelectSkin(skin.id) }
                    .testTag("skin_${skin.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(skinColor.copy(alpha = if (unlocked) 0.9f else 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!unlocked) {
                            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = TextPrimary, modifier = Modifier.size(18.dp))
                        } else if (selected) {
                            Icon(Icons.Filled.Check, contentDescription = "Equipped", tint = ObsidianVoid, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = skin.name.uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                color = if (unlocked) TextPrimary else TextMuted
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = skinColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = skin.rarity,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = skinColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (unlocked) skin.description else "Unlock at Level ${skin.unlockLevel} (Cosmetic only)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
