package com.xiaomi.vietremote.ir

import com.xiaomi.vietremote.model.AcFanSpeed
import com.xiaomi.vietremote.model.AcMode
import com.xiaomi.vietremote.model.AcProtocolFamily
import com.xiaomi.vietremote.model.AcState
import com.xiaomi.vietremote.model.EncodedIrFrame

/**
 * Stateful Air Conditioner IR Protocol Engine.
 *
 * Unlike TV remotes that send a single button code, real Air Conditioners expect the
 * ENTIRE operating state (power, mode, temperature, fan, swing, turbo, sleep, eco, LED)
 * plus a mathematically exact protocol-specific checksum on every button press.
 *
 * Protocols ported from verified IRremoteESP8266 timing & framing specifications:
 * Daikin (280-bit & 152-bit), Panasonic (27-byte), Coolix (24-bit), Midea (48-bit),
 * Gree (64-bit), LG (28-bit V1 & V2), Samsung (112-bit), Mitsubishi Electric (144-bit),
 * Toshiba (72-bit), Sharp (104-bit), TCL/Electrolux (112-bit), Haier/Aqua (104-bit),
 * Fujitsu/General (128-bit).
 */
object AcProtocolEncoder {

    fun encode(protocol: AcProtocolFamily, state: AcState, isPowerCommand: Boolean = false): EncodedIrFrame {
        val clampedTemp = state.temperatureC.coerceIn(protocol.minTemp, protocol.maxTemp)
        val safeState = state.copy(temperatureC = clampedTemp)
        return when (protocol) {
            AcProtocolFamily.DAIKIN_280 -> encodeDaikin280(safeState)
            AcProtocolFamily.DAIKIN_152 -> encodeDaikin152(safeState)
            AcProtocolFamily.PANASONIC_27 -> encodePanasonic27(safeState)
            AcProtocolFamily.COOLIX_24 -> encodeCoolix24(safeState)
            AcProtocolFamily.MIDEA_48 -> encodeMidea48(safeState)
            AcProtocolFamily.GREE_64 -> encodeGree64(safeState)
            AcProtocolFamily.LG_28_V2 -> encodeLg28(safeState, isV2 = true, isPowerOnTransition = isPowerCommand && safeState.power)
            AcProtocolFamily.LG_28_V1 -> encodeLg28(safeState, isV2 = false, isPowerOnTransition = isPowerCommand && safeState.power)
            AcProtocolFamily.SAMSUNG_112 -> encodeSamsung112(safeState)
            AcProtocolFamily.MITSUBISHI_HEAVY_152 -> encodeMitsubishiHeavy152(safeState)
            AcProtocolFamily.MITSUBISHI_HEAVY_88 -> encodeMitsubishiHeavy88(safeState)
            AcProtocolFamily.MITSUBISHI_144 -> encodeMitsubishi144(safeState)
            AcProtocolFamily.MITSUBISHI_112 -> encodeMitsubishi112(safeState)
            AcProtocolFamily.TOSHIBA_72 -> encodeToshiba72(safeState)
            AcProtocolFamily.SHARP_104 -> encodeSharp104(safeState)
            AcProtocolFamily.TCL_112 -> encodeTcl112(safeState)
            AcProtocolFamily.HAIER_104 -> encodeHaier104(safeState)
            AcProtocolFamily.FUJITSU_128 -> encodeFujitsu128(safeState)
        }
    }

    // -------------------------------------------------------------------------
    // 1. DAIKIN 280-bit (35 bytes: 8 + 8 + 19) @ 38 kHz — ARC433 / ARC452 / ARC470
    // -------------------------------------------------------------------------
    fun encodeDaikin280(state: AcState): EncodedIrFrame {
        val frame1 = intArrayOf(0x11, 0xDA, 0x27, 0x00, 0xC5, 0x00, 0x00, 0xD7)
        val frame2 = intArrayOf(0x11, 0xDA, 0x27, 0x00, 0x42, 0x00, 0x00, 0x54)

        val frame3 = IntArray(19)
        frame3[0] = 0x11
        frame3[1] = 0xDA
        frame3[2] = 0x27
        frame3[3] = 0x00
        frame3[4] = 0x00

        val modeVal = when (state.mode) {
            AcMode.AUTO -> 0
            AcMode.DRY -> 2
            AcMode.COOL -> 3
            AcMode.HEAT -> 4
            AcMode.FAN -> 6
        }
        val powerBit = if (state.power) 1 else 0
        val offTimerBit = if (state.timerHours > 0) 0x04 else 0x00
        frame3[5] = ((modeVal and 0x07) shl 4) or 0x08 or offTimerBit or powerBit

        // Temperature = tempC * 2 (Daikin uses 0xC0 in Fan/Dry on some models, 25C safe fallback)
        frame3[6] = when (state.mode) {
            AcMode.FAN -> 0x32
            else -> (state.temperatureC.coerceIn(18, 32) * 2) and 0xFF
        }
        frame3[7] = 0x00

        val fanNib = when (state.fanSpeed) {
            AcFanSpeed.AUTO -> 0xA
            AcFanSpeed.QUIET -> 0xB
            AcFanSpeed.LOW -> 0x3
            AcFanSpeed.MEDIUM -> 0x5
            AcFanSpeed.HIGH -> 0x7
        }
        val swingVNib = if (state.swingVertical) 0xF else 0x0
        frame3[8] = (fanNib shl 4) or swingVNib
        frame3[9] = if (state.swingHorizontal) 0x0F else 0x00

        // Timer bytes (10..12)
        if (state.timerHours > 0) {
            val mins = state.timerHours * 60
            frame3[10] = 0x00
            frame3[11] = ((mins and 0x0F) shl 4) or 0x06
            frame3[12] = (mins ushr 4) and 0xFF
        } else {
            frame3[10] = 0x00
            frame3[11] = 0x06
            frame3[12] = 0x60
        }

        frame3[13] = (if (state.turbo) 0x01 else 0x00) or (if (state.fanSpeed == AcFanSpeed.QUIET || state.sleep) 0x20 else 0x00)
        frame3[14] = 0x00
        frame3[15] = 0xC1
        frame3[16] = if (state.eco) 0x04 else 0x00
        frame3[17] = 0x00
        frame3[18] = sumBytes(frame3, 0, 18)

        val out = ArrayList<Int>(640)
        // Wakeup preamble (5 zero bits + mark + 25ms gap)
        repeat(5) {
            out.add(428)
            out.add(428)
        }
        out.add(428)
        out.add(25000)

        emitPdmSectionLsb(out, frame1, hdrMark = 3650, hdrSpace = 1623, bitMark = 428, oneSpace = 1280, zeroSpace = 428)
        out.add(29000)
        emitPdmSectionLsb(out, frame2, hdrMark = 3650, hdrSpace = 1623, bitMark = 428, oneSpace = 1280, zeroSpace = 428)
        out.add(29000)
        emitPdmSectionLsb(out, frame3, hdrMark = 3650, hdrSpace = 1623, bitMark = 428, oneSpace = 1280, zeroSpace = 428)

        return EncodedIrFrame(
            38000,
            out.toIntArray(),
            "Daikin280 ${stateSummary(state)} chk=0x${frame3[18].toHex2()}"
        )
    }

