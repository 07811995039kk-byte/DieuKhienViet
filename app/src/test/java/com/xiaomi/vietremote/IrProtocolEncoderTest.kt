package com.xiaomi.vietremote

import com.xiaomi.vietremote.ir.IrProtocolEncoder
import com.xiaomi.vietremote.model.FlipperIrParser
import com.xiaomi.vietremote.model.IrProtocolType
import com.xiaomi.vietremote.model.IrSignalSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IrProtocolEncoderTest {

    @Test
    fun necStandardProducesExact67PulsesAt38kHz() {
        val frame = IrProtocolEncoder.encodeNec(address = 0x04, command = 0x08)
        assertEquals(38000, frame.frequencyHz)
        // Leader(2) + 32 bits(64) + stop mark(1) = 67 entries
        assertEquals(67, frame.patternUs.size)
        assertEquals(9000, frame.patternUs[0])
        assertEquals(4500, frame.patternUs[1])
        assertTrue(frame.patternUs.all { it > 0 })
    }

    @Test
    fun samsung32Uses4500LeaderAnd38kHz() {
        val frame = IrProtocolEncoder.encodeSamsung32(address = 0x07, command = 0x02)
        assertEquals(38000, frame.frequencyHz)
        assertEquals(67, frame.patternUs.size)
        assertEquals(4500, frame.patternUs[0])
        assertEquals(4500, frame.patternUs[1])
    }

    @Test
    fun sonySircRepeats3TimesAt40kHz() {
        val frame = IrProtocolEncoder.encode(
            IrSignalSpec(IrProtocolType.SONY_SIRC12, address = 0x01, command = 0x15)
        )
        assertEquals(40000, frame.frequencyHz)
        assertEquals(2400, frame.patternUs[0])
        assertTrue(frame.patternUs.size >= 75)
    }

    @Test
    fun rc5AlternatesToggleBitBetweenPresses() {
        val first = IrProtocolEncoder.encodeRc5(address = 0x00, command = 0x0C)
        val second = IrProtocolEncoder.encodeRc5(address = 0x00, command = 0x0C)
        assertEquals(36000, first.frequencyHz)
        assertFalse(first.patternUs.contentEquals(second.patternUs))
    }

    @Test
    fun prontoHexDecodesCarrierAndPulses() {
        // Sample 38kHz NEC Pronto snippet (freqDiv 0x006D ~= 38.028 kHz)
        val pronto = "0000 006D 0004 0000 0156 00AB 0016 0015 0016 0040 0016 0015"
        val frame = IrProtocolEncoder.decodeProntoHex(pronto)
        assertTrue(frame.frequencyHz in 37500..38500)
        assertEquals(8, frame.patternUs.size)
    }

    @Test
    fun flipperIrParserParsesParsedAndRawEntries() {
        val sample = """
            Filetype: IR signals file
            Version: 1
            name: Power
            type: parsed
            protocol: Samsung32
            address: 07 00 00 00
            command: 02 00 00 00
            #
            name: Shutter
            type: raw
            frequency: 32700
            duty_cycle: 0.330000
            data: 500 7330 500
        """.trimIndent()

        val buttons = FlipperIrParser.parse(sample)
        assertEquals(2, buttons.size)
        assertEquals(IrProtocolType.SAMSUNG32, buttons[0].signal.protocol)
        assertEquals(0x07L, buttons[0].signal.address)
        assertEquals(0x02L, buttons[0].signal.command)
        assertEquals(IrProtocolType.RAW, buttons[1].signal.protocol)
        assertEquals(32700, buttons[1].signal.rawFrequencyHz)
    }
}
