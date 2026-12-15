package com.xiaomi.vietremote.ir

import com.xiaomi.vietremote.model.EncodedIrFrame
import com.xiaomi.vietremote.model.IrProtocolType
import com.xiaomi.vietremote.model.IrSignalSpec
import kotlin.math.roundToInt

/**
 * Real-world precision IR protocol encoder producing carrier frequency (Hz) and
 * alternating mark/space microsecond arrays directly compatible with Android
 * ConsumerIrManager.transmit(carrierFrequency, pattern).
 *
 * Implements:
 * - NEC (32-bit standard & extended 16-bit address)
 * - Samsung32 (Samsung TV / Soundbar / Monitor)
 * - Sony SIRC (12-bit, 15-bit, 20-bit with mandatory 3x burst @ 40 kHz)
 * - Philips RC5 (36 kHz Manchester bi-phase with alternating toggle bit)
 * - Philips RC6 Mode 0 (36 kHz Manchester bi-phase with double-width trailer bit)
 * - Panasonic / Kaseikyo (37 kHz 48-bit)
 * - Sharp TV (38 kHz 15-bit normal + inverted twin frame)
 * - JVC (38 kHz 16-bit)
 * - Pronto Hex universal decoder
 * - Raw microsecond passthrough
 */
object IrProtocolEncoder {

    @Volatile
    private var rcToggleBit: Int = 0

    fun encode(spec: IrSignalSpec): EncodedIrFrame {
        return when (spec.protocol) {
            IrProtocolType.NEC -> encodeNec(
                address = (spec.address and 0xFF).toInt(),
                command = (spec.command and 0xFF).toInt(),
                extended = false,
                repeats = spec.repeatCount
            )
            IrProtocolType.NEC_EXT -> encodeNec(
                address = (spec.address and 0xFFFF).toInt(),
                command = (spec.command and 0xFFFF).toInt(),
                extended = true,
                repeats = spec.repeatCount
            )
            IrProtocolType.SAMSUNG32 -> encodeSamsung32(
                address = (spec.address and 0xFF).toInt(),
                command = (spec.command and 0xFF).toInt(),
                repeats = spec.repeatCount
            )
            IrProtocolType.SONY_SIRC12 -> encodeSonySirc(
                address = (spec.address and 0x1F).toInt(),
                command = (spec.command and 0x7F).toInt(),
                totalBits = 12,
                repeats = maxOf(spec.repeatCount, 3)
            )
            IrProtocolType.SONY_SIRC15 -> encodeSonySirc(
                address = (spec.address and 0xFF).toInt(),
                command = (spec.command and 0x7F).toInt(),
                totalBits = 15,
                repeats = maxOf(spec.repeatCount, 3)
            )
            IrProtocolType.SONY_SIRC20 -> encodeSonySirc(
                address = (spec.address and 0x1FFF).toInt(),
                command = (spec.command and 0x7F).toInt(),
                totalBits = 20,
                repeats = maxOf(spec.repeatCount, 3)
            )
            IrProtocolType.RC5 -> encodeRc5(
                address = (spec.address and 0x1F).toInt(),
                command = (spec.command and 0x7F).toInt()
            )
            IrProtocolType.RC6 -> encodeRc6(
                address = (spec.address and 0xFF).toInt(),
                command = (spec.command and 0xFF).toInt()
            )
            IrProtocolType.KASEIKYO -> encodeKaseikyo(
                vendorId = if (spec.extra != 0L) (spec.extra and 0xFFFF).toInt() else 0x0220,
                address = spec.address,
                command = spec.command
            )
            IrProtocolType.SHARP -> encodeSharp(
                address = (spec.address and 0x1F).toInt(),
                command = (spec.command and 0xFF).toInt()
            )
            IrProtocolType.JVC -> encodeJvc(
                address = (spec.address and 0xFF).toInt(),
                command = (spec.command and 0xFF).toInt()
            )
            IrProtocolType.PRONTO_HEX -> decodeProntoHex(spec.prontoHex)
            IrProtocolType.RAW -> EncodedIrFrame(
                frequencyHz = spec.rawFrequencyHz.coerceIn(20000, 60000),
                patternUs = ensureValidPattern(spec.rawPatternUs),
                summary = "RAW ${spec.rawFrequencyHz / 1000}kHz (${spec.rawPatternUs.size} xung)"
            )
        }
    }

