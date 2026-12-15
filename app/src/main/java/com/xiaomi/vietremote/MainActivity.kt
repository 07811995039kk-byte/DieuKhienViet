package com.xiaomi.vietremote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xiaomi.vietremote.model.DeviceCategory
import com.xiaomi.vietremote.ui.screens.AcRemoteScreen
import com.xiaomi.vietremote.ui.screens.AddDeviceWizardScreen
import com.xiaomi.vietremote.ui.screens.AutoScanScreen
import com.xiaomi.vietremote.ui.screens.DiagnosticsScreen
import com.xiaomi.vietremote.ui.screens.DiyIrLabScreen
import com.xiaomi.vietremote.ui.screens.HomeScreen
import com.xiaomi.vietremote.ui.screens.StandardRemoteScreen
import com.xiaomi.vietremote.ui.theme.LocalExtendedColors
import com.xiaomi.vietremote.ui.theme.VietRemoteTheme
import com.xiaomi.vietremote.viewmodel.RemoteViewModel

private sealed interface AppRoute {
    data object Home : AppRoute
    data class AddWizard(val initialCategory: DeviceCategory? = null) : AppRoute
    data class AutoScan(
        val preferredBrand: String? = null,
        val replaceRemoteId: String? = null
    ) : AppRoute
    data class RemoteControl(val remoteId: String) : AppRoute
    data object DiyLab : AppRoute
    data object Diagnostics : AppRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VietRemoteApp()
        }
    }
}

