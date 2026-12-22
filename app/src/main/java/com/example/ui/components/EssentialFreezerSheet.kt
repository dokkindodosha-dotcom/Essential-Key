package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.freezer.EssentialKeyPresets
import com.example.freezer.FreezePackageStatus
import com.example.freezer.FreezerBackend
import com.example.freezer.FreezerEnvironment
import com.example.freezer.PackageFreezeState
import com.example.freezer.PackageFreezerEngine
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EssentialFreezerSheet(
    env: FreezerEnvironment,
    lang: AppLanguage,
    onRefresh: () -> Unit,
    onRequestShizuku: () -> Unit,
    onTogglePackage: (String, Boolean) -> Unit,
    onFreezeAll: () -> Unit,
    onRestoreAll: () -> Unit,
    onAddCustomPackage: (String) -> Unit,
    onRemoveCustomPackage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isRu = lang == AppLanguage.RU
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customInput by remember { mutableStateOf("") }
    var copiedHint by remember { mutableStateOf<String?>(null) }

    val backendReady = env.activeBackend != FreezerBackend.NONE
    val frozenCount = env.packages.count { it.state == PackageFreezeState.FROZEN }
    val installedCount = env.packages.count { it.state != PackageFreezeState.NOT_INSTALLED }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AcUnit,
                            contentDescription = null,
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isRu) "Заморозка Essential Key" else "Essential Key Freezer",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Text(
                            text = if (isRu) "Встроенная замена Hail · $frozenCount/$installedCount зам."
                            else "Built-in Hail replacement · $frozenCount/$installedCount frozen",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                if (env.isBusy) {
                    CircularProgressIndicator(
                        color = cs.primary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("freezer_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = if (isRu) "Обновить" else "Refresh",
                            tint = cs.onSurfaceVariant
                        )
                    }
                }
            }

            // Privilege / Shizuku Connection Card
            NothingCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = if (backendReady) SignalGreen else SignalAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when (env.activeBackend) {
                                FreezerBackend.SHIZUKU -> if (isRu) "Shizuku подключён" else "Shizuku connected"
                                FreezerBackend.ROOT -> if (isRu) "Root (su) активен" else "Root (su) active"
                                FreezerBackend.NONE -> when {
                                    env.shizukuRunning -> if (isRu) "Требуется доступ Shizuku" else "Shizuku permission needed"
                                    env.shizukuInstalled -> if (isRu) "Shizuku установлен, но остановлен" else "Shizuku installed, not running"
                                    else -> if (isRu) "Установите Shizuku или используйте ADB" else "Install Shizuku or use ADB"
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurface
                        )
                    }
                    StatusPill(
                        label = when (env.activeBackend) {
                            FreezerBackend.SHIZUKU -> "SHIZUKU"
                            FreezerBackend.ROOT -> "ROOT"
                            FreezerBackend.NONE -> "SETUP"
                        },
                        active = backendReady,
                        activeColor = SignalGreen,
                        activeBg = SignalGreen.copy(alpha = 0.16f)
                    )
                }

                if (!backendReady) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (isRu) {
                            "Чтобы отключать заводское действие без Root (как в Hail), запустите Shizuku по беспроводной отладке и выдайте разрешение."
                        } else {
                            "To freeze the factory key handler without root (just like Hail), start Shizuku via Wireless Debugging and grant access."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (env.shizukuRunning && !env.shizukuPermissionGranted) {
                            Button(
                                onClick = onRequestShizuku,
                                colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("freezer_grant_shizuku_button")
                            ) {
                                Text(if (isRu) "Разрешить Shizuku" else "Grant Shizuku")
                            }
                        } else if (env.shizukuInstalled) {
                            Button(
                                onClick = { launchShizukuApp(context) },
                                colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("freezer_open_shizuku_button")
                            ) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isRu) "Открыть Shizuku" else "Open Shizuku")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                copyText(
                                    context,
                                    "Essential Freedom ADB Freeze",
                                    EssentialKeyPresets.adbFreezeCommand(
                                        env.packages.map { it.packageName }.take(2)
                                    )
                                )
                                copiedHint = if (isRu) "Команда заморозки скопирована" else "Freeze command copied"
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("freezer_copy_adb_button")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRu) "Копир. ADB" else "Copy ADB", maxLines = 1)
                        }
                    }
                    copiedHint?.let { hint ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = SignalGreen
                        )
                    }
                }
            }

            // One-tap Master Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onFreezeAll,
                    enabled = backendReady && !env.isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("freezer_freeze_all_button")
                ) {
                    Icon(Icons.Filled.AcUnit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isRu) "Заморозить всё" else "Freeze All", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRestoreAll,
                    enabled = backendReady && !env.isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("freezer_restore_all_button")
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isRu) "Вернуть завод" else "Restore All", maxLines = 1)
                }
            }

            // Package List
            NothingCard {
                SectionHeader(
                    title = if (isRu) "Системные и свои пакеты" else "Target Packages",
                    trailing = "${env.packages.size}"
                )
                Spacer(Modifier.height(8.dp))
                env.packages.forEachIndexed { index, pkg ->
                    FreezerPackageRow(
                        item = pkg,
                        isRu = isRu,
                        backendReady = backendReady && !env.isBusy,
                        onToggle = { freeze -> onTogglePackage(pkg.packageName, freeze) },
                        onDelete = if (!pkg.isBuiltIn) ({ onRemoveCustomPackage(pkg.packageName) }) else null
                    )
                    if (index < env.packages.lastIndex) {
                        HorizontalDivider(color = cs.outlineVariant, modifier = Modifier.padding(vertical = 8.dp))
                    }
                }
            }

            // Add Custom Package Card
            NothingCard {
                SectionHeader(if (isRu) "Добавить свой пакет" else "Add Custom Package")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { customInput = it },
                        placeholder = {
                            Text(
                                "com.nothing.example",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("freezer_custom_package_input")
                    )
                    Button(
                        onClick = {
                            val value = customInput.trim()
                            if (EssentialKeyPresets.isValidPackageName(value)) {
                                onAddCustomPackage(value)
                                customInput = ""
                            } else {
                                onAddCustomPackage(value)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("freezer_add_package_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = if (isRu) "Добавить" else "Add")
                    }
                }
            }

            // Quick ADB Restore / Freeze Snippets
            if (backendReady) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            copyText(
                                context,
                                "Freeze Essential Key",
                                EssentialKeyPresets.adbFreezeCommand(env.packages.map { it.packageName })
                            )
                            copiedHint = if (isRu) "Freeze-команды скопированы" else "Freeze commands copied"
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ADB Freeze", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            copyText(
                                context,
                                "Restore Essential Key",
                                EssentialKeyPresets.adbRestoreCommand(env.packages.map { it.packageName })
                            )
                            copiedHint = if (isRu) "Restore-команды скопированы" else "Restore commands copied"
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ADB Restore", maxLines = 1)
                    }
                }
                copiedHint?.let { hint ->
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalGreen
                    )
                }
            }
        }
    }
}

