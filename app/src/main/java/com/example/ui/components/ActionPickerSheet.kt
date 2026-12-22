package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ActionBindingCodec
import com.example.core.ActionCatalog
import com.example.core.ActionCategory
import com.example.core.AppLanguage
import com.example.ui.theme.SignalGreen

/**
 * Searchable, category-filtered bottom sheet for assigning any action (or clearing to "none")
 * in 1–2 taps — matching flagship system apps.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionPickerSheet(
    title: String,
    currentActionId: String?,
    lang: AppLanguage,
    allowClear: Boolean = true,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isRu = lang == AppLanguage.RU
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ActionCategory.ALL) }
    var showAppPicker by remember { mutableStateOf(false) }

    val items by remember(query, category, lang) {
        derivedStateOf {
            val q = query.trim().lowercase()
            ActionCatalog.all.filter { def ->
                val catOk = category == ActionCategory.ALL || def.category == category
                val qOk = q.isEmpty() ||
                    def.title(lang).lowercase().contains(q) ||
                    def.description(lang).lowercase().contains(q) ||
                    def.id.lowercase().contains(q)
                catOk && qOk
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainer,
        contentColor = cs.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onSurface
                )
                Text(
                    text = "${items.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant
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
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionCategory.entries.forEach { cat ->
                    val selected = cat == category
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) cs.primary else cs.surfaceContainerHigh)
                            .border(1.dp, if (selected) cs.primary else cs.outlineVariant, RoundedCornerShape(12.dp))
                            .clickable { category = cat }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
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

            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (allowClear && query.isEmpty() && category == ActionCategory.ALL) {
                    item(key = "clear_none") {
                        val selected = currentActionId == "none" || currentActionId.isNullOrBlank()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) cs.primaryContainer else cs.surfaceContainerHigh)
                                .border(1.dp, if (selected) cs.primary else cs.outlineVariant, RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelect("none")
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Block, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = if (isRu) "Ничего не делать" else "Do nothing",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = cs.onSurface
                                )
                            }
                            if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = SignalGreen)
                        }
                    }
                }

                items(items, key = { it.id }) { def ->
                    val selected = ActionBindingCodec.baseActionId(currentActionId.orEmpty()) == def.id
                    val isGlobal = def.category == ActionCategory.ACCESSIBILITY
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) cs.primaryContainer else cs.surfaceContainerHigh)
                            .border(1.dp, if (selected) cs.primary else cs.outlineVariant, RoundedCornerShape(14.dp))
                            .clickable {
                                if (def.id == "launch_app") {
                                    showAppPicker = true
                                } else {
                                    onSelect(def.id)
                                    onDismiss()
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isGlobal) cs.tertiaryContainer else cs.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = actionIconFor(def.id),
                                    contentDescription = null,
                                    tint = if (isGlobal) cs.onTertiaryContainer else cs.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = def.title(lang),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = def.description(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        if (selected) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = SignalGreen)
                        } else {
                            StatusPill(
                                label = if (isGlobal) "A11Y" else "LIVE",
                                active = false
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAppPicker) {
        InstalledAppPickerSheet(
            lang = lang,
            currentPackage = ActionBindingCodec.extractLaunchPackage(currentActionId.orEmpty()),
            onSelectApp = { app ->
                onSelect(ActionBindingCodec.encodeLaunchApp(app.packageName))
                onDismiss()
            },
            onDismiss = { showAppPicker = false }
        )
    }
}