@Composable
private fun VietRemoteApp(vm: RemoteViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsState()
    var route by remember { mutableStateOf<AppRoute>(AppRoute.Home) }

    BackHandler(enabled = route !is AppRoute.Home) {
        if (route is AppRoute.AutoScan) {
            vm.stopAutoScan()
            val replaceId = (route as AppRoute.AutoScan).replaceRemoteId
            route = if (replaceId != null) AppRoute.RemoteControl(replaceId) else AppRoute.Home
        } else {
            route = AppRoute.Home
        }
    }

    VietRemoteTheme(themeMode = uiState.preferences.darkThemeMode) {
        val ext = LocalExtendedColors.current
        val showBottomBar = route !is AppRoute.RemoteControl && route !is AppRoute.AutoScan

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ext.canvasDeep)
        ) {
            when (val current = route) {
                is AppRoute.Home -> {
                    HomeScreen(
                        uiState = uiState,
                        onSelectRoom = vm::selectRoom,
                        onOpenRemote = { remote -> route = AppRoute.RemoteControl(remote.id) },
                        onQuickPower = vm::triggerQuickPower,
                        onQuickAcTempChange = { remote, nextState ->
                            vm.updateAcStateAndTransmit(remote.id, nextState, isPowerCommand = false)
                        },
                        onAddDevice = { cat -> route = AppRoute.AddWizard(cat) },
                        onLaunchAutoScan = { route = AppRoute.AutoScan() },
                        onTogglePin = vm::togglePinRemote,
                        onRenameRemote = vm::renameRemote,
                        onDeleteRemote = vm::deleteRemote,
                        modifier = Modifier.statusBarsPadding()
                    )
                }

                is AppRoute.AddWizard -> {
                    AddDeviceWizardScreen(
                        initialCategory = current.initialCategory,
                        uiState = uiState,
                        showBackButton = current.initialCategory != null,
                        onBack = { route = AppRoute.Home },
                        onTestAcProfile = vm::testPairingAcProfile,
                        onTestButton = { brand, btn -> vm.sendButtonSignal(brand, btn) },
                        onSavePairedRemote = { profile, name, room ->
                            val saved = vm.addPairedRemote(profile, name, room)
                            route = AppRoute.RemoteControl(saved.id)
                        },
                        onOpenDiyLab = { route = AppRoute.DiyLab },
                        onLaunchAutoScan = { brand -> route = AppRoute.AutoScan(preferredBrand = brand) }
                    )
                }

                is AppRoute.AutoScan -> {
                    AutoScanScreen(
                        preferredBrand = current.preferredBrand,
                        replaceRemoteId = current.replaceRemoteId,
                        uiState = uiState,
                        onInitScan = vm::initAutoScan,
                        onStartScan = vm::startAutoScan,
                        onPauseScan = vm::pauseAutoScan,
                        onStopScan = vm::stopAutoScan,
                        onStepScan = vm::stepAutoScan,
                        onSetInterval = vm::setAutoScanInterval,
                        onVerifyCommand = vm::verifyAutoScanCommand,
                        onConfirmSave = { name, room ->
                            val saved = vm.confirmAutoScanAndSave(name, room)
                            route = if (saved != null) AppRoute.RemoteControl(saved.id) else AppRoute.Home
                        },
                        onBack = {
                            vm.stopAutoScan()
                            route = if (current.replaceRemoteId != null) {
                                AppRoute.RemoteControl(current.replaceRemoteId)
                            } else {
                                AppRoute.Home
                            }
                        }
                    )
                }

                is AppRoute.RemoteControl -> {
                    val remote = uiState.savedRemotes.firstOrNull { it.id == current.remoteId }
                    if (remote == null) {
                        route = AppRoute.Home
                    } else {
                        val profile = vm.getProfileForRemote(remote)
                        val alternatives = vm.getAlternativeProfiles(remote)
                        if (remote.category == DeviceCategory.AC) {
                            AcRemoteScreen(
                                remote = remote,
                                profile = profile,
                                alternativeProfiles = alternatives,
                                uiState = uiState,
                                onBack = { route = AppRoute.Home },
                                onUpdateAcState = { newState, isPower ->
                                    vm.updateAcStateAndTransmit(remote.id, newState, isPowerCommand = isPower)
                                },
                                onSwitchProfile = { newProfile ->
                                    vm.switchRemoteProfile(remote.id, newProfile.id)
                                },
                                onLaunchAutoScan = {
                                    route = AppRoute.AutoScan(
                                        preferredBrand = remote.brand,
                                        replaceRemoteId = remote.id
                                    )
                                }
                            )
                        } else {
                            StandardRemoteScreen(
                                remote = remote,
                                profile = profile,
                                alternativeProfiles = alternatives,
                                uiState = uiState,
                                onBack = { route = AppRoute.Home },
                                onPressButton = { btn ->
                                    vm.sendButtonSignal(remote.displayName, btn, remoteId = remote.id)
                                },
                                onSwitchProfile = { newProfile ->
                                    vm.switchRemoteProfile(remote.id, newProfile.id)
                                }
                            )
                        }
                    }
                }

                is AppRoute.DiyLab -> {
                    DiyIrLabScreen(
                        uiState = uiState,
                        onBack = { route = AppRoute.Home },
                        onSendRawSpec = vm::sendRawSpec,
                        onParseFlipper = vm::parseFlipperIrContent,
                        onSaveCustomRemote = { name, room, buttons ->
                            val saved = vm.addCustomRemote(name, room, buttons)
                            route = AppRoute.RemoteControl(saved.id)
                        }
                    )
                }

                is AppRoute.Diagnostics -> {
                    DiagnosticsScreen(
                        uiState = uiState,
                        onBack = { route = AppRoute.Home },
                        onRefreshHardware = vm::refreshHardwareInfo,
                        onTestIrBlaster = { spec -> vm.sendRawSpec("Kiểm tra mắt hồng ngoại", spec) },
                        onUpdatePreferences = vm::updatePreferences
                    )
                }
            }

            if (showBottomBar) {
                FloatingGlassBottomBar(
                    currentRoute = route,
                    onSelectRoute = { next ->
                        if (next is AppRoute.Diagnostics) vm.refreshHardwareInfo()
                        route = next
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun FloatingGlassBottomBar(
    currentRoute: AppRoute,
    onSelectRoute: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = ext.cardSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, ext.glassBorder),
        shadowElevation = 14.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                label = "Thiết bị",
                icon = Icons.Rounded.Home,
                selected = currentRoute is AppRoute.Home,
                onClick = { onSelectRoute(AppRoute.Home) },
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = "Thêm mới",
                icon = Icons.Rounded.Add,
                selected = currentRoute is AppRoute.AddWizard,
                onClick = { onSelectRoute(AppRoute.AddWizard(null)) },
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = "DIY / .ir",
                icon = Icons.Rounded.Science,
                selected = currentRoute is AppRoute.DiyLab,
                onClick = { onSelectRoute(AppRoute.DiyLab) },
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = "Xiaomi IR",
                icon = Icons.Rounded.Settings,
                selected = currentRoute is AppRoute.Diagnostics,
                onClick = { onSelectRoute(AppRoute.Diagnostics) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val activeColor = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) activeColor.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) activeColor else ext.subtleText,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) activeColor else ext.subtleText,
            maxLines = 1
        )
    }
}
