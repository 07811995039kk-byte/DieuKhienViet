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
import com.xiaomi.vietremote.model.AcFanSpeed
import com.xiaomi.vietremote.model.AcMode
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AutoScanState(
    val isInitialized: Boolean = false,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val completedSweep: Boolean = false,
    val profiles: List<RemoteProfile> = emptyList(),
    val currentIndex: Int = 0,
    val intervalMs: Long = 2200L,
    val preferredBrand: String? = null,
    val replaceRemoteId: String? = null,
    val lastCommandVi: String = "",
    val transmitCounter: Int = 0
) {
    val currentProfile: RemoteProfile?
        get() = profiles.getOrNull(currentIndex)
}

data class RemoteUiState(
    val savedRemotes: List<SavedRemote> = emptyList(),
    val selectedRoom: String = "Tất cả",
    val hardwareInfo: IrHardwareInfo? = null,
    val preferences: AppPreferences = AppPreferences(),
    val isTransmitting: Boolean = false,
    val lastTransmitBanner: String? = null,
    val transmitLogs: List<IrTransmitLog> = emptyList(),
    val autoScan: AutoScanState = AutoScanState()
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

    private var autoScanJob: Job? = null
    private var scanManualProbeJob: Job? = null
    private var acDebounceJob: Job? = null
    private var pulseResetJob: Job? = null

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

    override fun onCleared() {
        autoScanJob?.cancel()
        scanManualProbeJob?.cancel()
        acDebounceJob?.cancel()
        pulseResetJob?.cancel()
        super.onCleared()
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
        IrDatabase.resolveProfile(remote.profileId)

    fun getAlternativeProfiles(remote: SavedRemote): List<RemoteProfile> =
        if (remote.category == DeviceCategory.AC) {
            IrDatabase.getAutoScanAcProfiles(remote.brand)
        } else {
            IrDatabase.getAlternativeProfilesForBrand(remote.category, remote.brand)
        }

    fun switchRemoteProfile(remoteId: String, newProfileId: String) {
        val resolvedProto = IrDatabase.resolveProfile(newProfileId)?.acProtocol
        val updated = _uiState.value.savedRemotes.map { remote ->
            if (remote.id == remoteId) {
                val clampedAc = if (resolvedProto != null) {
                    remote.acState.copy(
                        temperatureC = remote.acState.temperatureC.coerceIn(
                            resolvedProto.minTemp,
                            resolvedProto.maxTemp
                        )
                    )
                } else {
                    remote.acState
                }
                remote.copy(
                    profileId = newProfileId,
                    acState = clampedAc,
                    lastUsedEpochMs = System.currentTimeMillis()
                )
            } else {
                remote
            }
        }
        repository.saveRemotes(updated)
        _uiState.update { it.copy(savedRemotes = updated) }
    }

    fun addPairedRemote(
        profile: RemoteProfile,
        customName: String,
        roomName: String,
        initialAcPower: Boolean = false
    ): SavedRemote {
        val proto = profile.acProtocol
        val defaultTemp = if (proto != null) 25.coerceIn(proto.minTemp, proto.maxTemp) else 25
        val newRemote = SavedRemote(
            displayName = customName.trim().ifEmpty { "${profile.category.shortNameVi} ${profile.brand}" },
            roomName = roomName.trim().ifEmpty { "Phòng khách" },
            category = profile.category,
            brand = profile.brand,
            profileId = profile.id,
            isPinned = false,
            acState = AcState(power = initialAcPower, temperatureC = defaultTemp)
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
        val roomsAfter = listOf("Tất cả") + updated.map { it.roomName }.distinct()
        val nextSelectedRoom = if (_uiState.value.selectedRoom in roomsAfter) _uiState.value.selectedRoom else "Tất cả"
        repository.saveRemotes(updated)
        _uiState.update { it.copy(savedRemotes = updated, selectedRoom = nextSelectedRoom) }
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

    // =========================================================================
    // AUTO-SCAN ENGINE — Quét tự động toàn bộ 29 giao thức điều hòa
    // =========================================================================

    fun initAutoScan(preferredBrand: String? = null, replaceRemoteId: String? = null) {
        autoScanJob?.cancel()
        val effectiveBrand = preferredBrand
            ?: replaceRemoteId?.let { getRemoteById(it)?.brand }
        val queue = IrDatabase.getAutoScanAcProfiles(effectiveBrand)
        _uiState.update {
            it.copy(
                autoScan = AutoScanState(
                    isInitialized = true,
                    isRunning = false,
                    isPaused = false,
                    completedSweep = false,
                    profiles = queue,
                    currentIndex = 0,
                    intervalMs = it.autoScan.intervalMs,
                    preferredBrand = effectiveBrand,
                    replaceRemoteId = replaceRemoteId,
                    lastCommandVi = "",
                    transmitCounter = 0
                )
            )
        }
    }

    fun startAutoScan() {
        val scan = _uiState.value.autoScan
        if (scan.profiles.isEmpty()) return
        autoScanJob?.cancel()
        scanManualProbeJob?.cancel()

        val startIdx = if (scan.completedSweep) 0 else scan.currentIndex.coerceIn(0, scan.profiles.lastIndex)
        _uiState.update {
            it.copy(
                autoScan = it.autoScan.copy(
                    isRunning = true,
                    isPaused = false,
                    completedSweep = false,
                    currentIndex = startIdx
                )
            )
        }

        autoScanJob = viewModelScope.launch {
            var idx = startIdx
            while (isActive) {
                val currentScan = _uiState.value.autoScan
                if (!currentScan.isRunning || idx >= currentScan.profiles.size) break

                val profile = currentScan.profiles[idx]
                _uiState.update {
                    it.copy(
                        autoScan = it.autoScan.copy(
                            currentIndex = idx,
                            lastCommandVi = "Đang phát: BẬT 25°C (Làm lạnh)",
                            transmitCounter = it.autoScan.transmitCounter + 1
                        )
                    )
                }

                sendAutoScanProbe(profile, tempC = 25, power = true, isPowerCommand = true)

                val waitMs = _uiState.value.autoScan.intervalMs.coerceIn(1200L, 4500L)
                delay(waitMs)

                if (!_uiState.value.autoScan.isRunning) break
                idx += 1
                if (idx >= currentScan.profiles.size) {
                    _uiState.update {
                        it.copy(
                            autoScan = it.autoScan.copy(
                                isRunning = false,
                                isPaused = true,
                                completedSweep = true,
                                lastCommandVi = "Đã quét hết ${currentScan.profiles.size} giao thức. Bạn có thể lùi mã hoặc quét lại."
                            )
                        )
                    }
                    break
                }
            }
        }
    }

    fun pauseAutoScan() {
        autoScanJob?.cancel()
        _uiState.update {
            it.copy(
                autoScan = it.autoScan.copy(
                    isRunning = false,
                    isPaused = true
                )
            )
        }
    }

    fun stopAutoScan() {
        autoScanJob?.cancel()
        scanManualProbeJob?.cancel()
        _uiState.update {
            it.copy(
                autoScan = it.autoScan.copy(
                    isRunning = false,
                    isPaused = false
                )
            )
        }
    }

    fun setAutoScanInterval(intervalMs: Long) {
        _uiState.update {
            it.copy(autoScan = it.autoScan.copy(intervalMs = intervalMs.coerceIn(1200L, 4500L)))
        }
    }

    /**
     * Step backward (-1) or forward (+1) and immediately transmit a probe so the user
     * can pinpoint the exact code even if they tapped Stop 0.5s after the AC beeped.
     */
    fun stepAutoScan(delta: Int) {
        autoScanJob?.cancel()
        val scan = _uiState.value.autoScan
        if (scan.profiles.isEmpty()) return
        val nextIdx = (scan.currentIndex + delta).coerceIn(0, scan.profiles.lastIndex)
        val profile = scan.profiles[nextIdx]
        _uiState.update {
            it.copy(
                autoScan = it.autoScan.copy(
                    isRunning = false,
                    isPaused = true,
                    completedSweep = false,
                    currentIndex = nextIdx,
                    lastCommandVi = "Phát lại mã #${nextIdx + 1}: BẬT 25°C",
                    transmitCounter = it.autoScan.transmitCounter + 1
                )
            )
        }
        scanManualProbeJob?.cancel()
        scanManualProbeJob = viewModelScope.launch {
            sendAutoScanProbe(profile, tempC = 25, power = true, isPowerCommand = true)
        }
    }

    /**
     * Live verification buttons on the stopped candidate (e.g., 22°C, 27°C, OFF)
     * so user confirms 100% response before saving.
     */
    fun verifyAutoScanCommand(tempC: Int, power: Boolean) {
        autoScanJob?.cancel()
        val profile = _uiState.value.autoScan.currentProfile ?: return
        val label = if (!power) "Kiểm tra: TẮT điều hòa" else "Kiểm tra: Đặt ${tempC}°C"
        _uiState.update {
            it.copy(
                autoScan = it.autoScan.copy(
                    isRunning = false,
                    isPaused = true,
                    lastCommandVi = label,
                    transmitCounter = it.autoScan.transmitCounter + 1
                )
            )
        }
        scanManualProbeJob?.cancel()
        scanManualProbeJob = viewModelScope.launch {
            sendAutoScanProbe(profile, tempC = tempC, power = power, isPowerCommand = !power)
        }
    }

    fun confirmAutoScanAndSave(customName: String, roomName: String): SavedRemote? {
        stopAutoScan()
        val scan = _uiState.value.autoScan
        val profile = scan.currentProfile ?: return null

        val replaceId = scan.replaceRemoteId
        if (!replaceId.isNullOrBlank()) {
            switchRemoteProfile(replaceId, profile.id)
            return getRemoteById(replaceId)
        }

        val fallbackName = customName.trim().ifEmpty {
            val brandPart = scan.preferredBrand?.takeIf { it.isNotBlank() }
                ?: profile.acProtocol?.displayName?.substringBefore(" (")?.take(24)
                ?: "Điều hòa"
            if (brandPart.startsWith("Điều hòa", ignoreCase = true)) brandPart else "Điều hòa $brandPart"
        }
        return addPairedRemote(
            profile = profile,
            customName = fallbackName,
            roomName = roomName,
            initialAcPower = true
        )
    }

    private suspend fun sendAutoScanProbe(
        profile: RemoteProfile,
        tempC: Int,
        power: Boolean,
        isPowerCommand: Boolean
    ) {
        val proto = profile.acProtocol ?: return
        val safeTemp = tempC.coerceIn(proto.minTemp, proto.maxTemp)
        val probeState = AcState(
            power = power,
            temperatureC = safeTemp,
            mode = AcMode.COOL,
            fanSpeed = AcFanSpeed.AUTO,
            swingVertical = true
        )
        val frame = AcProtocolEncoder.encode(proto, probeState, isPowerCommand = isPowerCommand)
        val actionLabel = if (!power) "Quét tự động: TẮT" else "Quét tự động: BẬT ${safeTemp}°C"
        executeTransmitNow("Quét #${profile.codeIndex} • ${proto.displayName}", actionLabel, frame)
    }

    // =========================================================================
    // STANDARD & AC CONTROL
    // =========================================================================

    fun triggerQuickPower(remote: SavedRemote) {
        if (remote.category == DeviceCategory.AC) {
            val nextState = remote.acState.copy(power = !remote.acState.power)
            updateAcStateAndTransmit(remote.id, nextState, isPowerCommand = true)
        } else {
            val buttons = if (remote.category == DeviceCategory.CUSTOM) {
                remote.customButtons
            } else {
                IrDatabase.resolveProfile(remote.profileId)?.buttons.orEmpty()
            }
            val powerBtn = buttons.firstOrNull { it.role == RemoteButtonRole.POWER } ?: buttons.firstOrNull()
            if (powerBtn != null) {
                sendButtonSignal(remote.displayName, powerBtn)
                touchRemote(remote.id)
            }
        }
    }

    /**
     * Stateful Air Conditioner control:
     * - Updates UI & local storage immediately (0ms visual lag)
     * - Power commands transmit immediately; rapid temperature taps/dial drags coalesce
     *   in a 90ms latest-wins window so Xiaomi 14 IR blaster never queues stale bursts.
     */
    fun updateAcStateAndTransmit(
        remoteId: String,
        newState: AcState,
        isPowerCommand: Boolean = false
    ) {
        val remote = getRemoteById(remoteId) ?: return
        val profile = IrDatabase.resolveProfile(remote.profileId)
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
        _uiState.update { it.copy(savedRemotes = updatedList) }

        val frame = AcProtocolEncoder.encode(protocol, clampedState, isPowerCommand = isPowerCommand)
        val actionLabel = if (!clampedState.power) {
            "Tắt điều hòa"
        } else {
            "${clampedState.temperatureC}°C • ${clampedState.mode.shortNameVi} • Gió ${clampedState.fanSpeed.shortNameVi}"
        }

        acDebounceJob?.cancel()
        acDebounceJob = viewModelScope.launch {
            if (!isPowerCommand) {
                delay(90L)
            }
            withContext(Dispatchers.IO) {
                repository.saveRemotes(updatedList)
            }
            executeTransmitNow(remote.displayName, actionLabel, frame)
        }
    }

    fun testPairingAcProfile(profile: RemoteProfile, powerOn: Boolean = true) {
        val proto = profile.acProtocol ?: return
        val safeTemp = 25.coerceIn(proto.minTemp, proto.maxTemp)
        val testState = AcState(power = powerOn, temperatureC = safeTemp)
        val frame = AcProtocolEncoder.encode(proto, testState, isPowerCommand = true)
        transmitEncodedFrame(
            deviceName = "${profile.brand} (Thử mã #${profile.codeIndex})",
            actionLabel = if (powerOn) "Thử Bật ${safeTemp}°C" else "Thử Tắt",
            frame = frame
        )
    }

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
            executeTransmitNow(deviceName, actionLabel, frame)
        }
    }

    private suspend fun executeTransmitNow(deviceName: String, actionLabel: String, frame: EncodedIrFrame) {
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
                transmitLogs = (listOf(log) + state.transmitLogs).take(40)
            )
        }
        pulseResetJob?.cancel()
        pulseResetJob = viewModelScope.launch {
            delay(180L)
            _uiState.update { it.copy(isTransmitting = false) }
        }
    }
}