    /**
     * NEC 32-bit Pulse Distance Modulation @ 38 kHz.
     * Standard NEC: [addr, ~addr, cmd, ~cmd] LSB first.
     * Extended NEC: [addrLo, addrHi, cmd, ~cmd] (or explicit 16-bit cmd if high byte nonzero).
     */
    fun encodeNec(
        address: Int,
        command: Int,
        extended: Boolean = false,
        repeats: Int = 1
    ): EncodedIrFrame {
        val bytes = if (!extended) {
            intArrayOf(
                address and 0xFF,
                address.inv() and 0xFF,
                command and 0xFF,
                command.inv() and 0xFF
            )
        } else {
            val cmdHi = (command ushr 8) and 0xFF
            intArrayOf(
                address and 0xFF,
                (address ushr 8) and 0xFF,
                command and 0xFF,
                if (cmdHi != 0) cmdHi else (command.inv() and 0xFF)
            )
        }

        val out = ArrayList<Int>(72)
        // Leader
        out.add(9000)
        out.add(4500)
        // 32 bits LSB-first per byte
        for (b in bytes) {
            for (bit in 0 until 8) {
                out.add(562)
                val isOne = ((b ushr bit) and 1) == 1
                out.add(if (isOne) 1688 else 562)
            }
        }
        // Stop mark
        out.add(562)

        if (repeats > 1) {
            val frameDuration = out.sum()
            val gap = (108000 - frameDuration).coerceAtLeast(25000)
            repeat(repeats - 1) {
                out.add(gap)
                out.add(9000)
                out.add(2250)
                out.add(562)
            }
        }

        val label = if (extended) {
            "NEC-Ext Addr=0x${address.toString(16).uppercase().padStart(4, '0')} Cmd=0x${(command and 0xFF).toString(16).uppercase().padStart(2, '0')}"
        } else {
            "NEC Addr=0x${(address and 0xFF).toString(16).uppercase().padStart(2, '0')} Cmd=0x${(command and 0xFF).toString(16).uppercase().padStart(2, '0')}"
        }
        return EncodedIrFrame(38000, out.toIntArray(), label)
    }

    /**
     * Samsung32 protocol @ 38 kHz.
     * Leader: 4500us mark, 4500us space.
     * Payload: [addr, addr, cmd, ~cmd] LSB first per byte.
     */
    fun encodeSamsung32(address: Int, command: Int, repeats: Int = 1): EncodedIrFrame {
        val bytes = intArrayOf(
            address and 0xFF,
            address and 0xFF,
            command and 0xFF,
            command.inv() and 0xFF
        )
        val out = ArrayList<Int>(70 * repeats)
        repeat(repeats.coerceIn(1, 3)) { idx ->
            if (idx > 0) out.add(46000)
            out.add(4500)
            out.add(4500)
            for (b in bytes) {
                for (bit in 0 until 8) {
                    out.add(560)
                    out.add(if (((b ushr bit) and 1) == 1) 1690 else 560)
                }
            }
            out.add(560)
        }
        return EncodedIrFrame(
            38000,
            out.toIntArray(),
            "Samsung32 Addr=0x${address.toString(16).uppercase().padStart(2, '0')} Cmd=0x${command.toString(16).uppercase().padStart(2, '0')}"
        )
    }

