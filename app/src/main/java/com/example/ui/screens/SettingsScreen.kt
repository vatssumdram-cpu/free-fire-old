package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.GraphicsProfile
import com.example.model.PlayerProfile
import com.example.ui.components.ScreenSectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.FlareOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZoneCyan

@Composable
fun SettingsScreen(
    profile: PlayerProfile,
    onUpdateSettings: (
        graphics: GraphicsProfile?,
        targetFps: Int?,
        batterySaver: Boolean?,
        masterVolume: Int?,
        sfxVolume: Int?,
        musicVolume: Int?,
        sensitivity: Int?,
        callsign: String?
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var callsignDraft by remember(profile.callsign) { mutableStateOf(profile.callsign) }
    var masterVol by remember(profile.masterVolume) { mutableFloatStateOf(profile.masterVolume.toFloat()) }
    var sfxVol by remember(profile.sfxVolume) { mutableFloatStateOf(profile.sfxVolume.toFloat()) }
    var musicVol by remember(profile.musicVolume) { mutableFloatStateOf(profile.musicVolume.toFloat()) }
    var sens by remember(profile.sensitivity) { mutableFloatStateOf(profile.sensitivity.toFloat()) }

    val activeGraphics = GraphicsProfile.fromId(profile.graphicsProfile)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            ScreenSectionHeader(eyebrow = "Device & Account", title = "Settings")
        }

        Spacer(Modifier.height(12.dp))

        // Callsign Editor
        TacticalCard(accentColor = BorderHairline, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("OPERATOR CALLSIGN", style = MaterialTheme.typography.labelMedium, color = FlareOrange)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = callsignDraft,
                        onValueChange = { if (it.length <= 24) callsignDraft = it },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("callsign_input")
                    )
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { onUpdateSettings(null, null, null, null, null, null, null, callsignDraft) },
                        enabled = callsignDraft.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(containerColor = FlareOrange, contentColor = ObsidianVoid),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("callsign_save_button")
                    ) {
                        Text("SAVE", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Graphics Profile & FPS Cap
        TacticalCard(accentColor = BorderHairline, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("GRAPHICS PROFILE", style = MaterialTheme.typography.labelMedium, color = ZoneCyan)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GraphicsProfile.entries.forEach { g ->
                        val selected = g == activeGraphics
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) ZoneCyan.copy(alpha = 0.2f) else SlateContainer,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) ZoneCyan else BorderHairline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { onUpdateSettings(g, null, null, null, null, null, null, null) }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = g.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) ZoneCyan else TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(activeGraphics.summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                Spacer(Modifier.height(14.dp))
                Text("FRAME RATE TARGET", style = MaterialTheme.typography.labelMedium, color = ZoneCyan)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30, 60, 90, 120).forEach { fps ->
                        val selected = profile.targetFps.toInt() == fps
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) FlareOrange.copy(alpha = 0.2f) else SlateContainer,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) FlareOrange else BorderHairline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { onUpdateSettings(null, fps, null, null, null, null, null, null) }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "$fps FPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) FlareOrange else TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Battery & Thermal Saver", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Caps background effects during extended matches", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Switch(
                        checked = profile.batterySaver,
                        onCheckedChange = { onUpdateSettings(null, null, it, null, null, null, null, null) },
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = SignalEmerald),
                        modifier = Modifier.testTag("battery_saver_switch")
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Audio & Controls Sliders
        TacticalCard(accentColor = BorderHairline, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("AUDIO & CONTROLS", style = MaterialTheme.typography.labelMedium, color = FlareOrange)
                Spacer(Modifier.height(10.dp))

                SettingsSliderRow("Master Volume", "${masterVol.toInt()}%", masterVol, 0f..100f,
                    onChange = { masterVol = it },
                    onFinish = { onUpdateSettings(null, null, null, masterVol.toInt(), null, null, null, null) }
                )
                SettingsSliderRow("Weapons & SFX", "${sfxVol.toInt()}%", sfxVol, 0f..100f,
                    onChange = { sfxVol = it },
                    onFinish = { onUpdateSettings(null, null, null, null, sfxVol.toInt(), null, null, null) }
                )
                SettingsSliderRow("Ambient & Music", "${musicVol.toInt()}%", musicVol, 0f..100f,
                    onChange = { musicVol = it },
                    onFinish = { onUpdateSettings(null, null, null, null, null, musicVol.toInt(), null, null) }
                )
                SettingsSliderRow("Aim & Move Sensitivity", "${sens.toInt()}%", sens, 10f..200f,
                    onChange = { sens = it },
                    onFinish = { onUpdateSettings(null, null, null, null, null, null, sens.toInt(), null) }
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    onFinish: () -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = ZoneCyan, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onFinish,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = FlareOrange,
                activeTrackColor = FlareOrange,
                inactiveTrackColor = ObsidianVoid
            )
        )
    }
}
