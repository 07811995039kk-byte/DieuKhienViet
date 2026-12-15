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
    fun all29AcProtocolFamiliesEncodeValidOddLengthPositivePulseTrains() {
        assertEquals(29, AcProtocolFamily.entries.size)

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

            assertTrue("${family.name} freq invalid: ${frameOn.frequencyHz}", frameOn.frequencyHz in 35000..40000)
            assertTrue("${family.name} pattern too short: ${frameOn.patternUs.size}", frameOn.patternUs.size > 40)
            assertEquals("${family.name} must end on footer mark (odd length)", 1, frameOn.patternUs.size % 2)
            assertEquals("${family.name} OFF must end on footer mark (odd length)", 1, frameOff.patternUs.size % 2)
            assertTrue("${family.name} non-positive duration", frameOn.patternUs.all { it > 0 })
            assertTrue("${family.name} OFF non-positive duration", frameOff.patternUs.all { it > 0 })
            assertFalse(
                "${family.name} ON and OFF frames must differ",
                frameOn.patternUs.contentEquals(frameOff.patternUs)
            )
        }
    }

    @Test
    fun all29AcProtocolFamiliesProduceDistinctFramesForDifferentTemperatures() {
        for (family in AcProtocolFamily.entries) {
            val lowTemp = family.minTemp.coerceAtLeast(18)
            val highTemp = (lowTemp + 6).coerceAtMost(family.maxTemp)
            val f1 = AcProtocolEncoder.encode(family, AcState(power = true, temperatureC = lowTemp, mode = AcMode.COOL))
            val f2 = AcProtocolEncoder.encode(family, AcState(power = true, temperatureC = highTemp, mode = AcMode.COOL))
            assertFalse(
                "${family.name} must differentiate ${lowTemp}°C vs ${highTemp}°C",
                f1.patternUs.contentEquals(f2.patternUs)
            )
        }
    }

    @Test
    fun electraAux104MatchesCasperYkrSpecification() {
        val on25 = AcProtocolEncoder.encodeElectraAux104(
            AcState(power = true, temperatureC = 25, mode = AcMode.COOL, fanSpeed = AcFanSpeed.AUTO, swingVertical = true)
        )
        val off25 = AcProtocolEncoder.encodeElectraAux104(
            AcState(power = false, temperatureC = 25, mode = AcMode.COOL, fanSpeed = AcFanSpeed.AUTO, swingVertical = true)
        )
        assertEquals(38000, on25.frequencyHz)
        // Header(2) + 13 bytes * 8 bits * 2 (208) + footer mark(1) = 211 entries
        assertEquals(211, on25.patternUs.size)
        assertEquals(9166, on25.patternUs[0])
        assertEquals(4470, on25.patternUs[1])
        assertEquals(646, on25.patternUs[2])
        // First byte 0xC3 (1100_0011) LSB-first -> bit 0 is 1 -> OneSpace = 1647us
        assertEquals(1647, on25.patternUs[3])
        // bit 2 of 0xC3 is 0 -> ZeroSpace = 547us
        assertEquals(547, on25.patternUs[7])
        assertFalse(on25.patternUs.contentEquals(off25.patternUs))
    }

    @Test
    fun tcl112MatchesExactIrTcl14ByteStructure() {
        val frame = AcProtocolEncoder.encodeTcl112(
            AcState(power = true, temperatureC = 25, mode = AcMode.COOL, fanSpeed = AcFanSpeed.AUTO)
        )
        assertEquals(38000, frame.frequencyHz)
        // Header(2) + 14 bytes * 16 (224) + footer mark(1) = 227
        assertEquals(227, frame.patternUs.size)
        assertEquals(3000, frame.patternUs[0])
        assertEquals(1650, frame.patternUs[1])
        assertTrue(frame.summary.startsWith("TCL112"))
    }

    @Test
    fun midea48ProducesTwoInverted6ByteSections() {
        val frame = AcProtocolEncoder.encodeMidea48(
            AcState(power = true, temperatureC = 24, mode = AcMode.COOL, fanSpeed = AcFanSpeed.MEDIUM)
        )
        assertEquals(38000, frame.frequencyHz)
        // (2 + 48*2 + 1) + 1(gap) + (2 + 48*2 + 1) = 199
        assertEquals(199, frame.patternUs.size)
        assertEquals(4400, frame.patternUs[0])
        assertEquals(4400, frame.patternUs[1])
        assertEquals(5200, frame.patternUs[99])
    }

    @Test
    fun chigo96HandlesMinAndMaxTempWithoutCollision() {
        val f16 = AcProtocolEncoder.encodeChigo96(AcState(power = true, temperatureC = 16, mode = AcMode.COOL))
        val f31 = AcProtocolEncoder.encodeChigo96(AcState(power = true, temperatureC = 31, mode = AcMode.COOL))
        assertEquals(195, f16.patternUs.size)
        assertEquals(6000, f16.patternUs[0])
        assertEquals(7300, f16.patternUs[1])
        assertFalse(f16.patternUs.contentEquals(f31.patternUs))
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
    fun whirlpool168DifferentiatesPowerVsTempCommandSection() {
        val pwr = AcProtocolEncoder.encodeWhirlpool168(AcState(power = true, temperatureC = 25), isPowerCommand = true)
        val tmp = AcProtocolEncoder.encodeWhirlpool168(AcState(power = true, temperatureC = 25), isPowerCommand = false)
        assertEquals(343, pwr.patternUs.size)
        assertFalse(pwr.patternUs.contentEquals(tmp.patternUs))
    }

    @Test
    fun hitachi224MaintainsFull28ByteFrameLength() {
        val frame = AcProtocolEncoder.encodeHitachi224(AcState(power = true, temperatureC = 24, mode = AcMode.COOL))
        assertEquals(451, frame.patternUs.size)
        assertEquals(3300, frame.patternUs[0])
        assertEquals(1700, frame.patternUs[1])
    }
}
