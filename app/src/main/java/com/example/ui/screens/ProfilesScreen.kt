package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.DeviceSnapshot
import com.example.core.FreedomConfiguration
import com.example.core.ProfileDefinition
import com.example.core.ProfileResolver
import com.example.core.ProfileRule
import com.example.ui.components.ChoiceChipGrid
import com.example.ui.components.NothingCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SettingToggleRow
import com.example.ui.components.StatusPill
import com.example.ui.components.SyncedIntSlider
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignalGreen
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProfilesScreen(
    config: FreedomConfiguration,
    snapshot: DeviceSnapshot,
    resolvedProfile: ProfileDefinition?,
    onUpsertProfile: (ProfileDefinition) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onDeleteProfile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isRu = config.language == AppLanguage.RU
    var editingProfile by remember { mutableStateOf<ProfileDefinition?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }

    val sortedProfiles = remember(config.profiles) {
        config.profiles.sortedByDescending { it.priority }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "profiles_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isRu) "Профили" else "Context Profiles",
                            style = MaterialTheme.typography.headlineMedium,
                            color = cs.onBackground
                        )
                        Text(
                            text = if (isRu) "Умные правила по контексту устройства"
                            else "Automatic rules based on device state",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showCreateSheet = true },
                        colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("profile_create_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isRu) "Создать" else "New")
                    }
                }
            }

            // Live Device Context Banner
            item(key = "live_context_banner") {
                NothingCard(accentBorder = resolvedProfile != null) {
                    SectionHeader(
                        title = if (isRu) "Текущий контекст" else "Live Context",
                        trailing = resolvedProfile?.name ?: (if (isRu) "Глобальный" else "Global")
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(ProfileResolver.formatClock(snapshot.minutesOfDay), active = false)
                        StatusPill(
                            label = "${snapshot.batteryPercent}%" + if (snapshot.charging) " ⚡" else "",
                            active = snapshot.charging,
                            activeColor = SignalGreen,
                            activeBg = SignalGreen.copy(alpha = 0.16f)
                        )
                        StatusPill(
                            label = if (snapshot.headsetConnected) "HEADSET ON" else "SPEAKER",
                            active = snapshot.headsetConnected,
                            activeColor = cs.primary,
                            activeBg = cs.primaryContainer
                        )
                        StatusPill(
                            label = if (snapshot.mediaPlaying) "MEDIA PLAYING" else "MEDIA IDLE",
                            active = snapshot.mediaPlaying
                        )
                    }
                }
            }

            // Quick Starter Profile Templates
            item(key = "profile_templates") {
                val templates = remember(isRu) {
                    listOf(
                        ProfileDefinition(
                            id = UUID.randomUUID().toString(),
                            name = if (isRu) "Ночь 22–07" else "Night 22–07",
                            rule = ProfileRule(startMinutes = 22 * 60, endMinutes = 7 * 60),
                            priority = 85,
                            enabled = true
                        ),
                        ProfileDefinition(
                            id = UUID.randomUUID().toString(),
                            name = if (isRu) "В наушниках" else "Headphones",
                            rule = ProfileRule(headsetConnected = true),
                            priority = 75,
                            enabled = true
                        ),
                        ProfileDefinition(
                            id = UUID.randomUUID().toString(),
                            name = if (isRu) "На зарядке" else "Desk Charge",
                            rule = ProfileRule(charging = true),
                            priority = 45,
                            enabled = true
                        )
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    templates.forEach { tpl ->
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(cs.surfaceContainer)
                                .border(1.dp, cs.outlineVariant, RoundedCornerShape(12.dp))
                                .clickable { onUpsertProfile(tpl) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = cs.primary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("+ ${tpl.name}", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                        }
                    }
                }
            }

            items(sortedProfiles, key = { it.id }) { profile ->
                val isActiveMatch = resolvedProfile?.id == profile.id
                val macroName = config.macros.firstOrNull { it.id == profile.macroId }?.name

                NothingCard(accentBorder = isActiveMatch) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface
                                )
                                Spacer(Modifier.width(8.dp))
                                StatusPill(label = "P${profile.priority}", active = false)
                            }
                            if (isActiveMatch) {
                                Spacer(Modifier.height(4.dp))
                                StatusPill(
                                    label = if (isRu) "АКТИВЕН СЕЙЧАС" else "ACTIVE NOW",
                                    active = true,
                                    activeColor = SignalGreen,
                                    activeBg = SignalGreen.copy(alpha = 0.16f)
                                )
                            }
                        }
                        Switch(checked = profile.enabled, onCheckedChange = { onToggleEnabled(profile.id, it) })
                    }

                    Spacer(Modifier.height(10.dp))

                    val chips = buildList {
                        profile.rule.packageName?.takeIf { it.isNotBlank() }?.let { add("PKG: $it") }
                        profile.rule.charging?.let { add(if (it) "CHARGING" else "BATTERY") }
                        profile.rule.headsetConnected?.let { add(if (it) "HEADSET ON" else "NO HEADSET") }
                        profile.rule.mediaPlaying?.let { add(if (it) "MEDIA ON" else "MEDIA OFF") }
                        profile.rule.screenLocked?.let { add(if (it) "LOCKED" else "UNLOCKED") }
                        if (profile.rule.startMinutes != null && profile.rule.endMinutes != null) {
                            add("${ProfileResolver.formatClock(profile.rule.startMinutes)}–${ProfileResolver.formatClock(profile.rule.endMinutes)}")
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        chips.forEach { chip -> StatusPill(label = chip, active = false) }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (macroName != null) "${if (isRu) "Макрос" else "Macro"}: $macroName"
                            else (if (isRu) "Макрос не назначен" else "No macro linked"),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = cs.onSurfaceVariant
                        )
                        Row {
                            IconButton(onClick = { editingProfile = profile }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit profile", tint = cs.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteProfile(profile.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete profile", tint = cs.error)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    val draftTarget = if (showCreateSheet) {
        ProfileDefinition(
            id = UUID.randomUUID().toString(),
            name = if (isRu) "Новый профиль" else "New Profile",
            rule = ProfileRule(charging = true),
            priority = 60,
            enabled = true
        )
    } else editingProfile

    if (draftTarget != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var name by remember(draftTarget.id) { mutableStateOf(draftTarget.name) }
        var priority by remember(draftTarget.id) { mutableIntStateOf(draftTarget.priority) }
        var pkg by remember(draftTarget.id) { mutableStateOf(draftTarget.rule.packageName.orEmpty()) }
        var useCharging by remember(draftTarget.id) { mutableStateOf(draftTarget.rule.charging != null) }
        var chargingVal by remember(draftTarget.id) { mutableStateOf(draftTarget.rule.charging ?: true) }
        var useHeadset by remember(draftTarget.id) { mutableStateOf(draftTarget.rule.headsetConnected != null) }
        var headsetVal by remember(draftTarget.id) { mutableStateOf(draftTarget.rule.headsetConnected ?: true) }
        var useMedia by remember(draftTarget.id) { mutableStateOf(draftTarget.rule.mediaPlaying != null) }
        var mediaVal by remember(draftTarget.id) { mutableStateOf(draftTarget.rule.mediaPlaying ?: true) }
        var useTime by remember(draftTarget.id) { mutableStateOf(draftTarget.rule.startMinutes != null && draftTarget.rule.endMinutes != null) }
        var startClock by remember(draftTarget.id) { mutableStateOf(ProfileResolver.formatClock(draftTarget.rule.startMinutes ?: (22 * 60))) }
        var endClock by remember(draftTarget.id) { mutableStateOf(ProfileResolver.formatClock(draftTarget.rule.endMinutes ?: (7 * 60))) }
        var macroId by remember(draftTarget.id) { mutableStateOf(draftTarget.macroId) }

        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false; editingProfile = null },
            sheetState = sheetState,
            containerColor = cs.surfaceContainer,
            contentColor = cs.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (showCreateSheet) (if (isRu) "Новый профиль" else "Create Profile")
                    else (if (isRu) "Редактирование профиля" else "Edit Profile"),
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onSurface
                )
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (isRu) "Название" else "Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                SyncedIntSlider(if (isRu) "Приоритет" else "Priority", priority, 1, 100, "", { priority = it }, tag = "profile_priority")
                OutlinedTextField(value = pkg, onValueChange = { pkg = it }, label = { Text(if (isRu) "Пакет приложения (необяз.)" else "App package (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                SectionHeader(if (isRu) "Условия" else "Conditions")
                SettingToggleRow(if (isRu) "Учитывать зарядку" else "Match charging", useCharging, { useCharging = it })
                if (useCharging) ChoiceChipGrid(chargingVal, listOf(true to (if (isRu) "На зарядке" else "Charging"), false to (if (isRu) "От батареи" else "Battery")), { chargingVal = it })
                SettingToggleRow(if (isRu) "Учитывать гарнитуру" else "Match headset", useHeadset, { useHeadset = it })
                if (useHeadset) ChoiceChipGrid(headsetVal, listOf(true to (if (isRu) "Подключена" else "Connected"), false to (if (isRu) "Отключена" else "Disconnected")), { headsetVal = it })
                SettingToggleRow(if (isRu) "Учитывать медиа" else "Match media playing", useMedia, { useMedia = it })
                if (useMedia) ChoiceChipGrid(mediaVal, listOf(true to (if (isRu) "Играет" else "Playing"), false to (if (isRu) "Пауза" else "Idle")), { mediaVal = it })
                SettingToggleRow(if (isRu) "Интервал времени (можно через 00:00)" else "Time window (overnight supported)", useTime, { useTime = it })
                if (useTime) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = startClock, onValueChange = { startClock = it.take(5) }, label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = endClock, onValueChange = { endClock = it.take(5) }, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }

                if (config.macros.isNotEmpty()) {
                    SectionHeader(if (isRu) "Связанный макрос" else "Linked Macro")
                    val options = listOf<Pair<String?, String>>(null to (if (isRu) "Нет" else "None")) + config.macros.map { it.id to it.name }
                    ChoiceChipGrid(macroId, options, { macroId = it })
                }

                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        val rule = ProfileRule(
                            packageName = pkg.trim().ifBlank { null },
                            charging = if (useCharging) chargingVal else null,
                            headsetConnected = if (useHeadset) headsetVal else null,
                            mediaPlaying = if (useMedia) mediaVal else null,
                            startMinutes = if (useTime) ProfileResolver.parseClock(startClock) ?: (22 * 60) else null,
                            endMinutes = if (useTime) ProfileResolver.parseClock(endClock) ?: (7 * 60) else null
                        )
                        onUpsertProfile(draftTarget.copy(name = name.trim().ifBlank { "Profile" }, priority = priority, rule = rule, macroId = macroId))
                        showCreateSheet = false
                        editingProfile = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("profile_save_button")
                ) {
                    Text(if (isRu) "Сохранить профиль" else "Save Profile")
                }
            }
        }
    }
}
