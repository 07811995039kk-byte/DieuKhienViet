package com.xiaomi.vietremote.data

import android.content.Context
import com.xiaomi.vietremote.model.AcFanSpeed
import com.xiaomi.vietremote.model.AcMode
import com.xiaomi.vietremote.model.AcState
import com.xiaomi.vietremote.model.DeviceCategory
import com.xiaomi.vietremote.model.IrProtocolType
import com.xiaomi.vietremote.model.IrSignalSpec
import com.xiaomi.vietremote.model.RemoteButton
import com.xiaomi.vietremote.model.RemoteButtonRole
import com.xiaomi.vietremote.model.SavedRemote
import org.json.JSONArray
import org.json.JSONObject

data class AppPreferences(
    val hapticFeedback: Boolean = true,
    val darkThemeMode: String = "DARK", // DARK (flagship default), SYSTEM, LIGHT
    val showDebugSignal: Boolean = false
)

/**
 * 100% offline local storage using SharedPreferences + org.json.
 * Zero network calls, zero tracking, zero ads.
 */
class RemoteRepository(context: Context) {

    private val prefs = context.getSharedPreferences("viet_remote_store_v1", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_REMOTES = "saved_remotes_json"
        private const val KEY_HAPTIC = "pref_haptic"
        private const val KEY_THEME = "pref_theme"
        private const val KEY_DEBUG = "pref_debug_signal"
        private const val KEY_INITIALIZED = "pref_initialized"
    }

    fun loadPreferences(): AppPreferences = AppPreferences(
        hapticFeedback = prefs.getBoolean(KEY_HAPTIC, true),
        darkThemeMode = prefs.getString(KEY_THEME, "DARK") ?: "DARK",
        showDebugSignal = prefs.getBoolean(KEY_DEBUG, false)
    )

    fun savePreferences(appPrefs: AppPreferences) {
        prefs.edit()
            .putBoolean(KEY_HAPTIC, appPrefs.hapticFeedback)
            .putString(KEY_THEME, appPrefs.darkThemeMode)
            .putBoolean(KEY_DEBUG, appPrefs.showDebugSignal)
            .apply()
    }

