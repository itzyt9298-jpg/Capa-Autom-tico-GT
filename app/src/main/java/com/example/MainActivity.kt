package com.example

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.ui.components.XtsSplashOverlay
import com.example.feature.about.AboutDeveloperScreen
import com.example.feature.automation.AutomationScreen
import com.example.feature.cleaner.CleanerScreen
import com.example.feature.dashboard.DashboardScreen
import com.example.feature.device.DeviceInfoScreen
import com.example.feature.display.DisplayControlScreen
import com.example.feature.gaming.GamingModeScreen
import com.example.feature.performance.PerformanceScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.shell.ShellEngineScreen
import com.example.feature.tools.ToolsHubScreen
import com.example.feature.touch.TouchControlScreen
import com.example.ui.theme.CapaAutoTheme
import kotlinx.coroutines.launch
import java.util.Locale

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val iconOutlined: ImageVector,
    val iconFilled: ImageVector,
    val testTag: String
)

private val MAIN_TABS = listOf(
    BottomNavTab("dashboard", R.string.nav_dashboard, Icons.Outlined.Dashboard, Icons.Filled.Dashboard, "tab_dashboard"),
    BottomNavTab("gaming", R.string.nav_gaming, Icons.Outlined.SportsEsports, Icons.Filled.SportsEsports, "tab_gaming"),
    BottomNavTab("tools", R.string.nav_tools, Icons.Outlined.Build, Icons.Filled.Build, "tab_tools"),
    BottomNavTab("shell", R.string.nav_shell, Icons.Outlined.Terminal, Icons.Filled.Terminal, "tab_shell"),
    BottomNavTab("settings", R.string.nav_settings, Icons.Outlined.Settings, Icons.Filled.Settings, "tab_settings")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val appContainer = (application as CapaAutoApp).container
        setContent {
            val vm: AppViewModel = viewModel(factory = AppViewModel.factory(appContainer))
            CapaAutoRoot(vm)
        }
    }
}

