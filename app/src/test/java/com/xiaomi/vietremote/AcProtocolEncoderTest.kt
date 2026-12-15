package com.xiaomi.vietremote

import com.xiaomi.vietremote.ir.AcProtocolEncoder
import com.xiaomi.vietremote.model.AcFanSpeed
import com.xiaomi.vietremote.model.AcMode
import com.xiaomi.vietremote.model.AcProtocolFamily
import com.xiaomi.vietremote.model.AcState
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
