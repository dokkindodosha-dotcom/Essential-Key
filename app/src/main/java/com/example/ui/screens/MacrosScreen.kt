package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ActionCatalog
import com.example.core.ActionSpec
import com.example.core.AppLanguage
import com.example.core.FreedomConfiguration
import com.example.core.MacroDefinition
import com.example.core.MacroStep
import com.example.core.MacroValidator
import com.example.ui.MacroRunState
import com.example.ui.components.ChoiceChipGrid
import com.example.ui.components.NothingCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SettingToggleRow
import com.example.ui.components.StatusPill
import com.example.ui.components.SyncedIntSlider
import com.example.ui.components.actionIconFor
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import java.util.UUID

@Composable
fun MacrosScreen(
    config: FreedomConfiguration,
    selectedMacroId: String,
    macroRun: MacroRunState,
    onSelectMacro: (String) -> Unit,
    onCreateMacro: () -> Unit,
    onCreateFromTemplate: (MacroDefinition) -> Unit,
    onDuplicateMacro: (String) -> Unit,
    onDeleteMacro: (String) -> Unit,
    onRenameMacro: (String, String) -> Unit,
    onUpdateFlags: (String, Boolean, Boolean) -> Unit,
    onAddDelay: (String, Long) -> Unit,
    onMoveStep: (String, Int, Int) -> Unit,
    onRemoveStep: (String, Int) -> Unit,
    onRunMacro: (MacroDefinition) -> Unit,
    onCancelMacro: () -> Unit,
    onGoToActions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isRu = config.language == AppLanguage.RU
    val selected = config.macros.firstOrNull { it.id == selectedMacroId } ?: config.macros.firstOrNull()
    var showDelayDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "macro_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isRu) "Макросы" else "Macro Builder",
                            style = MaterialTheme.typography.headlineMedium,
                            color = cs.onBackground
                        )
                        Text(
                            text = if (isRu) "Цепочки действий с визуальным таймлайном"
                            else "Automated sequences with visual timeline",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onCreateMacro,
                        colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("macro_create_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isRu) "Новый" else "New")
                    }
                }
            }

            // 1-Tap Quick Templates Row
            item(key = "macro_templates") {
                val templates = remember(isRu) {
                    listOf(
                        MacroDefinition(
                            id = UUID.randomUUID().toString(),
                            name = if (isRu) "Сигнал фонариком" else "Torch Blink",
                            steps = listOf(
                                MacroStep.Action(UUID.randomUUID().toString(), ActionSpec("torch_toggle")),
                                MacroStep.Delay(UUID.randomUUID().toString(), 400L),
                                MacroStep.Action(UUID.randomUUID().toString(), ActionSpec("torch_toggle"))
                            )
                        ),
                        MacroDefinition(
                            id = UUID.randomUUID().toString(),
                            name = if (isRu) "Тихий режим" else "Quiet Mode",
                            steps = listOf(
                                MacroStep.Action(UUID.randomUUID().toString(), ActionSpec("volume_mute")),
                                MacroStep.Delay(UUID.randomUUID().toString(), 200L),
                                MacroStep.Action(UUID.randomUUID().toString(), ActionSpec("vibrate"))
                            )
                        ),
                        MacroDefinition(
                            id = UUID.randomUUID().toString(),
                            name = if (isRu) "Быстрая камера" else "Quick Camera",
                            steps = listOf(
                                MacroStep.Action(UUID.randomUUID().toString(), ActionSpec("vibrate")),
                                MacroStep.Delay(UUID.randomUUID().toString(), 150L),
                                MacroStep.Action(UUID.randomUUID().toString(), ActionSpec("open_camera"))
                            )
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
                                .clickable { onCreateFromTemplate(tpl) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = cs.primary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "+ ${tpl.name}",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurface
                            )
                        }
                    }
                }
            }

            // Macro Selector Strip
            item(key = "macro_strip") {
                if (config.macros.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        config.macros.forEach { macro ->
                            val active = macro.id == selected?.id
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) cs.primary else cs.surfaceContainerHigh)
                                    .border(1.dp, if (active) cs.primary else cs.outlineVariant, RoundedCornerShape(12.dp))
                                    .clickable { onSelectMacro(macro.id) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${macro.name} · ${macro.steps.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) cs.onPrimary else cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (selected != null) {
                val errors = MacroValidator.validate(selected, config.language)
                val isRunningThis = macroRun.isRunning && macroRun.macroId == selected.id

                item(key = "macro_editor_${selected.id}") {
                    NothingCard {
                        SectionHeader(
                            title = if (isRu) "Параметры сценария" else "Sequence Settings",
                            trailing = if (isRunningThis) macroRun.statusText else "${selected.steps.size} STEPS"
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = selected.name,
                            onValueChange = { onRenameMacro(selected.id, it) },
                            label = { Text(if (isRu) "Название макроса" else "Macro name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("macro_name_input")
                        )
                        Spacer(Modifier.height(6.dp))
                        SettingToggleRow(if (isRu) "Макрос включён" else "Enabled", selected.enabled, { onUpdateFlags(selected.id, it, selected.stopOnError) })
                        SettingToggleRow(if (isRu) "Стоп при ошибке" else "Stop on error", selected.stopOnError, { onUpdateFlags(selected.id, selected.enabled, it) })
                        if (errors.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            errors.forEach { err ->
                                Text(text = "• $err", style = MaterialTheme.typography.labelSmall, color = SignalAmber)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isRunningThis) {
                                Button(
                                    onClick = onCancelMacro,
                                    colors = ButtonDefaults.buttonColors(containerColor = SignalAmber),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("macro_stop_button")
                                ) {
                                    Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isRu) "Стоп" else "Stop")
                                }
                            } else {
                                Button(
                                    onClick = { onRunMacro(selected) },
                                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("macro_run_button")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isRu) "Запустить" else "Run Sequence")
                                }
                            }
                            IconButton(onClick = { onDuplicateMacro(selected.id) }, modifier = Modifier.testTag("macro_duplicate_button")) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate", tint = cs.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteMacro(selected.id) }, modifier = Modifier.testTag("macro_delete_button")) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = cs.error)
                            }
                        }
                    }
                }

                item(key = "macro_step_actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(onClick = onGoToActions, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRu) "Добавить шаг" else "Add Action")
                        }
                        OutlinedButton(onClick = { showDelayDialog = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).testTag("macro_add_delay_button")) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRu) "+ Пауза" else "+ Delay")
                        }
                    }
                }

                // Vertical Timeline Steps
                itemsIndexed(selected.steps, key = { _, step ->
                    when (step) {
                        is MacroStep.Action -> step.uid
                        is MacroStep.Delay -> step.uid
                    }
                }) { idx, step ->
                    val isCurrent = isRunningThis && macroRun.currentStepIndex == idx
                    val isLast = idx == selected.steps.lastIndex
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Timeline connector dot
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(24.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isCurrent) 12.dp else 9.dp)
                                    .clip(CircleShape)
                                    .background(if (isCurrent) SignalGreen else if (step is MacroStep.Delay) SignalAmber else cs.primary)
                            )
                            if (!isLast) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(34.dp)
                                        .background(cs.outlineVariant)
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        NothingCard(
                            accentBorder = isCurrent,
                            padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isCurrent) cs.primaryContainer else cs.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when (step) {
                                        is MacroStep.Action -> Icon(
                                            imageVector = actionIconFor(step.spec.id),
                                            contentDescription = null,
                                            tint = if (isCurrent) cs.onPrimaryContainer else cs.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        is MacroStep.Delay -> Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = null,
                                            tint = SignalAmber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when (step) {
                                            is MacroStep.Action -> ActionCatalog.find(step.spec.id)?.title(config.language) ?: step.spec.id
                                            is MacroStep.Delay -> "${if (isRu) "Пауза" else "Delay"} · ${step.millis} ms"
                                        },
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "#${idx + 1}" + if (step is MacroStep.Action && step.spec.args.isNotEmpty()) " · ${step.spec.args.values.first()}" else "",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                if (isCurrent) StatusPill("RUN", true, activeColor = SignalGreen)
                                IconButton(onClick = { onMoveStep(selected.id, idx, -1) }, enabled = idx > 0) {
                                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move up")
                                }
                                IconButton(onClick = { onMoveStep(selected.id, idx, 1) }, enabled = idx < selected.steps.lastIndex) {
                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move down")
                                }
                                IconButton(onClick = { onRemoveStep(selected.id, idx) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove step", tint = cs.error)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showDelayDialog && selected != null) {
        var delayMs by remember { mutableIntStateOf(350) }
        AlertDialog(
            onDismissRequest = { showDelayDialog = false },
            containerColor = cs.surfaceContainer,
            title = { Text(if (isRu) "Добавить паузу" else "Add Delay", color = cs.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChoiceChipGrid(
                        selected = delayMs,
                        options = listOf(150 to "150 ms", 350 to "350 ms", 750 to "750 ms", 1500 to "1.5 s"),
                        onSelect = { delayMs = it }
                    )
                    SyncedIntSlider(
                        label = if (isRu) "Точное значение" else "Exact duration",
                        value = delayMs, min = 10, max = 15000, unit = "ms",
                        onValueChange = { delayMs = it },
                        tag = "delay_dialog_slider"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddDelay(selected.id, delayMs.toLong())
                        showDelayDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary)
                ) {
                    Text(if (isRu) "Добавить" else "Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelayDialog = false }) {
                    Text(if (isRu) "Отмена" else "Cancel", color = cs.onSurfaceVariant)
                }
            }
        )
    }
}