@Composable
private fun FreezerPackageRow(
    item: FreezePackageStatus,
    isRu: Boolean,
    backendReady: Boolean,
    onToggle: (Boolean) -> Unit,
    onDelete: (() -> Unit)?
) {
    val cs = MaterialTheme.colorScheme
    val isFrozen = item.state == PackageFreezeState.FROZEN
    val isMissing = item.state == PackageFreezeState.NOT_INSTALLED

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isRu) item.labelRu else item.labelEn,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val badgeText = when (item.state) {
                    PackageFreezeState.FROZEN -> if (isRu) "ЗАМ." else "FROZEN"
                    PackageFreezeState.ACTIVE -> if (isRu) "АКТ." else "ACTIVE"
                    PackageFreezeState.NOT_INSTALLED -> if (isRu) "НЕТ" else "N/A"
                    PackageFreezeState.UNKNOWN -> "—"
                }
                val badgeColor = when (item.state) {
                    PackageFreezeState.FROZEN -> cs.primary
                    PackageFreezeState.ACTIVE -> SignalGreen
                    else -> cs.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.14f))
                        .border(0.5.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = badgeColor
                    )
                }
            }
            Text(
                text = item.packageName,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isRu) item.descriptionRu else item.descriptionEn,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = if (isRu) "Удалить пакет" else "Remove package",
                        tint = cs.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Switch(
                checked = isFrozen,
                enabled = backendReady && !isMissing,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("freeze_switch_${item.packageName}")
            )
        }
    }
}

private fun launchShizukuApp(context: Context) {
    val intent = context.packageManager.getLaunchIntentForPackage(PackageFreezerEngine.SHIZUKU_PACKAGE)
    if (intent != null) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}

private fun copyText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