    /**
     * Sony SIRC (12/15/20-bit) Pulse Width Modulation @ 40 kHz.
     * Sony hardware requires 3 consecutive frames spaced to a 45 ms period.
     * Bit order: 7-bit Command LSB-first, then 5/8/13-bit Address LSB-first.
     */
    fun encodeSonySirc(
        address: Int,
        command: Int,
        totalBits: Int = 12,
        repeats: Int = 3
    ): EncodedIrFrame {
        val addrBits = when (totalBits) {
            15 -> 8
            20 -> 13
            else -> 5
        }
        val out = ArrayList<Int>((totalBits * 2 + 4) * repeats)
        repeat(repeats.coerceIn(1, 5)) { rep ->
            val frameStart = out.size
            out.add(2400)
            out.add(600)
            for (i in 0 until 7) {
                val isOne = ((command ushr i) and 1) == 1
                out.add(if (isOne) 1200 else 600)
                out.add(600)
            }
            for (i in 0 until addrBits) {
                val isOne = ((address ushr i) and 1) == 1
                out.add(if (isOne) 1200 else 600)
                out.add(600)
            }
            // Replace trailing space with inter-frame gap on non-last frame, or drop trailing space on last
            if (rep < repeats - 1) {
                var duration = 0
                for (k in frameStart until out.size - 1) duration += out[k]
                out[out.lastIndex] = (45000 - duration).coerceAtLeast(15000)
            } else {
                // Keep valid odd-length mark-terminated or even-length with final space;
                // ConsumerIrManager accepts odd (ends on mark) or even. Let's end cleanly on mark.
                out.removeAt(out.lastIndex)
            }
        }
        return EncodedIrFrame(
            40000,
            out.toIntArray(),
            "Sony SIRC-$totalBits Addr=0x${address.toString(16).uppercase()} Cmd=0x${command.toString(16).uppercase()}"
        )
    }

    /**
     * Philips RC5 @ 36 kHz Manchester Bi-Phase encoding.
     * 14 bits: S1(1), S2(1 for cmd 0..63, 0 for extended cmd 64..127), Toggle, 5-bit Addr, 6-bit Cmd (MSB-first).
     * Bit 1 = Space 889us + Mark 889us; Bit 0 = Mark 889us + Space 889us.
     * Consecutive same-level half-bits merge into 1778us durations!
     */
    fun encodeRc5(address: Int, command: Int): EncodedIrFrame {
        val toggle = rcToggleBit
        rcToggleBit = rcToggleBit xor 1

        val s1 = 1
        val s2 = if ((command and 0x40) != 0) 0 else 1 // RC5X extension bit
        val frameBits = (s1 shl 13) or
            (s2 shl 12) or
            ((toggle and 1) shl 11) or
            ((address and 0x1F) shl 6) or
            (command and 0x3F)

        val unit = 889
        val out = ArrayList<Int>(32)
        // Build level sequence (true = mark, false = space)
        val levels = ArrayList<Boolean>(28)
        for (bitPos in 13 downTo 0) {
            val bit = (frameBits ushr bitPos) and 1
            if (bit == 1) {
                levels.add(false)
                levels.add(true)
            } else {
                levels.add(true)
                levels.add(false)
            }
        }
        // Leading space of S1=1 is dropped because transmission starts on the first Mark!
        val firstMarkIdx = levels.indexOfFirst { it }
        var i = firstMarkIdx
        while (i < levels.size) {
            val current = levels[i]
            var count = 0
            while (i < levels.size && levels[i] == current) {
                count++
                i++
            }
            out.add(count * unit)
        }
        return EncodedIrFrame(
            36000,
            out.toIntArray(),
            "RC5 Addr=0x${address.toString(16).uppercase()} Cmd=0x${command.toString(16).uppercase()} T=$toggle"
        )
    }