    // -------------------------------------------------------------------------
    // 2. DAIKIN 152-bit (19 bytes) @ 38 kHz — ARC480 series
    // -------------------------------------------------------------------------
    fun encodeDaikin152(state: AcState): EncodedIrFrame {
        val bytes = IntArray(19)
        bytes[0] = 0x11
        bytes[1] = 0xDA
        bytes[2] = 0x27
        bytes[3] = 0x00
        bytes[4] = 0x00
        val modeVal = when (state.mode) {
            AcMode.AUTO -> 0
            AcMode.DRY -> 2
            AcMode.COOL -> 3
            AcMode.HEAT -> 4
            AcMode.FAN -> 6
        }
        bytes[5] = ((modeVal and 0x07) shl 4) or 0x08 or (if (state.power) 1 else 0)
        bytes[6] = (state.temperatureC.coerceIn(18, 32) * 2) and 0xFF
        bytes[7] = 0x00
        val fanNib = when (state.fanSpeed) {
            AcFanSpeed.AUTO -> 0xA
            AcFanSpeed.QUIET -> 0xB
            AcFanSpeed.LOW -> 0x3
            AcFanSpeed.MEDIUM -> 0x5
            AcFanSpeed.HIGH -> 0x7
        }
        bytes[8] = (fanNib shl 4) or (if (state.swingVertical) 0xF else 0x0)
        bytes[9] = if (state.swingHorizontal) 0x0F else 0x00
        bytes[13] = if (state.turbo) 0x01 else 0x00
        bytes[16] = if (state.eco) 0x04 else 0x00
        bytes[18] = sumBytes(bytes, 0, 18)

        val out = ArrayList<Int>(360)
        repeat(5) {
            out.add(400)
            out.add(400)
        }
        out.add(400)
        out.add(25180)
        emitPdmSectionLsb(out, bytes, hdrMark = 3492, hdrSpace = 1718, bitMark = 433, oneSpace = 1529, zeroSpace = 433)
        return EncodedIrFrame(38000, out.toIntArray(), "Daikin152 ${stateSummary(state)} chk=0x${bytes[18].toHex2()}")
    }

    // -------------------------------------------------------------------------
    // 3. PANASONIC AC 27-byte (8 + 19 bytes) @ 36.7 kHz — DKE / NKE / JKE / RKR
    // -------------------------------------------------------------------------
    fun encodePanasonic27(state: AcState): EncodedIrFrame {
        val frame1 = intArrayOf(0x02, 0x20, 0xE0, 0x04, 0x00, 0x00, 0x00, 0x06)
        val frame2 = IntArray(19)
        frame2[0] = 0x02
        frame2[1] = 0x20
        frame2[2] = 0xE0
        frame2[3] = 0x04
        frame2[4] = 0x00

        val modeNib = when (state.mode) {
            AcMode.AUTO -> 0x0
            AcMode.DRY -> 0x2
            AcMode.COOL -> 0x3
            AcMode.HEAT -> 0x4
            AcMode.FAN -> 0x6
        }
        // Byte 13 (frame2[5]): high nibble = mode, bit 3 = 1 (0x08), bit 0 = power
        frame2[5] = (modeNib shl 4) or 0x08 or (if (state.power) 0x01 else 0x00)
        // Byte 14 (frame2[6]): tempC << 1 (16..30C -> 0x20..0x3C)
        frame2[6] = ((state.temperatureC.coerceIn(16, 30) and 0x1F) shl 1)
        frame2[7] = 0x80

        val fanNib = when (state.fanSpeed) {
            AcFanSpeed.AUTO -> 0xA
            AcFanSpeed.QUIET -> 0x3
            AcFanSpeed.LOW -> 0x4
            AcFanSpeed.MEDIUM -> 0x5
            AcFanSpeed.HIGH -> 0x7
        }
        val swingVNib = if (state.swingVertical) 0xF else 0x3
        frame2[8] = (fanNib shl 4) or swingVNib
        frame2[9] = if (state.swingHorizontal) 0x0D else 0x06
        frame2[10] = 0x00
        frame2[11] = 0x0E
        frame2[12] = 0xE0
        frame2[13] = when {
            state.turbo -> 0x01
            state.fanSpeed == AcFanSpeed.QUIET || state.sleep -> 0x20
            else -> 0x00
        }
        frame2[14] = 0x00
        frame2[15] = if (state.eco) 0x81 else 0x80
        frame2[16] = 0x00
        frame2[17] = 0x06
        // Checksum: sum(frame2[0..17]) & 0xFF (mathematically identical to sum(all 26 bytes, init=0xF4))
        frame2[18] = sumBytes(frame2, 0, 18)

        val out = ArrayList<Int>(480)
        emitPdmSectionLsb(out, frame1, hdrMark = 3456, hdrSpace = 1728, bitMark = 432, oneSpace = 1296, zeroSpace = 432)
        out.add(10000)
        emitPdmSectionLsb(out, frame2, hdrMark = 3456, hdrSpace = 1728, bitMark = 432, oneSpace = 1296, zeroSpace = 432)
        return EncodedIrFrame(36700, out.toIntArray(), "Panasonic27 ${stateSummary(state)} chk=0x${frame2[18].toHex2()}")
    }