    fun loadSavedRemotes(): List<SavedRemote> {
        val raw = prefs.getString(KEY_REMOTES, null)
        if (raw.isNullOrBlank()) {
            if (!prefs.getBoolean(KEY_INITIALIZED, false)) {
                val starter = defaultStarterRemotes()
                saveRemotes(starter)
                prefs.edit().putBoolean(KEY_INITIALIZED, true).apply()
                return starter
            }
            return emptyList()
        }
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    parseRemote(arr.getJSONObject(i))?.let { add(it) }
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun saveRemotes(remotes: List<SavedRemote>) {
        val arr = JSONArray()
        remotes.forEach { arr.put(serializeRemote(it)) }
        prefs.edit()
            .putString(KEY_REMOTES, arr.toString())
            .putBoolean(KEY_INITIALIZED, true)
            .apply()
    }

    private fun defaultStarterRemotes(): List<SavedRemote> = listOf(
        SavedRemote(
            displayName = "Điều hòa Casper",
            roomName = "Phòng khách",
            category = DeviceCategory.AC,
            brand = "Casper",
            profileId = "ac_casper_1",
            isPinned = true,
            acState = AcState(power = false, temperatureC = 25, mode = AcMode.COOL, fanSpeed = AcFanSpeed.AUTO)
        ),
        SavedRemote(
            displayName = "Điều hòa Mitsubishi Heavy",
            roomName = "Phòng ngủ",
            category = DeviceCategory.AC,
            brand = "Mitsubishi Heavy",
            profileId = "ac_mitsubishi_heavy_1",
            isPinned = true,
            acState = AcState(power = false, temperatureC = 26, mode = AcMode.COOL, fanSpeed = AcFanSpeed.AUTO)
        ),
        SavedRemote(
            displayName = "Tivi Samsung",
            roomName = "Phòng khách",
            category = DeviceCategory.TV,
            brand = "Samsung",
            profileId = "tv_samsung_1",
            isPinned = true
        )
    )

    private fun serializeRemote(r: SavedRemote): JSONObject = JSONObject().apply {
        put("id", r.id)
        put("displayName", r.displayName)
        put("roomName", r.roomName)
        put("category", r.category.id)
        put("brand", r.brand)
        put("profileId", r.profileId)
        put("isPinned", r.isPinned)
        put("lastUsedEpochMs", r.lastUsedEpochMs)
        put("acState", JSONObject().apply {
            put("power", r.acState.power)
            put("temperatureC", r.acState.temperatureC)
            put("mode", r.acState.mode.name)
            put("fanSpeed", r.acState.fanSpeed.name)
            put("swingVertical", r.acState.swingVertical)
            put("swingHorizontal", r.acState.swingHorizontal)
            put("turbo", r.acState.turbo)
            put("sleep", r.acState.sleep)
            put("eco", r.acState.eco)
            put("ledDisplay", r.acState.ledDisplay)
            put("timerHours", r.acState.timerHours)
        })
        val customArr = JSONArray()
        r.customButtons.forEach { btn ->
            customArr.put(JSONObject().apply {
                put("id", btn.id)
                put("labelVi", btn.labelVi)
                put("role", btn.role.name)
                put("protocol", btn.signal.protocol.name)
                put("address", btn.signal.address)
                put("command", btn.signal.command)
                put("extra", btn.signal.extra)
                put("prontoHex", btn.signal.prontoHex)
                put("rawFrequencyHz", btn.signal.rawFrequencyHz)
                put("rawPatternUs", btn.signal.rawPatternUs.joinToString(","))
                put("repeatCount", btn.signal.repeatCount)
            })
        }
        put("customButtons", customArr)
    }

    private fun parseRemote(o: JSONObject): SavedRemote? {
        return try {
            val acObj = o.optJSONObject("acState")
            val acState = if (acObj != null) {
                AcState(
                    power = acObj.optBoolean("power", false),
                    temperatureC = acObj.optInt("temperatureC", 25),
                    mode = AcMode.fromName(acObj.optString("mode", AcMode.COOL.name)),
                    fanSpeed = AcFanSpeed.fromName(acObj.optString("fanSpeed", AcFanSpeed.AUTO.name)),
                    swingVertical = acObj.optBoolean("swingVertical", true),
                    swingHorizontal = acObj.optBoolean("swingHorizontal", false),
                    turbo = acObj.optBoolean("turbo", false),
                    sleep = acObj.optBoolean("sleep", false),
                    eco = acObj.optBoolean("eco", false),
                    ledDisplay = acObj.optBoolean("ledDisplay", true),
                    timerHours = acObj.optInt("timerHours", 0)
                )
            } else {
                AcState()
            }

            val customArr = o.optJSONArray("customButtons")
            val customButtons = buildList {
                if (customArr != null) {
                    for (i in 0 until customArr.length()) {
                        val b = customArr.getJSONObject(i)
                        val proto = runCatching {
                            IrProtocolType.valueOf(b.optString("protocol", IrProtocolType.NEC.name))
                        }.getOrDefault(IrProtocolType.NEC)
                        val role = runCatching {
                            RemoteButtonRole.valueOf(b.optString("role", RemoteButtonRole.CUSTOM.name))
                        }.getOrDefault(RemoteButtonRole.CUSTOM)
                        val rawStr = b.optString("rawPatternUs", "")
                        val rawArr = if (rawStr.isBlank()) intArrayOf() else {
                            rawStr.split(",").mapNotNull { it.trim().toIntOrNull() }.toIntArray()
                        }
                        add(
                            RemoteButton(
                                id = b.optString("id", "btn_$i"),
                                labelVi = b.optString("labelVi", "Nút ${i + 1}"),
                                role = role,
                                signal = IrSignalSpec(
                                    protocol = proto,
                                    address = b.optLong("address", 0L),
                                    command = b.optLong("command", 0L),
                                    extra = b.optLong("extra", 0L),
                                    prontoHex = b.optString("prontoHex", ""),
                                    rawFrequencyHz = b.optInt("rawFrequencyHz", 38000),
                                    rawPatternUs = rawArr,
                                    repeatCount = b.optInt("repeatCount", 1)
                                )
                            )
                        )
                    }
                }
            }

            SavedRemote(
                id = o.getString("id"),
                displayName = o.getString("displayName"),
                roomName = o.optString("roomName", "Phòng khách"),
                category = DeviceCategory.fromId(o.optString("category", DeviceCategory.TV.id)),
                brand = o.optString("brand", ""),
                profileId = o.optString("profileId", ""),
                isPinned = o.optBoolean("isPinned", false),
                acState = acState,
                customButtons = customButtons,
                lastUsedEpochMs = o.optLong("lastUsedEpochMs", System.currentTimeMillis())
            )
        } catch (_: Throwable) {
            null
        }
    }
}
