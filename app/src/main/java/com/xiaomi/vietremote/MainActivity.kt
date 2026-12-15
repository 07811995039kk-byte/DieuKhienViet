package com.xiaomi.vietremote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xiaomi.vietremote.model.DeviceCategory
import com.xiaomi.vietremote.ui.screens.AcRemoteScreen
import com.xiaomi.vietremote.ui.screens.AddDeviceWizardScreen
import com.xiaomi.vietremote.ui.screens.DiagnosticsScreen
import com.xiaomi.vietremote.ui.screens.DiyIrLabScreen
import com.xiaomi.vietremote.ui.screens.HomeScreen
import com.xiaomi.vietremote.ui.screens.StandardRemoteScreen
import com.xiaomi.vietremote.ui.theme.VietRemoteTheme
import com.xiaomi.vietremote.viewmodel.RemoteViewModel

private sealed interface AppRoute {
    data object Home : AppRoute
    data class AddWizard(val initialCategory: DeviceCategory? = null) : AppRoute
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
        route = AppRoute.Home
    }

    VietRemoteTheme(themeMode = uiState.preferences.darkThemeMode) {
        when (val current = route) {
            is AppRoute.Home -> {
                HomeScreen(
                    uiState = uiState,
                    onSelectRoom = vm::selectRoom,
                    onOpenRemote = { remote -> route = AppRoute.RemoteControl(remote.id) },
                    onQuickPower = vm::triggerQuickPower,
                    onAddDevice = { cat -> route = AppRoute.AddWizard(cat) },
                    onOpenDiyLab = { route = AppRoute.DiyLab },
                    onOpenDiagnostics = {
                        vm.refreshHardwareInfo()
                        route = AppRoute.Diagnostics
                    },
                    onTogglePin = vm::togglePinRemote,
                    onRenameRemote = vm::renameRemote,
                    onDeleteRemote = vm::deleteRemote
                )
            }

            is AppRoute.AddWizard -> {
                AddDeviceWizardScreen(
                    initialCategory = current.initialCategory,
                    uiState = uiState,
                    onBack = { route = AppRoute.Home },
                    onTestAcProfile = vm::testPairingAcProfile,
                    onTestButton = { brand, btn -> vm.sendButtonSignal(brand, btn) },
                    onSavePairedRemote = { profile, name, room ->
                        val saved = vm.addPairedRemote(profile, name, room)
                        route = AppRoute.RemoteControl(saved.id)
                    },
                    onOpenDiyLab = { route = AppRoute.DiyLab }
                )
            }

            is AppRoute.RemoteControl -> {
                val remote = uiState.savedRemotes.firstOrNull { it.id == current.remoteId }
                if (remote == null) {
                    route = AppRoute.Home
                } else {
                    val profile = vm.getProfileForRemote(remote)
                    if (remote.category == DeviceCategory.AC) {
                        AcRemoteScreen(
                            remote = remote,
                            profile = profile,
                            uiState = uiState,
                            onBack = { route = AppRoute.Home },
                            onUpdateAcState = { newState, isPower ->
                                vm.updateAcStateAndTransmit(remote.id, newState, isPowerCommand = isPower)
                            }
                        )
                    } else {
                        StandardRemoteScreen(
                            remote = remote,
                            profile = profile,
                            uiState = uiState,
                            onBack = { route = AppRoute.Home },
                            onPressButton = { btn ->
                                vm.sendButtonSignal(remote.displayName, btn, remoteId = remote.id)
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
    }
}
