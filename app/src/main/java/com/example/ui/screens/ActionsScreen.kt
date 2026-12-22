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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import com.example.core.ActionBindingCodec
import com.example.core.ActionCatalog
import com.example.core.ActionCategory
import com.example.core.ActionDefinition
import com.example.core.ActionSpec
import com.example.core.AppLanguage
import com.example.core.GestureType
import com.example.ui.components.InstalledAppPickerSheet
import com.example.ui.components.NothingCard
import com.example.ui.components.StatusPill
import com.example.ui.components.actionIconFor
import com.example.ui.theme.SignalGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionsScreen(
    lang: AppLanguage,
    targetMacroName: String?,
    onTestAction: (ActionSpec) -> Unit,
    onAddToMacro: (ActionSpec) -> Unit,
    onAssignGesture: (GestureType, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isRu = lang == AppLanguage.RU
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ActionCategory.ALL) }
    var argDialogTarget by remember { mutableStateOf<Pair<ActionDefinition, Boolean>?>(null) }
    var pinDialogAction by remember { mutableStateOf<ActionDefinition?>(null) }
    var appPickerMode by remember { mutableStateOf<String?>(null) } // "test", "macro", "pin"
    var pendingPinAppId by remember { mutableStateOf<String?>(null) }

    val filteredActions by remember(query, selectedCategory, lang) {
        derivedStateOf {
            val q = query.trim().lowercase()
            ActionCatalog.all.filter { def ->
                val catOk = selectedCategory == ActionCategory.ALL || def.category == selectedCategory
                val queryOk = q.isEmpty() ||
                    def.title(lang).lowercase().contains(q) ||
                    def.description(lang).lowercase().contains(q) ||
                    def.id.lowercase().contains(q)
                catOk && queryOk
            }
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "actions_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isRu) "Каталог действий" else "Action Catalog",
                                style = MaterialTheme.typography.headlineMedium,
                                color = cs.onBackground
                            )
                            Text(
                                text = if (targetMacroName != null) {
                                    "${if (isRu) "Целевой макрос" else "Macro target"}: $targetMacroName"
                                } else {
                                    "${filteredActions.size} / ${ActionCatalog.all.size}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = "${filteredActions.size}",
                            active = true,
                            activeColor = cs.onPrimaryContainer,
                            activeBg = cs.primaryContainer
                        )
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(
                                if (isRu) "Поиск команды..." else "Search command...",
                                color = cs.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = cs.onSurfaceVariant) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("actions_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionCategory.entries.forEach { cat ->
                            val selected = cat == selectedCategory
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) cs.primary else cs.surfaceContainerHigh)
                                    .border(1.dp, if (selected) cs.primary else cs.outlineVariant, RoundedCornerShape(12.dp))
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isRu) cat.labelRu else cat.labelEn,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) cs.onPrimary else cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            items(filteredActions, key = { it.id }) { def ->
                val isGlobal = def.category == ActionCategory.ACCESSIBILITY
                NothingCard(padding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isGlobal) cs.tertiaryContainer else cs.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = actionIconFor(def.id),
                                contentDescription = def.title(lang),
                                tint = if (isGlobal) cs.onTertiaryContainer else cs.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = def.title(lang),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(6.dp))
                                StatusPill(
                                    label = if (isGlobal) "A11Y" else "LIVE",
                                    active = true,
                                    activeColor = if (isGlobal) cs.primary else SignalGreen,
                                    activeBg = if (isGlobal) cs.primaryContainer else SignalGreen.copy(alpha = 0.16f)
                                )
                            }
                            Text(
                                text = def.description(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                when {
                                    def.id == "launch_app" -> appPickerMode = "test"
                                    def.argumentKey != null -> argDialogTarget = def to false
                                    else -> onTestAction(ActionSpec(def.id))
                                }
                            },
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).testTag("action_test_${def.id}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isRu) "Тест" else "Test", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                if (def.id == "launch_app") appPickerMode = "pin"
                                else pinDialogAction = def
                            },
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).testTag("action_pin_${def.id}")
                        ) {
                            Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isRu) "На жест" else "Assign", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                when {
                                    def.id == "launch_app" -> appPickerMode = "macro"
                                    def.argumentKey != null -> argDialogTarget = def to true
                                    else -> onAddToMacro(ActionSpec(def.id))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.secondaryContainer,
                                contentColor = cs.onSecondaryContainer
                            ),
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).testTag("action_add_${def.id}")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isRu) "Макрос" else "Macro", maxLines = 1)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    // 1-Tap Assign Action directly to any Gesture
    pinDialogAction?.let { def ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { pinDialogAction = null },
            sheetState = sheetState,
            containerColor = cs.surfaceContainer,
            contentColor = cs.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${if (isRu) "Назначить" else "Assign"} «${def.title(lang)}»",
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onSurface
                )
                GestureType.entries.forEach { g ->
                    val label = when (g) {
                        GestureType.SINGLE -> if (isRu) "1× Одиночное нажатие" else "1× Single Press"
                        GestureType.DOUBLE -> if (isRu) "2× Двойное нажатие" else "2× Double Press"
                        GestureType.TRIPLE -> if (isRu) "3× Тройное нажатие" else "3× Triple Press"
                        GestureType.LONG -> if (isRu) "Длительное удержание" else "Long Press"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(cs.surfaceContainerHigh)
                            .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp))
                            .clickable {
                                onAssignGesture(g, pendingPinAppId ?: def.id)
                                pendingPinAppId = null
                                pinDialogAction = null
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                        Text(if (isRu) "ВЫБРАТЬ" else "SELECT", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    }
                }
            }
        }
    }

    appPickerMode?.let { mode ->
        InstalledAppPickerSheet(
            lang = lang,
            onSelectApp = { app ->
                when (mode) {
                    "test" -> onTestAction(ActionSpec("launch_app", mapOf("package" to app.packageName)))
                    "macro" -> onAddToMacro(ActionSpec("launch_app", mapOf("package" to app.packageName)))
                    "pin" -> {
                        pendingPinAppId = ActionBindingCodec.encodeLaunchApp(app.packageName)
                        pinDialogAction = ActionCatalog.find("launch_app")
                    }
                }
                appPickerMode = null
            },
            onDismiss = { appPickerMode = null }
        )
    }

    argDialogTarget?.let { (def, addToMacro) ->
        var value by remember(def.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { argDialogTarget = null },
            containerColor = cs.surfaceContainer,
            title = { Text(def.title(lang), color = cs.onSurface) },
            text = {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(def.argumentHint(lang) ?: "") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val key = def.argumentKey ?: "value"
                        val args = if (value.isNotBlank()) mapOf(key to value.trim()) else emptyMap()
                        val spec = ActionSpec(def.id, args)
                        if (addToMacro) onAddToMacro(spec) else onTestAction(spec)
                        argDialogTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary)
                ) {
                    Text(if (addToMacro) (if (isRu) "Добавить" else "Add") else (if (isRu) "Запустить" else "Run"))
                }
            },
            dismissButton = {
                TextButton(onClick = { argDialogTarget = null }) {
                    Text(if (isRu) "Отмена" else "Cancel", color = cs.onSurfaceVariant)
                }
            }
        )
    }
}