    // -------------------------------------------------------------------------
    // 4. COOLIX 24-bit (sent as 6 bytes with inverted pairs, 2x) @ 38 kHz
    //    Covers Midea, Casper, Comfee, Funiki, Aqua, Nagakawa, Beko, Carrier OEM
    // -------------------------------------------------------------------------
    private val coolixTempMap = intArrayOf(
        0x0, // 17°C
        0x1, // 18°C
        0x3, // 19°C
        0x2, // 20°C
        0x6, // 21°C
        0x7, // 22°C
        0x5, // 23°C
        0x4, // 24°C
        0xC, // 25°C
        0xD, // 26°C
        0x9, // 27°C
        0x8, // 28°C
        0xA, // 29°C
        0xB  // 30°C
    )

    fun encodeCoolix24(state: AcState): EncodedIrFrame {
        val code24: Int = if (!state.power) {
            0xB27BE0
        } else {
            val isFanMode = state.mode == AcMode.FAN
            val modeBits = when (state.mode) {
                AcMode.COOL -> 0b00
                AcMode.DRY, AcMode.FAN -> 0b01
                AcMode.AUTO -> 0b10
                AcMode.HEAT -> 0b11
            }
            val tempNib = if (isFanMode) {
                0xE
            } else {
                coolixTempMap[(state.temperatureC.coerceIn(17, 30) - 17)]
            }
            val fanBits = if (state.mode == AcMode.AUTO || state.mode == AcMode.DRY) {
                0b000
            } else {
                when (state.fanSpeed) {
                    AcFanSpeed.AUTO -> 0b101
                    AcFanSpeed.QUIET, AcFanSpeed.LOW -> 0b100
                    AcFanSpeed.MEDIUM -> 0b010
                    AcFanSpeed.HIGH -> 0b001
                }
            }
            val b0 = 0xB2
            val b1 = ((fanBits and 0x07) shl 5) or 0x1F
            val b2 = ((tempNib and 0x0F) shl 4) or ((modeBits and 0x03) shl 2)
            (b0 shl 16) or (b1 shl 8) or b2
        }

        val b0 = (code24 ushr 16) and 0xFF
        val b1 = (code24 ushr 8) and 0xFF
        val b2 = code24 and 0xFF
        val wireBytes = intArrayOf(b0, b0.inv() and 0xFF, b1, b1.inv() and 0xFF, b2, b2.inv() and 0xFF)

        val out = ArrayList<Int>(210)
        // Coolix transmits the 48-bit inverted-pair frame twice with 5244us gap
        repeat(2) { idx ->
            if (idx > 0) out.add(5244)
            emitPdmSectionMsb(out, wireBytes, hdrMark = 4692, hdrSpace = 4416, bitMark = 552, oneSpace = 1656, zeroSpace = 552)
        }
        return EncodedIrFrame(
            38000,
            out.toIntArray(),
            "Coolix24 0x${code24.toString(16).uppercase().padStart(6, '0')} ${stateSummary(state)}"
        )
    }

    // -------------------------------------------------------------------------
    // 5. MIDEA 48-bit (6 bytes + 6 inverted bytes) @ 38 kHz — RG56/RG57/Casper
    // -------------------------------------------------------------------------
    fun encodeMidea48(state: AcState): EncodedIrFrame {
        val bytes = IntArray(6)
        bytes[0] = 0xA1 // Standard state frame header
        val modeBits = when (state.mode) {
            AcMode.COOL -> 0
            AcMode.DRY -> 1
            AcMode.AUTO -> 2
            AcMode.HEAT -> 3
            AcMode.FAN -> 4
        }
        val powerBit = if (state.power) 1 else 0
        val fanBits = when (state.fanSpeed) {
            AcFanSpeed.AUTO -> 0
            AcFanSpeed.QUIET, AcFanSpeed.LOW -> 1
            AcFanSpeed.MEDIUM -> 2
            AcFanSpeed.HIGH -> 3
        }
        val tempVal = (state.temperatureC.coerceIn(17, 30) - 17) and 0x1F
        bytes[1] = (powerBit shl 7) or ((if (state.sleep) 1 else 0) shl 6) or (fanBits shl 3) or (modeBits and 0x07)
        bytes[2] = tempVal
        bytes[3] = 0xFF
        bytes[4] = if (state.swingVertical) 0x7F else 0xFF
        // Checksum: 8-bit sum of bit-reversed bytes 0..4 inverted
        var sum = 0
        for (i in 0 until 5) sum = (sum + reverseByte(bytes[i])) and 0xFF
        bytes[5] = reverseByte((256 - sum) and 0xFF)

        val inverted = IntArray(6) { bytes[it].inv() and 0xFF }
        val out = ArrayList<Int>(210)
        emitPdmSectionMsb(out, bytes, hdrMark = 4500, hdrSpace = 4500, bitMark = 560, oneSpace = 1690, zeroSpace = 560)
        out.add(5200)
        emitPdmSectionMsb(out, inverted, hdrMark = 4500, hdrSpace = 4500, bitMark = 560, oneSpace = 1690, zeroSpace = 560)
        return EncodedIrFrame(38000, out.toIntArray(), "Midea48 ${stateSummary(state)} chk=0x${bytes[5].toHex2()}")
    }

