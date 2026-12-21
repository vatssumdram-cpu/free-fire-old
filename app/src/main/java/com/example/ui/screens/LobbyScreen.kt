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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.ZoneCyan

@Composable
fun LobbyScreen(
    profile: PlayerProfile,
    onDeploy: () -> Unit,
    onOpenModeSelect: () -> Unit,
    onOpenLoadout: () -> Unit,
    onOpenOperators: () -> Unit,
    onOpenSettings: () -> Unit,
    isGuest: Boolean = false
) {
    val mode = GameMode.fromId(profile.selectedMode)
    val skin = GameCatalog.skinById(profile.selectedSkinId)
    val skinTint = Color(skin.accentHex)
    val primaryWp = GameCatalog.weaponById(profile.primaryWeaponId)
    val xpInto = GameCatalog.xpIntoLevel(profile.xp)
    val xpTarget = GameCatalog.xpPerLevel()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        // Classic 2018 Golden-Daylight Island Lobby Backdrop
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
                        0f to DaylightSkyTop.copy(alpha = 0.52f),
                        0.45f to DaylightSkyHorizon.copy(alpha = 0.25f),
                        0.82f to IslandMeadow.copy(alpha = 0.35f),
                        1f to ObsidianVoid.copy(alpha = 0.88f)
                    )
                )
        )

        // Centered Full-Height Character Stage (Classic 2018 Lobby Silhouette)
        Image(
            painter = painterResource(id = R.drawable.img_operator_vanguard),
            contentDescription = stringResource(R.string.cd_operator_art),
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomCenter,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxHeight(0.90f)
                .clickable(onClick = onOpenOperators)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ---- TOP CLASSIC HUD BAR ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CarbonSurface.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, FlareOrange.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(skinTint.copy(alpha = 0.24f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${profile.level}",
                                style = MaterialTheme.typography.labelLarge,
                                color = FlareOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = profile.callsign.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isGuest) "GUEST · OFFLINE" else "XP $xpInto/$xpTarget",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isGuest) FlareOrange else SignalEmerald
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CarbonSurface.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, BorderHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "WINS ${profile.wins}",
                                style = MaterialTheme.typography.labelSmall,
                                color = FlareOrange,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "KILLS ${profile.kills}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ZoneCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .background(CarbonSurface.copy(alpha = 0.82f), CircleShape)
                            .testTag("open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // ---- MIDDLE CLASSIC LEFT MENU & RIGHT ACTION RAIL ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Vertical Translucent Menu (Classic 2018 Lobby)
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.width(124.dp)
                ) {
                    ClassicLobbySideItem(
                        label = "CHARACTER",
                        icon = Icons.Filled.Shield,
                        onClick = onOpenOperators,
                        testTag = "lobby_character_item"
                    )
                    ClassicLobbySideItem(
                        label = "VAULT",
                        icon = Icons.Filled.Inventory2,
                        onClick = onOpenLoadout,
                        testTag = "lobby_loadout_card"
                    )
                    ClassicLobbySideItem(
                        label = "MODE",
                        icon = if (mode == GameMode.SOLO) Icons.Filled.Person else Icons.Filled.Groups,
                        onClick = onOpenModeSelect,
                        testTag = "lobby_mode_item"
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ObsidianVoid.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, BorderHairline.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text("EQUIPPED", style = MaterialTheme.typography.labelSmall, color = FlareOrange)
                            Text(primaryWp.name, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1)
                        }
                    }
                }

                // Right Column: Classic Map Preview + Mode Selector + Iconic Golden START Button
                Column(
                    modifier = Modifier.width(184.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Spacer(Modifier.weight(1f))

                    // Map & Mode Classic Selector Card
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CarbonSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, BorderHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenModeSelect)
                            .testTag("mode_selector_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_island_map),
                                contentDescription = stringResource(R.string.cd_island_map),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CLASSIC · ${mode.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FlareOrange,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Verdant Reach",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Iconic Classic Golden-Yellow START Button
                    Button(
                        onClick = onDeploy,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FlareOrange,
                            contentColor = ObsidianVoid
                        ),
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
        color = CarbonSurface.copy(alpha = 0.78f),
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
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
