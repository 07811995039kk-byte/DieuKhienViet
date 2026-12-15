package com.xiaomi.vietremote

import com.xiaomi.vietremote.ir.AcProtocolEncoder
import com.xiaomi.vietremote.model.AcFanSpeed
import com.xiaomi.vietremote.model.AcMode
import com.xiaomi.vietremote.model.AcProtocolFamily
import com.xiaomi.vietremote.model.AcState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AcProtocolEncoderTest {

    @Test
    fun allAcProtocolFamiliesEncodeValidPositivePulseTrains() {
        val onState = AcState(
            power = true,
            temperatureC = 24,
            mode = AcMode.COOL,
            fanSpeed = AcFanSpeed.MEDIUM,
            swingVertical = true
        )
        val offState = onState.copy(power = false)

        for (family in AcProtocolFamily.entries) {
            val frameOn = AcProtocolEncoder.encode(family, onState, isPowerCommand = true)
            val frameOff = AcProtocolEncoder.encode(family, offState, isPowerCommand = true)

            assertTrue("${family.name} freq invalid", frameOn.frequencyHz in 35000..40000)
            assertTrue("${family.name} pattern too short", frameOn.patternUs.size > 40)
            assertTrue("${family.name} non-positive duration", frameOn.patternUs.all { it > 0 })
            assertTrue("${family.name} OFF non-positive duration", frameOff.patternUs.all { it > 0 })
            assertFalse(
                "${family.name} ON and OFF frames must differ",
                frameOn.patternUs.contentEquals(frameOff.patternUs)
            )
        }
    }

    @Test
    fun mitsubishiHeavy152ProducesExact19ByteInvertedPairTiming() {
        val frame = AcProtocolEncoder.encodeMitsubishiHeavy152(
            AcState(power = true, temperatureC = 25, mode = AcMode.COOL, fanSpeed = AcFanSpeed.AUTO)
        )
        assertEquals(38000, frame.frequencyHz)
        // Header(2) + 19 bytes * 8 bits * 2 (304) + footer mark(1) = 307 entries
        assertEquals(307, frame.patternUs.size)
        assertEquals(3140, frame.patternUs[0])
        assertEquals(1630, frame.patternUs[1])
        assertEquals(370, frame.patternUs[2])
        // First bit of 0xAD (10101101) LSB-first is 1 -> OneSpace = 420us
        assertEquals(420, frame.patternUs[3])
        // Second bit of 0xAD is 0 -> ZeroSpace = 1220us
        assertEquals(1220, frame.patternUs[5])
    }

    @Test
    fun mitsubishiHeavy88ProducesExact11ByteInvertedPairTiming() {
        val frame = AcProtocolEncoder.encodeMitsubishiHeavy88(
            AcState(power = true, temperatureC = 25, mode = AcMode.COOL, fanSpeed = AcFanSpeed.LOW)
        )
        assertEquals(38000, frame.frequencyHz)
        // Header(2) + 11 bytes * 8 bits * 2 (176) + footer mark(1) = 179 entries
        assertEquals(179, frame.patternUs.size)
        assertEquals(3140, frame.patternUs[0])
        assertEquals(1630, frame.patternUs[1])
        assertTrue(frame.summary.startsWith("MHI-88"))
    }

    @Test
    fun coolixOffMatchesExactStandardCode() {
        val frame = AcProtocolEncoder.encodeCoolix24(AcState(power = false))
        assertTrue(frame.summary.contains("0xB27BE0"))
    }

    @Test
    fun lgOffMatchesExact28BitChecksumCode() {
        val frame = AcProtocolEncoder.encodeLg28(AcState(power = false), isV2 = true, isPowerOnTransition = false)
        assertTrue(frame.summary.contains("0x88C0051"))
    }

    @Test
    fun temperatureChangeProducesDistinctAcFrame() {
        val cool22 = AcProtocolEncoder.encodeDaikin280(AcState(power = true, temperatureC = 22, mode = AcMode.COOL))
        val cool27 = AcProtocolEncoder.encodeDaikin280(AcState(power = true, temperatureC = 27, mode = AcMode.COOL))
        assertFalse(cool22.patternUs.contentEquals(cool27.patternUs))
    }
}
