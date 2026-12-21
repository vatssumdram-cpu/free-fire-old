package com.example.ui.screens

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.GameCatalog
import com.example.model.PlayerProfile
import com.example.model.WeaponCategory
import com.example.ui.components.ScreenSectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalStatBar
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.FlareOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZoneCyan

@Composable
fun InventoryScreen(
    profile: PlayerProfile,
    onEquipWeapon: (slotIndex: Int, weaponId: String) -> Unit
) {
    var activeSlot by remember { mutableIntStateOf(0) } // 0 Primary, 1 Secondary
    var selectedCategory by remember { mutableStateOf<WeaponCategory?>(null) }

    val primaryWp = GameCatalog.weaponById(profile.primaryWeaponId)
    val secondaryWp = GameCatalog.weaponById(profile.secondaryWeaponId)
    val filteredWeapons = remember(selectedCategory) {
        if (selectedCategory == null) GameCatalog.weapons
        else GameCatalog.weapons.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        ScreenSectionHeader(
            eyebrow = "Armory & Inventory",
            title = "Combat Loadout"
        )

        Spacer(Modifier.height(10.dp))

        // Active Slots Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SlotSelectorCard(
                slotLabel = "PRIMARY SLOT",
                weaponName = primaryWp.name,
                category = primaryWp.category.label,
                selected = activeSlot == 0,
                modifier = Modifier
                    .weight(1f)
                    .clickable { activeSlot = 0 }
                    .testTag("slot_primary")
            )
            SlotSelectorCard(
                slotLabel = "SECONDARY SLOT",
                weaponName = secondaryWp.name,
                category = secondaryWp.category.label,
                selected = activeSlot == 1,
                modifier = Modifier
                    .weight(1f)
                    .clickable { activeSlot = 1 }
                    .testTag("slot_secondary")
            )
        }

        Spacer(Modifier.height(12.dp))

        // Standard Survival Kit Overview
        TacticalCard(accentColor = SignalEmerald.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                KitPill("ARMOR VEST", "LV.2 · 50", ZoneCyan)
                KitPill("MEDKITS", "x2 (+55 HP)", SignalEmerald)
                KitPill("RESERVE", "120 RDS", FlareOrange)
            }
        }

        Spacer(Modifier.height(14.dp))

        // Category Filters
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("ALL", style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = FlareOrange,
                    selectedLabelColor = ObsidianVoid
                )
            )
            WeaponCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = {
                        Text(
                            text = when (cat) {
                                WeaponCategory.ASSAULT_RIFLE -> "AR"
                                WeaponCategory.SHOTGUN -> "SG"
                                WeaponCategory.SNIPER_RIFLE -> "SR"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FlareOrange,
                        selectedLabelColor = ObsidianVoid
                    )
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Weapon Cards
        filteredWeapons.forEach { weapon ->
            val equippedInSlot = if (activeSlot == 0) profile.primaryWeaponId == weapon.id
            else profile.secondaryWeaponId == weapon.id

            TacticalCard(
                accentColor = if (equippedInSlot) FlareOrange else BorderHairline,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = weapon.category.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ZoneCyan
                            )
                            Text(
                                text = weapon.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ObsidianVoid
                        ) {
                            Text(
                                text = "MAG ${weapon.magazineSize}",
                                style = MaterialTheme.typography.labelMedium,
                                color = FlareOrange,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = weapon.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))

                    val effectiveDamage = weapon.damage * weapon.pellets
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TacticalStatBar(
                            label = "Damage",
                            valueText = if (weapon.pellets > 1) "${weapon.damage}x${weapon.pellets}" else "${weapon.damage}",
                            fraction = effectiveDamage / 85f,
                            barColor = FlareOrange,
                            modifier = Modifier.weight(1f)
                        )
                        TacticalStatBar(
                            label = "Range",
                            valueText = "${weapon.rangeWorld.toInt()}m",
                            fraction = weapon.rangeWorld / 800f,
                            barColor = ZoneCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TacticalStatBar(
                            label = "Fire Rate",
                            valueText = "${(60000f / weapon.fireRateMs).toInt()} RPM",
                            fraction = (1000f / weapon.fireRateMs) / 9f,
                            barColor = SignalEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        TacticalStatBar(
                            label = "Recoil",
                            valueText = "${weapon.recoilRating}",
                            fraction = weapon.recoilRating / 100f,
                            barColor = AlertCrimson,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        weapon.attachments.forEach { att ->
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = ObsidianVoid,
                                border = BorderStroke(1.dp, BorderHairline)
                            ) {
                                Text(
                                    text = att,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onEquipWeapon(activeSlot, weapon.id) },
                        enabled = !equippedInSlot,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FlareOrange,
                            contentColor = ObsidianVoid,
                            disabledContainerColor = SignalEmerald.copy(alpha = 0.22f),
                            disabledContentColor = SignalEmerald
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("equip_${weapon.id}")
                    ) {
                        Text(
                            text = if (equippedInSlot) "EQUIPPED IN ${if (activeSlot == 0) "PRIMARY" else "SECONDARY"}"
                            else "EQUIP TO ${if (activeSlot == 0) "PRIMARY" else "SECONDARY"}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SlotSelectorCard(
    slotLabel: String,
    weaponName: String,
    category: String,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) FlareOrange.copy(alpha = 0.14f) else SlateContainer,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) FlareOrange else BorderHairline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(slotLabel, style = MaterialTheme.typography.labelSmall, color = if (selected) FlareOrange else TextSecondary)
            Spacer(Modifier.height(2.dp))
            Text(weaponName, style = MaterialTheme.typography.titleLarge, color = TextPrimary, maxLines = 1)
            Text(category.uppercase(), style = MaterialTheme.typography.labelSmall, color = ZoneCyan)
        }
    }
}

@Composable
private fun KitPill(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
    }
}