@Composable
private fun CapaAutoRoot(vm: AppViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val inputDevices by vm.inputDevices.collectAsStateWithLifecycle()
    val launchableApps by vm.launchableApps.collectAsStateWithLifecycle()
    val shizukuStatus by vm.shizukuStatus.collectAsStateWithLifecycle()
    val shizukuDetail by vm.shizukuDetail.collectAsStateWithLifecycle()
    val scripts by vm.scripts.collectAsStateWithLifecycle()
    val scriptLogs by vm.scriptLogs.collectAsStateWithLifecycle()
    val cleanupHistory by vm.cleanupHistory.collectAsStateWithLifecycle()
    val automationProfiles by vm.automationProfiles.collectAsStateWithLifecycle()
    val automationHistory by vm.automationHistory.collectAsStateWithLifecycle()
    val cleanableFiles by vm.cleanableFiles.collectAsStateWithLifecycle()
    val storageSummaries by vm.storageSummaries.collectAsStateWithLifecycle()
    val isScanning by vm.isScanning.collectAsStateWithLifecycle()
    val isExecutingShell by vm.isExecutingShell.collectAsStateWithLifecycle()
    val lastShellResult by vm.lastShellResult.collectAsStateWithLifecycle()
    val gamingSession by vm.gamingSession.collectAsStateWithLifecycle()
    val beforeSnap by vm.beforeTouchSnapshot.collectAsStateWithLifecycle()
    val afterSnap by vm.afterTouchSnapshot.collectAsStateWithLifecycle()
    val isReady by vm.isReady.collectAsStateWithLifecycle()

    // Apply in-app language selection cleanly via Configuration context override
    val baseContext = LocalContext.current
    val localizedContext = remember(baseContext, settings.language.code) {
        val locale = Locale.forLanguageTag(settings.language.code)
        Locale.setDefault(locale)
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
        }
        baseContext.createConfigurationContext(config)
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "dashboard"
    val showMainNav = MAIN_TABS.any { it.route == currentRoute }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        vm.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    CompositionLocalProvider(LocalContext provides localizedContext) {
        CapaAutoTheme(themeMode = settings.themeMode, rgbMode = settings.rgbMode) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showMainNav && !useNavRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp
                            ) {
                                MAIN_TABS.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo("dashboard") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.iconFilled else tab.iconOutlined,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                        modifier = Modifier.testTag(tab.testTag),
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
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
                        if (showMainNav && useNavRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                MAIN_TABS.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo("dashboard") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.iconFilled else tab.iconOutlined,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.testTag),
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        )
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = "dashboard",
                            modifier = Modifier.weight(1f).fillMaxSize()
                        ) {
                            composable("dashboard") {
                                DashboardScreen(
                                    telemetry = telemetry,
                                    settings = settings,
                                    shizukuStatus = shizukuStatus,
                                    shizukuDetail = shizukuDetail,
                                    activeAutomationCount = automationProfiles.count { it.isActive },
                                    gamingActive = gamingSession.isActive,
                                    onRefresh = vm::refreshTelemetry,
                                    onRequestShizuku = vm::requestShizukuPermission,
                                    onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
                                )
                            }
                            composable("gaming") {
                                GamingModeScreen(
                                    telemetry = telemetry,
                                    settings = settings,
                                    session = gamingSession,
                                    launchableApps = launchableApps,
                                    onBack = null,
                                    onStartSession = vm::startGamingSession,
                                    onStopSession = vm::stopGamingSessionAndRestore,
                                    onTogglePin = vm::togglePinnedGame,
                                    onLaunchedApp = vm::markLaunchedApp,
                                    onRefreshApps = vm::refreshApps,
                                    onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
                                )
                            }
                            composable("tools") {
                                ToolsHubScreen(
                                    telemetry = telemetry,
                                    shizukuStatus = shizukuStatus,
                                    onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
                                )
                            }
                            composable("shell") {
                                ShellEngineScreen(
                                    scripts = scripts,
                                    logs = scriptLogs,
                                    shizukuStatus = shizukuStatus,
                                    isExecuting = isExecutingShell,
                                    lastResult = lastShellResult,
                                    onBack = null,
                                    onRunScript = { title, cmd -> vm.executeShellScript(title, cmd) },
                                    onStop = vm::stopShellExecution,
                                    onSaveScript = vm::saveScript,
                                    onDeleteScript = vm::deleteScript,
                                    onClearLogs = vm::clearShellLogs
                                )
                            }
                            composable("settings") {
                                SettingsScreen(
                                    settings = settings,
                                    onBack = null,
                                    onThemeChange = vm::setThemeMode,
                                    onRgbChange = vm::setRgbMode,
                                    onLanguageChange = vm::setLanguage,
                                    onNotificationsChange = vm::setNotificationsEnabled,
                                    onDefaultProfileChange = vm::setDefaultProfile,
                                    onExportSettings = vm::exportSettingsJson,
                                    onImportSettings = vm::importSettingsJson,
                                    onResetSettings = vm::resetAllSettings,
                                    onOpenAbout = { navController.navigate("about") { launchSingleTop = true } }
                                )
                            }
                            composable("touch") {
                                TouchControlScreen(
                                    settings = settings,
                                    inputDevices = inputDevices,
                                    shizukuStatus = shizukuStatus,
                                    beforeSnapshot = beforeSnap,
                                    afterSnapshot = afterSnap,
                                    onBack = { navController.popBackStack() },
                                    onSaveConfig = vm::saveTouchConfig,
                                    onRecordSnapshot = vm::saveTouchSnapshot
                                )
                            }
                            composable("display") {
                                DisplayControlScreen(
                                    telemetry = telemetry,
                                    backup = settings.displayBackup,
                                    presets = remember(telemetry) { vm.buildSafeDisplayPresets() },
                                    shizukuStatus = shizukuStatus,
                                    onBack = { navController.popBackStack() },
                                    onBackupOriginal = vm::backupOriginalDisplay,
                                    onApplyConfig = vm::applyDisplayConfig,
                                    onRestoreOriginal = vm::restoreOriginalDisplay
                                )
                            }
                            composable("performance") {
                                PerformanceScreen(
                                    telemetry = telemetry,
                                    settings = settings,
                                    shizukuStatus = shizukuStatus,
                                    onBack = { navController.popBackStack() },
                                    onSelectProfile = vm::applyPerformanceProfile,
                                    onApplyAnimScale = vm::applyAnimationScale
                                )
                            }
                            composable("cleaner") {
                                CleanerScreen(
                                    telemetry = telemetry,
                                    files = cleanableFiles,
                                    summaries = storageSummaries,
                                    history = cleanupHistory,
                                    isScanning = isScanning,
                                    onBack = { navController.popBackStack() },
                                    onScanSafe = vm::scanAppCacheAndTemp,
                                    onScanSafUri = vm::scanSafFolder,
                                    onToggleFile = vm::toggleCleanFileSelection,
                                    onSelectAll = vm::selectAllCleanable,
                                    onConfirmDelete = vm::deleteSelectedCleanableFiles
                                )
                            }
                            composable("device_info") {
                                DeviceInfoScreen(
                                    telemetry = telemetry,
                                    reportText = vm.formatTelemetryReport(),
                                    onBack = { navController.popBackStack() },
                                    onRefresh = vm::refreshTelemetry
                                )
                            }
                            composable("automation") {
                                AutomationScreen(
                                    profiles = automationProfiles,
                                    history = automationHistory,
                                    onBack = { navController.popBackStack() },
                                    onSaveProfile = vm::saveAutomationProfile,
                                    onDeleteProfile = vm::deleteAutomationProfile,
                                    onActivate = vm::activateAutomationProfile,
                                    onDeactivate = vm::deactivateAutomationProfile,
                                    onExportJson = vm::exportAutomationJson,
                                    onImportJson = vm::importAutomationJson
                                )
                            }
                            composable("about") {
                                AboutDeveloperScreen(
                                    onBack = { navController.popBackStack() },
                                    onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !isReady,
                    exit = fadeOut()
                ) {
                    XtsSplashOverlay(modifier = Modifier.background(Color(0xFF070709)))
                }
            }
        }
    }
}