    // -------------------------------------------------------------------------
    // 6. GREE 64-bit (4 bytes + 3 footer bits + 20ms gap + 4 bytes) @ 38 kHz
    //    Used by Gree, Tosot, OEM Casper/Funiki/Electrolux/Sumikura
    // -------------------------------------------------------------------------
    fun encodeGree64(state: AcState): EncodedIrFrame {
        val b = IntArray(8)
        val modeBits = when (state.mode) {
            AcMode.AUTO -> 0
            AcMode.COOL -> 1
            AcMode.DRY -> 2
            AcMode.FAN -> 3
            AcMode.HEAT -> 4
        }
        val powerBit = if (state.power) 1 else 0
        val fanBits = when (state.fanSpeed) {
            AcFanSpeed.AUTO -> 0
            AcFanSpeed.QUIET, AcFanSpeed.LOW -> 1
            AcFanSpeed.MEDIUM -> 2
            AcFanSpeed.HIGH -> 3
        }
        val swingAutoBit = if (state.swingVertical) 1 else 0
        val sleepBit = if (state.sleep) 1 else 0

        b[0] = (modeBits and 0x07) or
            (powerBit shl 3) or
            ((fanBits and 0x03) shl 4) or
            (swingAutoBit shl 6) or
            (sleepBit shl 7)

        val tempNib = (state.temperatureC.coerceIn(16, 30) - 16) and 0x0F
        val timerEn = if (state.timerHours > 0) 0x80 else 0x00
        val timerTens = ((state.timerHours / 10) and 0x03) shl 5
        b[1] = tempNib or timerTens or timerEn

        val timerOnes = (state.timerHours % 10) and 0x0F
        val turboBit = if (state.turbo) 0x10 else 0x00
        val lightBit = if (state.ledDisplay) 0x20 else 0x00
        b[2] = timerOnes or turboBit or lightBit

        // Fixed Gree control nibble = 0x50
        b[3] = 0x50
        b[4] = (if (state.swingVertical) 0x01 else 0x00) or (if (state.swingHorizontal) 0x10 else 0x00)
        b[5] = 0x20
        b[6] = 0x00

        // Exact IRremoteESP8266 Gree checksum formula:
        val sum = ((b[0] and 0x0F) +
            (b[1] and 0x0F) +
            (b[2] and 0x0F) +
            (b[3] and 0x0F) +
            ((b[4] ushr 4) and 0x0F) +
            ((b[5] ushr 4) and 0x0F) +
            ((b[6] ushr 4) and 0x0F) +
            (b[7] and 0x0F) + 10) and 0x0F
        b[7] = (sum shl 4)

        val out = ArrayList<Int>(160)
        // Part 1: header 9000/4500 + bytes 0..3 (LSB) + 3 fixed bits (0, 1, 0) + mark + 19980us gap
        out.add(9000)
        out.add(4500)
        for (i in 0 until 4) emitByteLsb(out, b[i], 620, 1660, 540)
        // 3 separator bits: 0, 1, 0
        out.add(620); out.add(540)
        out.add(620); out.add(1660)
        out.add(620); out.add(540)
        // Footer mark + 20ms inter-block gap
        out.add(620)
        out.add(19980)
        // Part 2: bytes 4..7 (LSB) + footer mark
        for (i in 4 until 8) emitByteLsb(out, b[i], 620, 1660, 540)
        out.add(620)

        return EncodedIrFrame(38000, out.toIntArray(), "Gree64 ${stateSummary(state)} chk=0x${b[7].toHex2()}")
    }

    // -------------------------------------------------------------------------
    // 7. LG AC 28-bit (LG2 DualCool 3200/9900 & LG1 Classic 8000/4000) @ 38 kHz
    // -------------------------------------------------------------------------
    fun encodeLg28(state: AcState, isV2: Boolean, isPowerOnTransition: Boolean): EncodedIrFrame {
        val word28: Int = if (!state.power) {
            0x88C0051
        } else {
            val modeBits = when (state.mode) {
                AcMode.COOL -> 0
                AcMode.DRY -> 1
                AcMode.FAN -> 2
                AcMode.AUTO -> 3
                AcMode.HEAT -> 4
            }
            val tempBits = (state.temperatureC.coerceIn(16, 30) - 15) and 0x0F
            val fanBits = when (state.fanSpeed) {
                AcFanSpeed.QUIET, AcFanSpeed.LOW -> 0
                AcFanSpeed.MEDIUM -> 2
                AcFanSpeed.HIGH -> 4
                AcFanSpeed.AUTO -> 5
            }
            val cmdPrefix = if (isPowerOnTransition) 0x00 else 0x08
            val upper24 = (0x88 shl 16) or (cmdPrefix shl 12) or (modeBits shl 8) or (tempBits shl 4) or fanBits
            val sumNib = (((upper24 ushr 12) and 0xF) +
                ((upper24 ushr 8) and 0xF) +
                ((upper24 ushr 4) and 0xF) +
                (upper24 and 0xF)) and 0xF
            (upper24 shl 4) or sumNib
        }

        val out = ArrayList<Int>(64)
        if (isV2) {
            out.add(3200); out.add(9900)
        } else {
            out.add(8000); out.add(4000)
        }
        val bitMark = if (isV2) 480 else 550
        for (bitPos in 27 downTo 0) {
            out.add(bitMark)
            val isOne = ((word28 ushr bitPos) and 1) == 1
            out.add(if (isOne) 1580 else 550)
        }
        out.add(bitMark)

        return EncodedIrFrame(
            38000,
            out.toIntArray(),
            "LG28${if (isV2) "-V2" else "-V1"} 0x${word28.toString(16).uppercase().padStart(7, '0')} ${stateSummary(state)}"
        )
    }

