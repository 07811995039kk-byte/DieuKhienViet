package com.xiaomi.vietremote.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xiaomi.vietremote.data.AppPreferences
import com.xiaomi.vietremote.data.IrDatabase
import com.xiaomi.vietremote.data.RemoteRepository
import com.xiaomi.vietremote.ir.AcProtocolEncoder
import com.xiaomi.vietremote.ir.IrHardwareController
import com.xiaomi.vietremote.ir.IrHardwareInfo
import com.xiaomi.vietremote.ir.IrProtocolEncoder
import com.xiaomi.vietremote.model.AcState
import com.xiaomi.vietremote.model.DeviceCategory
import com.xiaomi.vietremote.model.EncodedIrFrame
import com.xiaomi.vietremote.model.FlipperIrParser
import com.xiaomi.vietremote.model.IrSignalSpec
import com.xiaomi.vietremote.model.IrTransmitLog
import com.xiaomi.vietremote.model.RemoteButton
import com.xiaomi.vietremote.model.RemoteButtonRole
import com.xiaomi.vietremote.model.RemoteProfile
import com.xiaomi.vietremote.model.SavedRemote
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RemoteUiState(
    val savedRemotes: List<SavedRemote> = emptyList(),
    val selectedRoom: String = "Tất cả",
    val hardwareInfo: IrHardwareInfo? = null,
    val preferences: AppPreferences = AppPreferences(),
    val isTransmitting: Boolean = false,
    val lastTransmitBanner: String? = null,
    val transmitLogs: List<IrTransmitLog> = emptyList()
) {
    val rooms: List<String>
        get() = listOf("Tất cả") + savedRemotes.map { it.roomName }.distinct()

    val filteredRemotes: List<SavedRemote>
        get() {
            val base = if (selectedRoom == "Tất cả") savedRemotes else savedRemotes.filter { it.roomName == selectedRoom }
            return base.sortedWith(compareByDescending<SavedRemote> { it.isPinned }.thenByDescending { it.lastUsedEpochMs })
        }
}

class RemoteViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RemoteRepository(application.applicationContext)
    private val irController = IrHardwareController(application.applicationContext)

    private val _uiState = MutableStateFlow(RemoteUiState())
    val uiState: StateFlow<RemoteUiState> = _uiState.asStateFlow()

    init {
        val remotes = repository.loadSavedRemotes()
        val prefs = repository.loadPreferences()
        val hw = irController.inspectHardware()
        _uiState.value = RemoteUiState(
            savedRemotes = remotes,
            hardwareInfo = hw,
            preferences = prefs
        )
    }

    fun refreshHardwareInfo() {
        _uiState.update { it.copy(hardwareInfo = irController.inspectHardware()) }
    }

    fun selectRoom(room: String) {
        _uiState.update { it.copy(selectedRoom = room) }
    }

    fun getRemoteById(id: String): SavedRemote? =
        _uiState.value.savedRemotes.firstOrNull { it.id == id }

    fun getProfileForRemote(remote: SavedRemote): RemoteProfile? =
        IrDatabase.getProfileById(remote.profileId)

    fun getAlternativeProfiles(remote: SavedRemote): List<RemoteProfile> =
        IrDatabase.getAlternativeProfilesForBrand(remote.category, remote.brand)

    fun switchRemoteProfile(remoteId: String, newProfileId: String) {
        val updated = _uiState.value.savedRemotes.map {
            if (it.id == remoteId) it.copy(profileId = newProfileId) else it
        }
        repository.saveRemotes(updated)
        _uiState.update { it.copy(savedRemotes = updated) }
    }

    fun addPairedRemote(
        profile: RemoteProfile,
        customName: String,
        roomName: String
    ): SavedRemote {
        val newRemote = SavedRemote(
            displayName = customName.trim().ifEmpty { "${profile.category.shortNameVi} ${profile.brand}" },
            roomName = roomName.trim().ifEmpty { "Phòng khách" },
            category = profile.category,
            brand = profile.brand,
            profileId = profile.id,
            isPinned = false,
            acState = AcState(power = false, temperatureC = 25)
        )
        val updated = listOf(newRemote) + _uiState.value.savedRemotes
        repository.saveRemotes(updated)
        _uiState.update { it.copy(savedRemotes = updated) }
        return newRemote
    }

    fun addCustomRemote(
        name: String,
        roomName: String,
        buttons: List<RemoteButton>
    ): SavedRemote {
        val newRemote = SavedRemote(
            displayName = name.trim().ifEmpty { "Điều khiển tự tạo" },
            roomName = roomName.trim().ifEmpty { "Phòng khách" },
            category = DeviceCategory.CUSTOM,
            brand = "Tự tạo / DIY",
            profileId = "custom",
            customButtons = buttons
        )
        val updated = listOf(newRemote) + _uiState.value.savedRemotes
        repository.saveRemotes(updated)
        _uiState.update { it.copy(savedRemotes = updated) }
        return newRemote
    }

    fun deleteRemote(remoteId: String) {
        val updated = _uiState.value.savedRemotes.filterNot { it.id == remoteId }
        repository.saveRemotes(updated)
        _uiState.update { it.copy(savedRemotes = updated) }
    }

    fun togglePinRemote(remoteId: String) {
        val updated = _uiState.value.savedRemotes.map {
            if (it.id == remoteId) it.copy(isPinned = !it.isPinned) else it
        }
        repository.saveRemotes(updated)
        _uiState.update { it.copy(savedRemotes = updated) }
    }

    fun renameRemote(remoteId: String, newName: String, newRoom: String) {
        val updated = _uiState.value.savedRemotes.map {
            if (it.id == remoteId) {
                it.copy(
                    displayName = newName.trim().ifEmpty { it.displayName },
                    roomName = newRoom.trim().ifEmpty { it.roomName }
                )
            } else {
                it
            }
        }
        repository.saveRemotes(updated)
        _uiState.update { it.copy(savedRemotes = updated) }
    }

    /**
     * Quick power button directly on the Home screen card.
     */
    fun triggerQuickPower(remote: SavedRemote) {
        if (remote.category == DeviceCategory.AC) {
            val nextState = remote.acState.copy(power = !remote.acState.power)
            updateAcStateAndTransmit(remote.id, nextState, isPowerCommand = true)
        } else {
            val buttons = if (remote.category == DeviceCategory.CUSTOM) {
                remote.customButtons
            } else {
                IrDatabase.getProfileById(remote.profileId)?.buttons.orEmpty()
            }
            val powerBtn = buttons.firstOrNull { it.role == RemoteButtonRole.POWER } ?: buttons.firstOrNull()
            if (powerBtn != null) {
                sendButtonSignal(remote.displayName, powerBtn)
                touchRemote(remote.id)
            }
        }
    }

    /**
     * Stateful Air Conditioner control: saves new AC state and transmits full checksummed frame.
     */
    fun updateAcStateAndTransmit(
        remoteId: String,
        newState: AcState,
        isPowerCommand: Boolean = false
    ) {
        val remote = getRemoteById(remoteId) ?: return
        val profile = IrDatabase.getProfileById(remote.profileId)
        val protocol = profile?.acProtocol ?: return

        val clampedState = newState.copy(
            temperatureC = newState.temperatureC.coerceIn(protocol.minTemp, protocol.maxTemp)
        )
        val updatedList = _uiState.value.savedRemotes.map {
            if (it.id == remoteId) {
                it.copy(acState = clampedState, lastUsedEpochMs = System.currentTimeMillis())
            } else {
                it
            }
        }
        repository.saveRemotes(updatedList)
        _uiState.update { it.copy(savedRemotes = updatedList) }

        val frame = AcProtocolEncoder.encode(protocol, clampedState, isPowerCommand = isPowerCommand)
        val actionLabel = if (!clampedState.power) {
            "Tắt điều hòa"
        } else {
            "${clampedState.temperatureC}°C • ${clampedState.mode.shortNameVi} • Gió ${clampedState.fanSpeed.shortNameVi}"
        }
        transmitEncodedFrame(remote.displayName, actionLabel, frame)
    }

    /**
     * Test an AC profile during the Smart Pairing Wizard before saving.
     */
    fun testPairingAcProfile(profile: RemoteProfile, powerOn: Boolean = true) {
        val proto = profile.acProtocol ?: return
        val testState = AcState(power = powerOn, temperatureC = 25)
        val frame = AcProtocolEncoder.encode(proto, testState, isPowerCommand = true)
        transmitEncodedFrame(
            deviceName = "${profile.brand} (Thử mã #${profile.codeIndex})",
            actionLabel = if (powerOn) "Thử Bật 25°C" else "Thử Tắt",
            frame = frame
        )
    }

    /**
     * Test a discrete button during Smart Pairing or on a Standard Remote screen.
     */
    fun sendButtonSignal(deviceName: String, button: RemoteButton, remoteId: String? = null) {
        if (remoteId != null) touchRemote(remoteId)
        runCatching {
            IrProtocolEncoder.encode(button.signal)
        }.onSuccess { frame ->
            transmitEncodedFrame(deviceName, button.labelVi, frame)
        }.onFailure { err ->
            _uiState.update { it.copy(lastTransmitBanner = "Lỗi mã IR: ${err.message}") }
        }
    }

    /**
     * Send an arbitrary IR spec from the DIY IR Lab or Hardware Diagnostics test button.
     */
    fun sendRawSpec(label: String, spec: IrSignalSpec) {
        runCatching {
            IrProtocolEncoder.encode(spec)
        }.onSuccess { frame ->
            transmitEncodedFrame("Phòng thí nghiệm IR", label, frame)
        }.onFailure { err ->
            _uiState.update { it.copy(lastTransmitBanner = "Lỗi định dạng mã: ${err.message}") }
        }
    }

    fun parseFlipperIrContent(text: String): List<RemoteButton> = FlipperIrParser.parse(text)

    fun updatePreferences(transform: (AppPreferences) -> AppPreferences) {
        val next = transform(_uiState.value.preferences)
        repository.savePreferences(next)
        _uiState.update { it.copy(preferences = next) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(lastTransmitBanner = null) }
    }

    private fun touchRemote(remoteId: String) {
        val updated = _uiState.value.savedRemotes.map {
            if (it.id == remoteId) it.copy(lastUsedEpochMs = System.currentTimeMillis()) else it
        }
        repository.saveRemotes(updated)
        _uiState.update { it.copy(savedRemotes = updated) }
    }

    private fun transmitEncodedFrame(deviceName: String, actionLabel: String, frame: EncodedIrFrame) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTransmitting = true) }
            val result = irController.transmit(frame, hapticEnabled = _uiState.value.preferences.hapticFeedback)
            val log = IrTransmitLog(
                timestampMs = System.currentTimeMillis(),
                deviceName = deviceName,
                actionLabel = actionLabel,
                frequencyHz = result.frequencyHz,
                pulseCount = result.pulseCount,
                summary = frame.summary,
                simulated = result.simulated
            )
            val banner = if (_uiState.value.preferences.showDebugSignal || result.simulated || !result.success) {
                "${result.messageVi} • ${frame.summary}"
            } else {
                null
            }
            _uiState.update { state ->
                state.copy(
                    lastTransmitBanner = banner,
                    transmitLogs = (listOf(log) + state.transmitLogs).take(30)
                )
            }
            delay(180)
            _uiState.update { it.copy(isTransmitting = false) }
        }
    }
}