    /**
     * Philips RC6 Mode 0 @ 36 kHz Manchester Bi-Phase encoding.
     * Leader: 2666us mark, 889us space.
     * Start bit (1), Mode (000), Double-width Trailer/Toggle bit, 8-bit Addr, 8-bit Cmd (MSB-first).
     * In RC6: logical 1 = Mark + Space, logical 0 = Space + Mark.
     */
    fun encodeRc6(address: Int, command: Int): EncodedIrFrame {
        val toggle = rcToggleBit
        rcToggleBit = rcToggleBit xor 1
        val unit = 444

        val segments = ArrayList<Pair<Boolean, Int>>(64)
        // Leader: 6T mark, 2T space
        segments.add(true to 6 * unit)
        segments.add(false to 2 * unit)

        fun appendRc6Bit(bit: Int, widthMultiplier: Int = 1) {
            val d = unit * widthMultiplier
            if (bit == 1) {
                segments.add(true to d)
                segments.add(false to d)
            } else {
                segments.add(false to d)
                segments.add(true to d)
            }
        }

        // Start bit = 1
        appendRc6Bit(1)
        // Mode = 000
        appendRc6Bit(0)
        appendRc6Bit(0)
        appendRc6Bit(0)
        // Trailer bit (double width = 2T per half)
        appendRc6Bit(toggle, widthMultiplier = 2)
        // 8-bit Address MSB-first
        for (b in 7 downTo 0) appendRc6Bit((address ushr b) and 1)
        // 8-bit Command MSB-first
        for (b in 7 downTo 0) appendRc6Bit((command ushr b) and 1)

        // Merge consecutive equal-level segments
        val out = ArrayList<Int>(48)
        var lastLevel: Boolean? = null
        for ((level, dur) in segments) {
            if (lastLevel == level && out.isNotEmpty()) {
                out[out.lastIndex] = out[out.lastIndex] + dur
            } else {
                out.add(dur)
                lastLevel = level
            }
        }
        return EncodedIrFrame(
            36000,
            out.toIntArray(),
            "RC6 Addr=0x${address.toString(16).uppercase()} Cmd=0x${command.toString(16).uppercase()} T=$toggle"
        )
    }

    /**
     * Panasonic / Kaseikyo 48-bit protocol @ 37 kHz.
     * Standard Panasonic TV layout:
     * Byte 0: 0x02, Byte 1: 0x20, Byte 2: device (0x80 for TV), Byte 3: subdevice (0x00),
     * Byte 4: function, Byte 5: byte2 ^ byte3 ^ byte4 (XOR checksum).
     * LSB-first per byte.
     */
    fun encodeKaseikyo(vendorId: Int = 0x0220, address: Long, command: Long): EncodedIrFrame {
        val b0 = (vendorId ushr 8) and 0xFF
        val b1 = vendorId and 0xFF
        val b2 = (address and 0xFF).toInt()
        val b3 = ((address ushr 8) and 0xFF).toInt()
        val b4 = (command and 0xFF).toInt()
        val b5 = (b2 xor b3 xor b4) and 0xFF

        val bytes = intArrayOf(b0, b1, b2, b3, b4, b5)
        val out = ArrayList<Int>(100)
        out.add(3500)
        out.add(1750)
        for (b in bytes) {
            for (bit in 0 until 8) {
                out.add(435)
                out.add(if (((b ushr bit) and 1) == 1) 1300 else 435)
            }
        }
        out.add(435)
        return EncodedIrFrame(
            36700,
            out.toIntArray(),
            "Panasonic/Kaseikyo Dev=0x${b2.toString(16).uppercase()} Cmd=0x${b4.toString(16).uppercase()}"
        )
    }