    // -------------------------------------------------------------------------
    // 8. SAMSUNG AC 112-bit (2 x 7-byte sections) @ 38 kHz
    // -------------------------------------------------------------------------
    fun encodeSamsung112(state: AcState): EncodedIrFrame {
        val s1 = intArrayOf(0x02, 0x92, 0x0F, 0x00, 0x00, 0x00, 0xF0)
        if (!state.power) {
            s1[1] = 0xB2
            s1[6] = 0xC0
        }
        applySamsungSectionChecksum(s1)

        val s2 = IntArray(7)
        s2[0] = 0x01
        s2[1] = 0xD2
        s2[2] = if (state.swingVertical) 0xAE else 0xFE
        s2[3] = 0x71
        s2[4] = ((state.temperatureC.coerceIn(16, 30) - 16) and 0x0F) shl 4
        val modeNib = when (state.mode) {
            AcMode.AUTO -> 0
            AcMode.COOL -> 1
            AcMode.DRY -> 2
            AcMode.FAN -> 3
            AcMode.HEAT -> 4
        }
        val fanCode = when {
            state.turbo -> 7
            state.fanSpeed == AcFanSpeed.AUTO -> 0
            state.fanSpeed == AcFanSpeed.QUIET || state.fanSpeed == AcFanSpeed.LOW -> 2
            state.fanSpeed == AcFanSpeed.MEDIUM -> 4
            else -> 5
        }
        s2[5] = (modeNib shl 4) or ((fanCode and 0x07) shl 1)
        s2[6] = if (state.power) 0xF0 else 0xC0
        applySamsungSectionChecksum(s2)

        val out = ArrayList<Int>(260)
        // Extended wakeup pulse
        out.add(690)
        out.add(17844)
        emitPdmSectionLsb(out, s1, hdrMark = 3000, hdrSpace = 9000, bitMark = 500, oneSpace = 1500, zeroSpace = 500)
        out.add(2900)
        emitPdmSectionLsb(out, s2, hdrMark = 3000, hdrSpace = 9000, bitMark = 500, oneSpace = 1500, zeroSpace = 500)
        return EncodedIrFrame(38000, out.toIntArray(), "Samsung112 ${stateSummary(state)} chk=0x${s2[1].toHex2()}")
    }

    private fun applySamsungSectionChecksum(section: IntArray) {
        // Samsung AC checksum counts 1-bits across section excluding checksum nibble (byte1 hi + byte2 lo)
        var ones = 0
        for (i in section.indices) {
            val v = when (i) {
                1 -> section[i] and 0x0F
                2 -> section[i] and 0xF0
                else -> section[i] and 0xFF
            }
            ones += Integer.bitCount(v)
        }
        val checksum = (28 - ones).coerceAtLeast(0) and 0x0F
        section[1] = (section[1] and 0x0F) or (checksum shl 4)
    }

    // -------------------------------------------------------------------------
    // 9A. MITSUBISHI HEAVY INDUSTRIES 152-bit (19 bytes) @ 38 kHz
    //     SRK-ZM / SRK-ZS / SRK-YL / SRK-YYP / RLA502A700B
    //     IRremoteESP8266 exact layout: Sig {AD,51,3C,E5,1A}, OneSpace=420, ZeroSpace=1220, LSB-first
    //     Bytes 5..18 are alternating inverted byte pairs: raw[6]=~raw[5], raw[8]=~raw[7], ...
    // -------------------------------------------------------------------------
    fun encodeMitsubishiHeavy152(state: AcState): EncodedIrFrame {
        val b = IntArray(19)
        b[0] = 0xAD
        b[1] = 0x51
        b[2] = 0x3C
        b[3] = 0xE5
        b[4] = 0x1A

        val modeBits = when (state.mode) {
            AcMode.AUTO -> 0
            AcMode.COOL -> 1
            AcMode.DRY -> 2
            AcMode.FAN -> 3
            AcMode.HEAT -> 4
        }
        val powerBit = if (state.power) 1 else 0
        b[5] = (modeBits and 0x07) or (powerBit shl 3)
        b[6] = b[5].inv() and 0xFF

        val tempNib = (state.temperatureC.coerceIn(17, 31) - 17) and 0x0F
        b[7] = tempNib
        b[8] = b[7].inv() and 0xFF

        val fanNib = when {
            state.turbo -> 0x8
            state.eco -> 0x6
            state.fanSpeed == AcFanSpeed.AUTO -> 0x0
            state.fanSpeed == AcFanSpeed.QUIET || state.fanSpeed == AcFanSpeed.LOW -> 0x1
            state.fanSpeed == AcFanSpeed.MEDIUM -> 0x2
            else -> 0x3
        }
        b[9] = fanNib and 0x0F
        b[10] = b[9].inv() and 0xFF

        val swingVBits = if (state.swingVertical) 0 else 6 // 0=Auto, 6=Off
        b[11] = (swingVBits and 0x07) shl 5
        b[12] = b[11].inv() and 0xFF

        val swingHBits = if (state.swingHorizontal) 0 else 8 // 0=Auto, 8=Off
        b[13] = swingHBits and 0x0F
        b[14] = b[13].inv() and 0xFF

        val nightBit = if (state.sleep) 0x40 else 0x00
        val silentBit = if (state.fanSpeed == AcFanSpeed.QUIET) 0x80 else 0x00
        b[15] = nightBit or silentBit
        b[16] = b[15].inv() and 0xFF

        b[17] = 0x80
        b[18] = b[17].inv() and 0xFF

        val out = ArrayList<Int>(320)
        // Mitsubishi Heavy uses inverted logical space lengths in IRremoteESP8266:
        // Bit '1' = 420us space, Bit '0' = 1220us space, LSB-first!
        emitPdmSectionLsb(out, b, hdrMark = 3140, hdrSpace = 1630, bitMark = 370, oneSpace = 420, zeroSpace = 1220)
        return EncodedIrFrame(38000, out.toIntArray(), "MHI-152 ${stateSummary(state)} B5=0x${b[5].toHex2()} B7=0x${b[7].toHex2()}")
    }

