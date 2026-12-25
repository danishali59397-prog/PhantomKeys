package com.phantom.keys.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EnhancedEncryption
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.PhantomKeysTheme
import com.phantom.keys.ui.screens.ArsenalScreen
import com.phantom.keys.ui.screens.StealthScreen
import com.phantom.keys.ui.screens.StudioScreen
import com.phantom.keys.ui.screens.VisualsScreen

private enum class CompanionTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    STUDIO("Studio", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    VISUALS("Visuals", Icons.Filled.Palette, Icons.Outlined.Palette),
    ARSENAL("Arsenal", Icons.Filled.EnhancedEncryption, Icons.Outlined.EnhancedEncryption),
    STEALTH("Stealth", Icons.Filled.Shield, Icons.Outlined.Shield)
}

@Composable
fun CompanionApp(viewModel: CompanionViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val setupStatus by viewModel.setupStatus.collectAsStateWithLifecycle()
    val expanders by viewModel.expanders.collectAsStateWithLifecycle()
    val userWords by viewModel.userWords.collectAsStateWithLifecycle()
    val clipboardEntries by viewModel.clipboardEntries.collectAsStateWithLifecycle()
    val vaultUnlocked by viewModel.vaultUnlocked.collectAsStateWithLifecycle()
    val vaultItems by viewModel.vaultItems.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val appsLoading by viewModel.appsLoading.collectAsStateWithLifecycle()
    val cipherLab by viewModel.cipherLab.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(CompanionTab.STUDIO) }
    val snackbarHostState = remember { SnackbarHostState() }

    if (currentTab != CompanionTab.STUDIO) {
        BackHandler { currentTab = CompanionTab.STUDIO }
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeToast()
    }

    PhantomKeysTheme(themeId = settings.themeId) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            CompanionTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            CompanionTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }

                    val contentModifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .widthIn(max = 720.dp)

                    when (currentTab) {
                        CompanionTab.STUDIO -> StudioScreen(
                            settings = settings,
                            setupStatus = setupStatus,
                            clipboardCount = clipboardEntries.size,
                            expanderCount = expanders.size,
                            onOpenImeSettings = viewModel::openImeSettings,
                            onPickKeyboard = viewModel::showImePicker,
                            onRefreshStatus = viewModel::refreshImeStatus,
                            onPanicNuke = viewModel::triggerPanicNuke,
                            modifier = contentModifier
                        )

                        CompanionTab.VISUALS -> VisualsScreen(
                            settings = settings,
                            onSelectTheme = viewModel::setTheme,
                            onSelectPerfMode = viewModel::setPerformanceMode,
                            onKeyHeightChange = viewModel::setKeyHeight,
                            onNumberRowChange = viewModel::setShowNumberRow,
                            onOneHandedChange = viewModel::setOneHandedMode,
                            onHapticsChange = viewModel::setHapticsEnabled,
                            onHapticStrengthChange = viewModel::setHapticStrength,
                            onPopupsChange = viewModel::setShowKeyPopups,
                            onGhostDefaultChange = viewModel::setGhostMode,
                            modifier = contentModifier
                        )

                        CompanionTab.ARSENAL -> ArsenalScreen(
                            settings = settings,
                            cipherLab = cipherLab,
                            vaultUnlocked = vaultUnlocked,
                            vaultItems = vaultItems,
                            expanders = expanders,
                            userWords = userWords,
                            onSavePassphrase = viewModel::saveCipherPassphrase,
                            onClearPassphrase = viewModel::clearCipherPassphrase,
                            onCipherInputChange = viewModel::updateCipherLabInput,
                            onRunCipherLab = viewModel::runCipherLab,
                            onCopyText = viewModel::copyToClipboard,
                            onSaveVaultPin = viewModel::saveVaultPin,
                            onUnlockVault = viewModel::unlockVaultWithPin,
                            onLockVault = viewModel::lockVault,
                            onAddVaultItem = viewModel::addVaultItem,
                            onDeleteVaultItem = viewModel::deleteVaultItem,
                            onAddExpander = viewModel::addExpander,
                            onDeleteExpander = viewModel::deleteExpander,
                            onAddWord = viewModel::addUserWord,
                            onDeleteWord = viewModel::deleteUserWord,
                            modifier = contentModifier
                        )

                        CompanionTab.STEALTH -> StealthScreen(
                            settings = settings,
                            installedApps = installedApps,
                            appsLoading = appsLoading,
                            onLoadApps = viewModel::loadInstalledApps,
                            onSaveCombo = viewModel::saveSecretCombo,
                            onAutoExpireOtpChange = viewModel::setAutoExpireOtps,
                            onPanicWipesHistoryChange = viewModel::setPanicWipesHistory,
                            onShowPanicButtonChange = viewModel::setShowPanicButton,
                            onBiometricVaultChange = viewModel::setBiometricVault,
                            onClearUnpinnedClipboard = viewModel::clearUnpinnedClipboard,
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }
}
