package com.example

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.AppLanguage
import com.example.ui.StudioViewModel
import com.example.ui.components.DottedEMark
import com.example.ui.components.LiveEdgeOverlayLayer
import com.example.ui.screens.ActionsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HudStudioScreen
import com.example.ui.screens.MacrosScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.theme.MyApplicationTheme

private enum class StudioTab(
    val route: String,
    val labelRu: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Главная", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    HUD("hud", "HUD", "HUD", Icons.Filled.Tune, Icons.Outlined.Tune),
    ACTIONS("actions", "Действия", "Actions", Icons.Filled.Apps, Icons.Outlined.Apps),
    MACROS("macros", "Макросы", "Macros", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    PROFILES("profiles", "Профили", "Profiles", Icons.Filled.Layers, Icons.Outlined.Layers)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EssentialFreedomRoot()
        }
    }
}

@Composable
private fun EssentialFreedomRoot(viewModel: StudioViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val appearance = uiState.config.appearance

    MyApplicationTheme(
        useDynamicColor = appearance.useDynamicColor,
        themeMode = appearance.themeMode,
        pureOledBlack = appearance.pureOledBlack
    ) {
        EssentialFreedomApp(viewModel = viewModel)
    }
}

@Composable
private fun EssentialFreedomApp(viewModel: StudioViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(StudioTab.HOME) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackup(uri)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSnapshot()
                viewModel.refreshFreezer()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.statusBanner) {
        val message = uiState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        viewModel.clearBanner()
    }

    BackHandler(enabled = currentTab != StudioTab.HOME) {
        currentTab = StudioTab.HOME
    }

    val activeTheme = remember(
        uiState.config.selectedThemeId,
        uiState.config.themes,
        uiState.config.hud.useSystemColor,
        uiState.config.hud.adaptiveColors,
        uiState.lastSystemAccentArgb
    ) {
        viewModel.effectiveTheme()
    }

    val isRu = uiState.config.language == AppLanguage.RU

    Box(modifier = Modifier.fillMaxSize().background(cs.background)) {
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = cs.primary)
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = cs.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = cs.surfaceContainerHighest,
                                contentColor = cs.onSurface,
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    },
                    topBar = {
                        StudioTopBar(
                            language = uiState.config.language,
                            activeTab = currentTab,
                            onToggleLanguage = viewModel::toggleLanguage
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = cs.surface,
                                contentColor = cs.onSurface,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars,
                                modifier = Modifier.border(0.5.dp, cs.outlineVariant)
                            ) {
                                StudioTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = if (isRu) tab.labelRu else tab.labelEn
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = if (isRu) tab.labelRu else tab.labelEn,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = cs.onPrimaryContainer,
                                            selectedTextColor = cs.onSurface,
                                            indicatorColor = cs.primaryContainer,
                                            unselectedIconColor = cs.onSurfaceVariant,
                                            unselectedTextColor = cs.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = cs.surface,
                                contentColor = cs.onSurface,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .windowInsetsPadding(WindowInsets.safeDrawing)
                            ) {
                                Spacer(Modifier.size(12.dp))
                                StudioTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = if (isRu) tab.labelRu else tab.labelEn
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = if (isRu) tab.labelRu else tab.labelEn,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = cs.onPrimaryContainer,
                                            selectedTextColor = cs.onSurface,
                                            indicatorColor = cs.primaryContainer,
                                            unselectedIconColor = cs.onSurfaceVariant,
                                            unselectedTextColor = cs.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("rail_${tab.route}")
                                    )
                                }
                            }
                        }

                        Crossfade(
                            targetState = currentTab,
                            label = "studio_tab_crossfade",
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        ) { tab ->
                            when (tab) {
                                StudioTab.HOME -> HomeScreen(
                                    config = uiState.config,
                                    activeTheme = activeTheme,
                                    snapshot = uiState.snapshot,
                                    resolvedProfile = uiState.resolvedProfile,
                                    serviceConnected = uiState.serviceConnected,
                                    learningMode = uiState.learningMode,
                                    dndAccessGranted = uiState.dndAccessGranted,
                                    freezerEnv = uiState.freezerEnv,
                                    onOpenAccessibilitySettings = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    },
                                    onToggleLearnKey = viewModel::toggleLearningMode,
                                    onRefreshFreezer = viewModel::refreshFreezer,
                                    onRequestShizuku = viewModel::requestShizukuPermission,
                                    onTogglePackageFrozen = viewModel::setPackageFrozen,
                                    onFreezeAllPackages = viewModel::freezeAllEssentialPackages,
                                    onRestoreAllPackages = viewModel::restoreAllEssentialPackages,
                                    onAddCustomPackage = viewModel::addCustomFreezePackage,
                                    onRemoveCustomPackage = viewModel::removeCustomFreezePackage,
                                    onUpdateAppearance = viewModel::updateAppearance,
                                    onOpenHudStudio = { currentTab = StudioTab.HUD },
                                    onSetBinding = viewModel::setBinding,
                                    onUpdateTiming = viewModel::updateTiming,
                                    onTestAction = viewModel::testAction,
                                    onPulseHud = viewModel::pulseTestHud,
                                    onExportBackup = { exportLauncher.launch("essential-freedom-backup.json") },
                                    onImportBackup = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                                    onRefreshSnapshot = viewModel::refreshSnapshot
                                )

                                StudioTab.HUD -> HudStudioScreen(
                                    config = uiState.config,
                                    activeTheme = activeTheme,
                                    onUpdateHud = viewModel::updateHud,
                                    onSelectTheme = viewModel::selectTheme,
                                    onResetDefaults = viewModel::resetHudDefaults,
                                    onFullscreenTest = viewModel::pulseTestHud
                                )

                                StudioTab.ACTIONS -> {
                                    val targetMacroName = uiState.config.macros
                                        .firstOrNull { it.id == uiState.selectedMacroId }?.name
                                        ?: uiState.config.macros.firstOrNull()?.name
                                    ActionsScreen(
                                        lang = uiState.config.language,
                                        targetMacroName = targetMacroName,
                                        onTestAction = viewModel::testAction,
                                        onAddToMacro = viewModel::addActionToSelectedMacro,
                                        onAssignGesture = viewModel::setBinding
                                    )
                                }

                                StudioTab.MACROS -> MacrosScreen(
                                    config = uiState.config,
                                    selectedMacroId = uiState.selectedMacroId,
                                    macroRun = uiState.macroRun,
                                    onSelectMacro = viewModel::selectMacro,
                                    onCreateMacro = viewModel::createMacro,
                                    onCreateFromTemplate = viewModel::createMacroFromTemplate,
                                    onDuplicateMacro = viewModel::duplicateMacro,
                                    onDeleteMacro = viewModel::deleteMacro,
                                    onRenameMacro = viewModel::renameMacro,
                                    onUpdateFlags = viewModel::updateMacroFlags,
                                    onAddDelay = viewModel::addDelayToMacro,
                                    onMoveStep = viewModel::moveMacroStep,
                                    onRemoveStep = viewModel::removeMacroStep,
                                    onRunMacro = viewModel::runMacro,
                                    onCancelMacro = viewModel::cancelMacro,
                                    onGoToActions = { currentTab = StudioTab.ACTIONS }
                                )

                                StudioTab.PROFILES -> ProfilesScreen(
                                    config = uiState.config,
                                    snapshot = uiState.snapshot,
                                    resolvedProfile = uiState.resolvedProfile,
                                    onUpsertProfile = viewModel::upsertProfile,
                                    onToggleEnabled = viewModel::toggleProfileEnabled,
                                    onDeleteProfile = viewModel::deleteProfile
                                )
                            }
                        }
                    }
                }
            }
        }

        // Zero-idle-overhead live edge capsule overlay simulator
        LiveEdgeOverlayLayer(
            event = uiState.overlayEvent,
            theme = activeTheme,
            settings = uiState.config.hud
        )
    }
}

@Composable
private fun StudioTopBar(
    language: AppLanguage,
    activeTab: StudioTab,
    onToggleLanguage: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(cs.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DottedEMark(modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                text = "ESSENTIAL FREEDOM",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = cs.onBackground
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "/ ${activeTab.name}",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant.copy(alpha = 0.72f)
            )
        }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .background(cs.surfaceContainer)
                .border(1.dp, cs.outlineVariant, RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleLanguage)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("language_toggle_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (language == AppLanguage.RU) "RU · EN" else "EN · RU",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}