    // -------------------------------------------------------------------------
    // 9B. MITSUBISHI HEAVY INDUSTRIES 88-bit (11 bytes) @ 38 kHz
    //     SRK-ZJ / SRK-ZMP / SRK-YXP / SRK-CRS / RKX502A001C
    //     IRremoteESP8266 exact layout: Sig {AD,51,3C,D9,26}, OneSpace=420, ZeroSpace=1220, LSB-first
    //     Bytes 5..10 are alternating inverted byte pairs: raw[6]=~raw[5], raw[8]=~raw[7], raw[10]=~raw[9]
    // -------------------------------------------------------------------------
    fun encodeMitsubishiHeavy88(state: AcState): EncodedIrFrame {
        val b = IntArray(11)
        b[0] = 0xAD
        b[1] = 0x51
        b[2] = 0x3C
        b[3] = 0xD9
        b[4] = 0x26

        // Byte 5: bit1=SwingV5, bits2..3=SwingH1, bit5=Clean, bits6..7=SwingH2
        val swingV5 = if (state.swingVertical) 0x02 else 0x00
        val swingH1 = if (state.swingHorizontal) 0x00 else 0x08 // 0=Auto, 2<<2=Off
        b[5] = swingV5 or swingH1
        b[6] = b[5].inv() and 0xFF

        // Byte 7: bits3..4=SwingV7 (2=Auto, 0=Off), bits5..7=Fan (0=Auto, 2=Low, 3=Med, 4=High, 6=Turbo, 7=Econo)
        val swingV7 = if (state.swingVertical) (2 shl 3) else 0x00
        val fan88 = when {
            state.turbo -> 6
            state.eco -> 7
            state.fanSpeed == AcFanSpeed.AUTO -> 0
            state.fanSpeed == AcFanSpeed.QUIET || state.fanSpeed == AcFanSpeed.LOW -> 2
            state.fanSpeed == AcFanSpeed.MEDIUM -> 3
            else -> 4
        }
        b[7] = swingV7 or ((fan88 and 0x07) shl 5)
        b[8] = b[7].inv() and 0xFF

        // Byte 9: bits0..2=Mode, bit3=Power, bits4..7=Temp (tempC - 17)
        val modeBits = when (state.mode) {
            AcMode.AUTO -> 0
            AcMode.COOL -> 1
            AcMode.DRY -> 2
            AcMode.FAN -> 3
            AcMode.HEAT -> 4
        }
        val powerBit = if (state.power) 1 else 0
        val tempNib = (state.temperatureC.coerceIn(17, 31) - 17) and 0x0F
        b[9] = (modeBits and 0x07) or (powerBit shl 3) or (tempNib shl 4)
        b[10] = b[9].inv() and 0xFF

        val out = ArrayList<Int>(190)
        emitPdmSectionLsb(out, b, hdrMark = 3140, hdrSpace = 1630, bitMark = 370, oneSpace = 420, zeroSpace = 1220)
        return EncodedIrFrame(38000, out.toIntArray(), "MHI-88 ${stateSummary(state)} B9=0x${b[9].toHex2()}")
    }

    // -------------------------------------------------------------------------
    // 9C. MITSUBISHI ELECTRIC AC 144-bit (18 bytes, sent 2x) @ 38 kHz
    // -------------------------------------------------------------------------
    fun encodeMitsubishi144(state: AcState): EncodedIrFrame {
        val b = IntArray(18)
        b[0] = 0x23
        b[1] = 0xCB
        b[2] = 0x26
        b[3] = 0x01
        b[4] = 0x00
        b[5] = if (state.power) 0x20 else 0x00
        b[6] = when (state.mode) {
            AcMode.AUTO -> 0x20
            AcMode.COOL -> 0x18
            AcMode.DRY -> 0x10
            AcMode.HEAT -> 0x08
            AcMode.FAN -> 0x38
        }
        b[7] = (state.temperatureC.coerceIn(16, 31) - 16) and 0x0F
        b[8] = if (state.mode == AcMode.COOL) 0x36 else 0x30
        val fanBits = when (state.fanSpeed) {
            AcFanSpeed.AUTO -> 0
            AcFanSpeed.QUIET -> 5
            AcFanSpeed.LOW -> 1
            AcFanSpeed.MEDIUM -> 2
            AcFanSpeed.HIGH -> 4
        }
        val vaneBits = if (state.swingVertical) (7 shl 3) else 0
        b[9] = 0x40 or vaneBits or (fanBits and 0x07)
        b[17] = sumBytes(b, 0, 17)

        val out = ArrayList<Int>(600)
        repeat(2) { idx ->
            if (idx > 0) out.add(17100)
            emitPdmSectionLsb(out, b, hdrMark = 3400, hdrSpace = 1750, bitMark = 450, oneSpace = 1300, zeroSpace = 420)
        }
        return EncodedIrFrame(38000, out.toIntArray(), "Mitsubishi144 ${stateSummary(state)} chk=0x${b[17].toHex2()}")
    }

    // -------------------------------------------------------------------------
    // 9D. MITSUBISHI ELECTRIC AC 112-bit (14 bytes) @ 38 kHz — MSY-JP / MSZ-GL
    // -------------------------------------------------------------------------
    fun encodeMitsubishi112(state: AcState): EncodedIrFrame {
        val b = IntArray(14)
        b[0] = 0x23
        b[1] = 0xCB
        b[2] = 0x26
        b[3] = 0x01
        b[4] = 0x00
        b[5] = if (state.power) 0x24 else 0x20
        b[6] = when (state.mode) {
            AcMode.HEAT -> 0x01
            AcMode.DRY -> 0x02
            AcMode.COOL -> 0x03
            AcMode.FAN -> 0x07
            AcMode.AUTO -> 0x08
        }
        b[7] = (31 - state.temperatureC.coerceIn(16, 31)) and 0x0F
        val fanBits = when (state.fanSpeed) {
            AcFanSpeed.AUTO -> 0
            AcFanSpeed.QUIET, AcFanSpeed.LOW -> 2
            AcFanSpeed.MEDIUM -> 3
            AcFanSpeed.HIGH -> 5
        }
        val swingV = if (state.swingVertical) 0x38 else 0x00
        b[8] = swingV or fanBits
        b[12] = if (state.swingHorizontal) 0x08 else 0x00
        b[13] = sumBytes(b, 0, 13)

        val out = ArrayList<Int>(240)
        emitPdmSectionLsb(out, b, hdrMark = 3450, hdrSpace = 1696, bitMark = 420, oneSpace = 1250, zeroSpace = 420)
        return EncodedIrFrame(38000, out.toIntArray(), "Mitsubishi112 ${stateSummary(state)} chk=0x${b[13].toHex2()}")
    }

