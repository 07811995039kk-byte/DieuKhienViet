package com.xiaomi.vietremote.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.xiaomi.vietremote.model.EncodedIrFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class IrHardwareInfo(
    val hasIrEmitter: Boolean,
    val deviceModel: String,
    val manufacturer: String,
    val androidVersion: String,
    val isXiaomiDevice: Boolean,
    val carrierRangesHz: List<IntRange>,
    val statusMessageVi: String
)

data class TransmitResult(
    val success: Boolean,
    val simulated: Boolean,
    val frequencyHz: Int,
    val pulseCount: Int,
    val durationMs: Double,
    val messageVi: String
)

/**
 * Hardware Abstraction Layer around Android's ConsumerIrManager, specifically hardened
 * for Xiaomi 14 / HyperOS (Android 14 & 15):
 * - Caches ConsumerIrManager + carrier ranges + emitter presence to avoid per-tap Binder IPC lag
 * - Automatically invalidates cache and recovers if HyperOS binder service restarts
 * - Validates positive pulse durations and clamps carrier frequency against hardware ranges
 * - Executes blocking HAL transmit() on Dispatchers.IO with strict lock serialization
 * - Provides crisp tactile haptic feedback & graceful simulation mode on non-IR devices
 */
class IrHardwareController(private val context: Context) {

    @Volatile
    private var cachedManager: ConsumerIrManager? = null

    @Volatile
    private var cachedHasIr: Boolean? = null

    @Volatile
    private var cachedRanges: List<IntRange>? = null

    private val transmitLock = Any()

    private fun getManager(): ConsumerIrManager? {
        val current = cachedManager
        if (current != null) return current
        return try {
            val mgr = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
            cachedManager = mgr
            mgr
        } catch (_: Throwable) {
            null
        }
    }

    private fun invalidateCache() {
        cachedManager = null
        cachedHasIr = null
        cachedRanges = null
    }

    fun inspectHardware(): IrHardwareInfo {
        // Force fresh hardware check when user explicitly inspects diagnostics
        invalidateCache()
        val mgr = getManager()
        val hasIr = try {
            mgr?.hasIrEmitter() == true
        } catch (_: Throwable) {
            false
        }
        cachedHasIr = hasIr

        val ranges = if (hasIr) {
            try {
                mgr?.carrierFrequencies?.map { it.minFrequency..it.maxFrequency }.orEmpty()
            } catch (_: Throwable) {
                emptyList()
            }
        } else {
            emptyList()
        }
        cachedRanges = ranges

        val manufacturer = Build.MANUFACTURER.orEmpty()
        val model = Build.MODEL.orEmpty()
        val isXiaomi = manufacturer.contains("xiaomi", ignoreCase = true) ||
            manufacturer.contains("redmi", ignoreCase = true) ||
            manufacturer.contains("poco", ignoreCase = true) ||
            Build.BRAND.contains("xiaomi", ignoreCase = true)

        val message = when {
            hasIr && isXiaomi ->
                "Đã sẵn sàng mắt hồng ngoại Xiaomi ($model). Hỗ trợ phát xung chuẩn xác trên HyperOS."
            hasIr ->
                "Đã phát hiện mắt phát hồng ngoại trên $manufacturer $model."
            else ->
                "Thiết bị này không có mắt phát hồng ngoại vật lý. Ứng dụng chạy ở Chế độ Mô phỏng để bạn xem trước giao diện."
        }

        return IrHardwareInfo(
            hasIrEmitter = hasIr,
            deviceModel = "$manufacturer $model".trim(),
            manufacturer = manufacturer,
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            isXiaomiDevice = isXiaomi,
            carrierRangesHz = ranges,
            statusMessageVi = message
        )
    }

    suspend fun transmit(
        frame: EncodedIrFrame,
        hapticEnabled: Boolean = true
    ): TransmitResult = withContext(Dispatchers.IO) {
        if (hapticEnabled) triggerHaptic()

        val pattern = frame.patternUs
        if (pattern.size < 2 || pattern.any { it <= 0 }) {
            return@withContext TransmitResult(
                success = false,
                simulated = false,
                frequencyHz = frame.frequencyHz,
                pulseCount = pattern.size,
                durationMs = 0.0,
                messageVi = "Chuỗi xung hồng ngoại không hợp lệ."
            )
        }

        val mgr = getManager()
        val hasIr = cachedHasIr ?: try {
            val detected = mgr?.hasIrEmitter() == true
            cachedHasIr = detected
            detected
        } catch (_: Throwable) {
            invalidateCache()
            false
        }

        if (!hasIr || mgr == null) {
            return@withContext TransmitResult(
                success = true,
                simulated = true,
                frequencyHz = frame.frequencyHz,
                pulseCount = pattern.size,
                durationMs = frame.totalDurationMs,
                messageVi = "Mô phỏng phát ${frame.summary}"
            )
        }

        val clampedFreq = clampFrequency(mgr, frame.frequencyHz)
        synchronized(transmitLock) {
            try {
                mgr.transmit(clampedFreq, pattern)
                TransmitResult(
                    success = true,
                    simulated = false,
                    frequencyHz = clampedFreq,
                    pulseCount = pattern.size,
                    durationMs = frame.totalDurationMs,
                    messageVi = "Đã phát tín hiệu (${clampedFreq / 1000} kHz)"
                )
            } catch (ex: SecurityException) {
                TransmitResult(
                    success = false,
                    simulated = false,
                    frequencyHz = clampedFreq,
                    pulseCount = pattern.size,
                    durationMs = frame.totalDurationMs,
                    messageVi = "Thiếu quyền TRANSMIT_IR trên HyperOS: ${ex.message}"
                )
            } catch (ex: Throwable) {
                invalidateCache()
                TransmitResult(
                    success = false,
                    simulated = false,
                    frequencyHz = clampedFreq,
                    pulseCount = pattern.size,
                    durationMs = frame.totalDurationMs,
                    messageVi = "Lỗi phát IR: ${ex.message ?: "Vui lòng thử lại"}"
                )
            }
        }
    }

    private fun clampFrequency(mgr: ConsumerIrManager, requestedHz: Int): Int {
        val ranges = cachedRanges ?: try {
            val loaded = mgr.carrierFrequencies?.map { it.minFrequency..it.maxFrequency }.orEmpty()
            cachedRanges = loaded
            loaded
        } catch (_: Throwable) {
            emptyList()
        }

        if (ranges.isEmpty()) return requestedHz.coerceIn(30000, 60000)
        for (r in ranges) {
            if (requestedHz in r) return requestedHz
        }
        var best = requestedHz
        var minDist = Int.MAX_VALUE
        for (r in ranges) {
            val candidate = requestedHz.coerceIn(r.first, r.last)
            val dist = kotlin.math.abs(candidate - requestedHz)
            if (dist < minDist) {
                minDist = dist
                best = candidate
            }
        }
        return best
    }

    @Suppress("DEPRECATION")
    private fun triggerHaptic() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                )
            } else {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    vibrator?.vibrate(18L)
                }
            }
        } catch (_: Throwable) {
            // Ignore haptic failure on restricted devices
        }
    }
}