    /**
     * Sharp 15-bit TV protocol @ 38 kHz.
     * Sends 5-bit addr + 8-bit cmd + 2-bit exp/chk (1,0), 40ms gap, then 5-bit addr + ~8-bit cmd + (0,1).
     */
    fun encodeSharp(address: Int, command: Int): EncodedIrFrame {
        val out = ArrayList<Int>(70)
        fun emitFrame(addr: Int, cmd: Int, expansion: Int, check: Int) {
            val bits = (addr and 0x1F) or
                ((cmd and 0xFF) shl 5) or
                ((expansion and 1) shl 13) or
                ((check and 1) shl 14)
            for (i in 0 until 15) {
                out.add(320)
                out.add(if (((bits ushr i) and 1) == 1) 1680 else 680)
            }
            out.add(320)
        }
        emitFrame(address, command, 1, 0)
        out.add(40000)
        emitFrame(address, command.inv() and 0xFF, 0, 1)
        return EncodedIrFrame(
            38000,
            out.toIntArray(),
            "Sharp Addr=0x${address.toString(16).uppercase()} Cmd=0x${command.toString(16).uppercase()}"
        )
    }

    /**
     * JVC 16-bit protocol @ 38 kHz.
     * Leader 8400/4200 + 8-bit addr + 8-bit cmd (LSB first), followed by headerless repeat.
     */
    fun encodeJvc(address: Int, command: Int): EncodedIrFrame {
        val out = ArrayList<Int>(76)
        out.add(8400)
        out.add(4200)
        fun emitPayload() {
            val payload = (address and 0xFF) or ((command and 0xFF) shl 8)
            for (i in 0 until 16) {
                out.add(526)
                out.add(if (((payload ushr i) and 1) == 1) 1574 else 526)
            }
            out.add(526)
        }
        emitPayload()
        out.add(25000)
        emitPayload()
        return EncodedIrFrame(
            38000,
            out.toIntArray(),
            "JVC Addr=0x${address.toString(16).uppercase()} Cmd=0x${command.toString(16).uppercase()}"
        )
    }

    /**
     * Decodes standard Pronto CCF Hex (`0000 <freqDiv> <oncePairs> <repeatPairs> <bursts...>`)
     * into carrier frequency (Hz) and microsecond timing pattern.
     */
    fun decodeProntoHex(prontoHex: String): EncodedIrFrame {
        val words = prontoHex
            .trim()
            .split(Regex("[\\s,;]+"))
            .filter { it.isNotEmpty() }
            .map { it.toInt(16) }

        require(words.size >= 6) { "Mã Pronto Hex quá ngắn (cần ít nhất 6 từ hex)." }
        require(words[0] == 0x0000) { "Chỉ hỗ trợ định dạng Pronto Hex thô bắt đầu bằng 0000." }

        val freqDiv = words[1]
        require(freqDiv > 0) { "Tần số sóng mang Pronto Hex không hợp lệ." }

        // Carrier frequency formula: F = 1,000,000 / (freqDiv * 0.241246)
        val carrierHz = (1_000_000.0 / (freqDiv * 0.241246)).roundToInt().coerceIn(20000, 60000)
        val cycleUs = 1_000_000.0 / carrierHz

        val oncePairs = words[2]
        val repeatPairs = words[3]
        val expectedValues = (oncePairs + repeatPairs) * 2
        val rawBursts = words.drop(4).take(if (expectedValues > 0) expectedValues else words.size - 4)
        require(rawBursts.size >= 2) { "Không tìm thấy chuỗi xung hợp lệ trong mã Pronto Hex." }

        val timings = IntArray(rawBursts.size) { idx ->
            (rawBursts[idx] * cycleUs).roundToInt().coerceAtLeast(100)
        }
        return EncodedIrFrame(
            frequencyHz = carrierHz,
            patternUs = timings,
            summary = "Pronto Hex ${carrierHz / 1000}kHz (${timings.size} xung)"
        )
    }

    private fun ensureValidPattern(pattern: IntArray): IntArray {
        val cleaned = pattern.filter { it > 0 }.toIntArray()
        require(cleaned.size >= 2) { "Chuỗi xung IR thô cần ít nhất 2 giá trị dương (micro giây)." }
        return cleaned
    }
}