    // -------------------------------------------------------------------------
    // 10. TOSHIBA AC 72-bit (9 bytes, sent 2x) @ 38 kHz
    // -------------------------------------------------------------------------
    fun encodeToshiba72(state: AcState): EncodedIrFrame {
        val b = IntArray(9)
        b[0] = 0xF2
        b[1] = 0x0D
        b[2] = 0x03
        b[3] = 0xFC
        b[4] = 0x01
        val tempNib = (state.temperatureC.coerceIn(17, 30) - 17) and 0x0F
        b[5] = (tempNib shl 4)
        val fanNib = when (state.fanSpeed) {
            AcFanSpeed.AUTO -> 0x0
            AcFanSpeed.QUIET -> 0x2
            AcFanSpeed.LOW -> 0x4
            AcFanSpeed.MEDIUM -> 0x6
            AcFanSpeed.HIGH -> 0xA
        }
        val modeNib = if (!state.power) {
            0x7
        } else {
            when (state.mode) {
                AcMode.AUTO -> 0x0
                AcMode.COOL -> 0x1
                AcMode.DRY -> 0x2
                AcMode.HEAT -> 0x3
                AcMode.FAN -> 0x4
            }
        }
        b[6] = (fanNib shl 4) or modeNib
        b[7] = 0x00
        var xorSum = 0
        for (i in 0 until 8) xorSum = xorSum xor b[i]
        b[8] = xorSum and 0xFF

        val out = ArrayList<Int>(320)
        repeat(2) { idx ->
            if (idx > 0) out.add(7400)
            emitPdmSectionMsb(out, b, hdrMark = 4400, hdrSpace = 4300, bitMark = 543, oneSpace = 1540, zeroSpace = 472)
        }
        return EncodedIrFrame(38000, out.toIntArray(), "Toshiba72 ${stateSummary(state)} chk=0x${b[8].toHex2()}")
    }

    // -------------------------------------------------------------------------
    // 11. SHARP AC 104-bit (13 bytes) @ 38 kHz
    // -------------------------------------------------------------------------
    fun encodeSharp104(state: AcState): EncodedIrFrame {
        val b = IntArray(13)
        b[0] = 0xAA
        b[1] = 0x5A
        b[2] = 0xCF
        b[3] = 0x10
        b[4] = 0xC0 or ((state.temperatureC.coerceIn(15, 30) - 15) and 0x0F)
        b[5] = if (state.power) 0x11 else 0x21
        val modeNib = when (state.mode) {
            AcMode.AUTO -> 0x0
            AcMode.HEAT -> 0x1
            AcMode.COOL -> 0x2
            AcMode.DRY -> 0x3
            AcMode.FAN -> 0x4
        }
        val fanNib = when (state.fanSpeed) {
            AcFanSpeed.AUTO -> 0x2
            AcFanSpeed.QUIET, AcFanSpeed.LOW -> 0x4
            AcFanSpeed.MEDIUM -> 0x3
            AcFanSpeed.HIGH -> 0x5
        }
        b[6] = (fanNib shl 4) or modeNib
        b[7] = 0x00
        b[8] = 0x08 or (if (state.swingVertical) 0x07 else 0x00)
        b[9] = 0x00
        b[10] = 0x00
        b[11] = 0xE0
        b[12] = 0x01
        var x = 0
        for (i in 0 until 12) x = x xor b[i]
        x = x xor (b[12] and 0x0F)
        val nibbleXor = ((x ushr 4) xor (x and 0x0F)) and 0x0F
        b[12] = (nibbleXor shl 4) or 0x01

        val out = ArrayList<Int>(220)
        emitPdmSectionLsb(out, b, hdrMark = 3800, hdrSpace = 1900, bitMark = 470, oneSpace = 1400, zeroSpace = 500)
        return EncodedIrFrame(38000, out.toIntArray(), "Sharp104 ${stateSummary(state)} chk=0x${b[12].toHex2()}")
    }

    // -------------------------------------------------------------------------
    // 12. TCL 112-bit (14 bytes) @ 38 kHz — TCL / Electrolux / Reetech / Nagakawa OEM
    // -------------------------------------------------------------------------
    fun encodeTcl112(state: AcState): EncodedIrFrame {
        val b = IntArray(14)
        b[0] = 0x23
        b[1] = 0xCB
        b[2] = 0x26
        b[3] = 0x01
        b[4] = 0x00
        b[5] = (if (state.power) 0x24 else 0x20) or (if (state.eco) 0x80 else 0x00) or (if (state.ledDisplay) 0x00 else 0x00)
        b[6] = when (state.mode) {
            AcMode.HEAT -> 0x01
            AcMode.DRY -> 0x02
            AcMode.COOL -> 0x03
            AcMode.FAN -> 0x07
            AcMode.AUTO -> 0x08
        } or (if (state.turbo) 0x40 else 0x00)
        b[7] = (31 - state.temperatureC.coerceIn(16, 31)) and 0x0F
        val fanBits = when (state.fanSpeed) {
            AcFanSpeed.AUTO -> 0
            AcFanSpeed.QUIET, AcFanSpeed.LOW -> 2
            AcFanSpeed.MEDIUM -> 3
            AcFanSpeed.HIGH -> 5
        }
        val swingV = if (state.swingVertical) 0x38 else 0x00
        b[8] = swingV or fanBits
        b[12] = if (state.swingHorizontal) 0x08 else 0x00
        b[13] = sumBytes(b, 0, 13)

        val out = ArrayList<Int>(240)
        emitPdmSectionLsb(out, b, hdrMark = 3000, hdrSpace = 1650, bitMark = 500, oneSpace = 1050, zeroSpace = 325)
        return EncodedIrFrame(38000, out.toIntArray(), "TCL112 ${stateSummary(state)} chk=0x${b[13].toHex2()}")
    }

