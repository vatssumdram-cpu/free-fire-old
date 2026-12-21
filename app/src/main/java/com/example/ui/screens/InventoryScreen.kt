package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.GameCatalog
import com.example.model.PlayerProfile
import com.example.model.WeaponCategory
import com.example.ui.components.FairPlayBadge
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
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.ZoneCyan

@Composable
fun InventoryScreen(
    profile: PlayerProfile,
    selectedClothId: String,
    selectedBackpackId: String,
    onEquipCloth: (String) -> Unit,
    onEquipBackpack: (String) -> Unit,
    onEquipWeapon: (slotIndex: Int, weaponId: String) -> Unit
) {
    // 0 = CLOTHES, 1 = BACKPACKS, 2 = WEAPONS
    var activeVaultTab by remember { mutableIntStateOf(0) }
    var activeWeaponSlot by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf<WeaponCategory?>(null) }

    val primaryWp = GameCatalog.weaponById(profile.primaryWeaponId)
    val secondaryWp = GameCatalog.weaponById(profile.secondaryWeaponId)
    val activeCloth = GameCatalog.clothById(selectedClothId)
    val activeBackpack = GameCatalog.backpackById(selectedBackpackId)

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
            eyebrow = "Vault · Clothes, Backpacks & All Weapons",
            title = "Free Vault & Armory",
            trailing = { FairPlayBadge() }
        )

        Spacer(Modifier.height(10.dp))

        // Top Equipped Summary Strip
        TacticalCard(accentColor = FlareOrange.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                VaultSummaryPill("OUTFIT", activeCloth.name.take(14), Color(activeCloth.primaryHex))
                VaultSummaryPill("BACKPACK", "${activeBackpack.levelTag} · +${activeBackpack.extraAmmo}", Color(activeBackpack.colorHex))
                VaultSummaryPill("PRIMARY", primaryWp.name, FlareOrange)
                VaultSummaryPill("SECONDARY", secondaryWp.name, ZoneCyan)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Vault Tabs: CLOTHES | BACKPACKS | WEAPONS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VaultTabChip("CLOTHES", Icons.Filled.Checkroom, activeVaultTab == 0, Modifier.weight(1f).testTag("vault_tab_clothes")) {
                activeVaultTab = 0
            }
            VaultTabChip("BACKPACKS", Icons.Filled.Backpack, activeVaultTab == 1, Modifier.weight(1f).testTag("vault_tab_backpacks")) {
                activeVaultTab = 1
            }
            VaultTabChip("WEAPONS (${GameCatalog.weapons.size})", Icons.Filled.Security, activeVaultTab == 2, Modifier.weight(1.2f).testTag("vault_tab_weapons")) {
                activeVaultTab = 2
            }
        }

        Spacer(Modifier.height(14.dp))

        when (activeVaultTab) {
            0 -> {
                Text("FREE OUTFITS & CLOTHES", style = MaterialTheme.typography.labelMedium, color = FlareOrange)
                Spacer(Modifier.height(8.dp))
                GameCatalog.vaultClothes.forEach { cloth ->
                    val equipped = cloth.id == selectedClothId
                    val cColor = Color(cloth.primaryHex)
                    val aColor = Color(cloth.accentHex)
                    TacticalCard(
                        accentColor = if (equipped) cColor else BorderHairline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clickable { onEquipCloth(cloth.id) }
                            .testTag("cloth_${cloth.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Checkroom,
                                    contentDescription = cloth.name,
                                    tint = if (cColor == Color(0xFFE2E8F0L)) ObsidianVoid else aColor.takeIf { it != Color(0xFF111827L) } ?: Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(cloth.name.uppercase(), style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Spacer(Modifier.width(8.dp))
                                    FreePill(cloth.rarity)
                                }
                                Text(cloth.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text("Style: ${cloth.style}", style = MaterialTheme.typography.labelSmall, color = ZoneCyan)
                            }
                            if (equipped) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(SignalEmerald),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = "Equipped", tint = ObsidianVoid, modifier = Modifier.size(18.dp))
                                }
                            } else {
                                Text("EQUIP", style = MaterialTheme.typography.labelMedium, color = FlareOrange, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            1 -> {
                Text("FREE BACKPACKS (BONUS AMMO & MEDKITS)", style = MaterialTheme.typography.labelMedium, color = FlareOrange)
                Spacer(Modifier.height(8.dp))
                GameCatalog.vaultBackpacks.forEach { bag ->
                    val equipped = bag.id == selectedBackpackId
                    val bColor = Color(bag.colorHex)
                    TacticalCard(
                        accentColor = if (equipped) bColor else BorderHairline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clickable { onEquipBackpack(bag.id) }
                            .testTag("backpack_${bag.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bColor.copy(alpha = 0.24f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Backpack, contentDescription = bag.name, tint = bColor, modifier = Modifier.size(28.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${bag.name.uppercase()} (${bag.levelTag})", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Spacer(Modifier.width(8.dp))
                                    FreePill(bag.rarity)
                                }
                                Text(bag.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text(
                                    text = "+${bag.extraAmmo} Ammo · +${bag.extraMedkits} Medkit${if (bag.extraMedkits == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SignalEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (equipped) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(SignalEmerald),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = "Equipped", tint = ObsidianVoid, modifier = Modifier.size(18.dp))
                                }
                            } else {
                                Text("EQUIP", style = MaterialTheme.typography.labelMedium, color = FlareOrange, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            else -> {
                // Slot Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SlotSelectorCard(
                        slotLabel = "PRIMARY SLOT",
                        weaponName = primaryWp.name,
                        category = primaryWp.category.label,
                        selected = activeWeaponSlot == 0,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeWeaponSlot = 0 }
                            .testTag("slot_primary")
                    )
                    SlotSelectorCard(
                        slotLabel = "SECONDARY SLOT",
                        weaponName = secondaryWp.name,
                        category = secondaryWp.category.label,
                        selected = activeWeaponSlot == 1,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeWeaponSlot = 1 }
                            .testTag("slot_secondary")
                    )
                }

                Spacer(Modifier.height(10.dp))

                // All 8 Weapon Category Filter Chips (horizontally scrollable)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("ALL (${GameCatalog.weapons.size})", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FlareOrange,
                            selectedLabelColor = ObsidianVoid
                        )
                    )
                    WeaponCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.shortTag, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FlareOrange,
                                selectedLabelColor = ObsidianVoid
                            )
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                filteredWeapons.forEach { weapon ->
                    val equippedInSlot = if (activeWeaponSlot == 0) profile.primaryWeaponId == weapon.id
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
                                    Text(weapon.category.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = ZoneCyan)
                                    Text(weapon.name, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FreePill("FREE")
                                    Surface(shape = RoundedCornerShape(6.dp), color = ObsidianVoid) {
                                        Text(
                                            text = "MAG ${weapon.magazineSize}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = FlareOrange,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(weapon.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(8.dp))

                            val effectiveDamage = weapon.damage * weapon.pellets
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                TacticalStatBar(
                                    label = "Damage",
                                    valueText = if (weapon.pellets > 1) "${weapon.damage}x${weapon.pellets}" else "${weapon.damage}",
                                    fraction = effectiveDamage / 95f,
                                    barColor = FlareOrange,
                                    modifier = Modifier.weight(1f)
                                )
                                TacticalStatBar(
                                    label = "Range",
                                    valueText = "${weapon.rangeWorld.toInt()}m",
                                    fraction = weapon.rangeWorld / 860f,
                                    barColor = ZoneCyan,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                TacticalStatBar(
                                    label = "Fire Rate",
                                    valueText = "${(60000f / weapon.fireRateMs).toInt()} RPM",
                                    fraction = (1000f / weapon.fireRateMs) / 14f,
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
                            Button(
                                onClick = { onEquipWeapon(activeWeaponSlot, weapon.id) },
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
                                    text = if (equippedInSlot) "EQUIPPED IN ${if (activeWeaponSlot == 0) "PRIMARY" else "SECONDARY"}"
                                    else "EQUIP TO ${if (activeWeaponSlot == 0) "PRIMARY" else "SECONDARY"} (FREE)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun VaultTabChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) FlareOrange else SlateContainer,
        border = BorderStroke(1.dp, if (selected) TrophyGold else BorderHairline),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) ObsidianVoid else FlareOrange, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) ObsidianVoid else TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FreePill(text: String) {
    Surface(shape = RoundedCornerShape(4.dp), color = SignalEmerald.copy(alpha = 0.18f)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = SignalEmerald,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun VaultSummaryPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold, maxLines = 1)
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