    // -------------------------------------------------------------------------
    // 13. HAIER / AQUA AC 104-bit (13 bytes) @ 38 kHz
    // -------------------------------------------------------------------------
    fun encodeHaier104(state: AcState): EncodedIrFrame {
        val b = IntArray(13)
        b[0] = 0xA6
        val tempNib = (state.temperatureC.coerceIn(16, 30) - 16) and 0x0F
        val swingNib = if (state.swingVertical) 0x0C else 0x00
        b[1] = (tempNib shl 4) or swingNib
        b[2] = 0x00
        b[3] = 0x00
        b[4] = if (state.power) 0x40 else 0x00
        val fanNib = when (state.fanSpeed) {
            AcFanSpeed.AUTO -> 0x05
            AcFanSpeed.QUIET, AcFanSpeed.LOW -> 0x03
            AcFanSpeed.MEDIUM -> 0x02
            AcFanSpeed.HIGH -> 0x01
        }
        b[5] = fanNib shl 5
        val modeNib = when (state.mode) {
            AcMode.AUTO -> 0
            AcMode.COOL -> 1
            AcMode.DRY -> 2
            AcMode.HEAT -> 4
            AcMode.FAN -> 6
        }
        b[7] = (modeNib shl 5) or (if (state.sleep) 0x80 else 0x00)
        b[12] = sumBytes(b, 0, 12)

        val out = ArrayList<Int>(230)
        // Haier double header
        out.add(3000)
        out.add(3000)
        emitPdmSectionMsb(out, b, hdrMark = 3000, hdrSpace = 4300, bitMark = 520, oneSpace = 1650, zeroSpace = 650)
        return EncodedIrFrame(38000, out.toIntArray(), "Haier/Aqua104 ${stateSummary(state)} chk=0x${b[12].toHex2()}")
    }

    // -------------------------------------------------------------------------
    // 14. FUJITSU / GENERAL / HITACHI AC 128-bit (16 bytes) @ 38 kHz
    // -------------------------------------------------------------------------
    fun encodeFujitsu128(state: AcState): EncodedIrFrame {
        val out = ArrayList<Int>(270)
        if (!state.power) {
            // Short 7-byte Fujitsu Power OFF command
            val offBytes = intArrayOf(0x14, 0x63, 0x00, 0x10, 0x10, 0x02, 0xFD)
            emitPdmSectionLsb(out, offBytes, hdrMark = 3324, hdrSpace = 1574, bitMark = 448, oneSpace = 1182, zeroSpace = 390)
            return EncodedIrFrame(38000, out.toIntArray(), "Fujitsu OFF")
        }
        val b = IntArray(16)
        b[0] = 0x14
        b[1] = 0x63
        b[2] = 0x00
        b[3] = 0x10
        b[4] = 0x10
        b[5] = 0xFE
        b[6] = 0x09
        b[7] = 0x30
        b[8] = (((state.temperatureC.coerceIn(16, 30) - 16) and 0x0F) shl 4) or 0x01 // bit0 = Power ON
        b[9] = when (state.mode) {
            AcMode.AUTO -> 0x00
            AcMode.COOL -> 0x01
            AcMode.DRY -> 0x02
            AcMode.FAN -> 0x03
            AcMode.HEAT -> 0x04
        }
        val fanNib = when (state.fanSpeed) {
            AcFanSpeed.AUTO -> 0x0
            AcFanSpeed.HIGH -> 0x1
            AcFanSpeed.MEDIUM -> 0x2
            AcFanSpeed.LOW -> 0x3
            AcFanSpeed.QUIET -> 0x4
        }
        val swingNib = when {
            state.swingVertical && state.swingHorizontal -> 0x3
            state.swingVertical -> 0x1
            state.swingHorizontal -> 0x2
            else -> 0x0
        }
        b[10] = (swingNib shl 4) or fanNib
        b[11] = 0x00
        b[12] = 0x00
        b[13] = 0x00
        b[14] = if (state.eco) 0x20 else 0x00
        // Fujitsu checksum = (0x100 - sum(bytes[7..14])) & 0xFF
        b[15] = (256 - sumBytes(b, 7, 15)) and 0xFF

        emitPdmSectionLsb(out, b, hdrMark = 3324, hdrSpace = 1574, bitMark = 448, oneSpace = 1182, zeroSpace = 390)
        return EncodedIrFrame(38000, out.toIntArray(), "Fujitsu128 ${stateSummary(state)} chk=0x${b[15].toHex2()}")
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------
    private fun emitPdmSectionLsb(
        out: ArrayList<Int>,
        bytes: IntArray,
        hdrMark: Int,
        hdrSpace: Int,
        bitMark: Int,
        oneSpace: Int,
        zeroSpace: Int
    ) {
        out.add(hdrMark)
        out.add(hdrSpace)
        for (byte in bytes) {
            emitByteLsb(out, byte, bitMark, oneSpace, zeroSpace)
        }
        out.add(bitMark)
    }

    private fun emitPdmSectionMsb(
        out: ArrayList<Int>,
        bytes: IntArray,
        hdrMark: Int,
        hdrSpace: Int,
        bitMark: Int,
        oneSpace: Int,
        zeroSpace: Int
    ) {
        out.add(hdrMark)
        out.add(hdrSpace)
        for (byte in bytes) {
            for (bit in 7 downTo 0) {
                out.add(bitMark)
                out.add(if (((byte ushr bit) and 1) == 1) oneSpace else zeroSpace)
            }
        }
        out.add(bitMark)
    }

    private fun emitByteLsb(
        out: ArrayList<Int>,
        byte: Int,
        bitMark: Int,
        oneSpace: Int,
        zeroSpace: Int
    ) {
        for (bit in 0 until 8) {
            out.add(bitMark)
            out.add(if (((byte ushr bit) and 1) == 1) oneSpace else zeroSpace)
        }
    }

    private fun sumBytes(bytes: IntArray, fromInclusive: Int, toExclusive: Int): Int {
        var sum = 0
        for (i in fromInclusive until toExclusive) {
            sum = (sum + (bytes[i] and 0xFF)) and 0xFF
        }
        return sum
    }

    private fun reverseByte(value: Int): Int {
        var v = value and 0xFF
        var r = 0
        repeat(8) {
            r = (r shl 1) or (v and 1)
            v = v ushr 1
        }
        return r
    }

    private fun stateSummary(state: AcState): String =
        if (!state.power) "TẮT" else "BẬT ${state.temperatureC}°C ${state.mode.shortNameVi} Gió:${state.fanSpeed.shortNameVi}"

    private fun Int.toHex2(): String = (this and 0xFF).toString(16).uppercase().padStart(2, '0')
}
