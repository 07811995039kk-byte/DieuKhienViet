package com.xiaomi.vietremote

import com.xiaomi.vietremote.data.IrDatabase
import com.xiaomi.vietremote.ir.IrProtocolEncoder
import com.xiaomi.vietremote.model.AcProtocolFamily
import com.xiaomi.vietremote.model.DeviceCategory
import com.xiaomi.vietremote.ui.components.normalizeVietnamese
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IrDatabaseTest {

    @Test
    fun autoScanCoversAll29UniqueAcProtocolsWithoutDuplicates() {
        val universal = IrDatabase.getAutoScanAcProfiles(null)
        assertEquals(29, universal.size)
        assertEquals(AcProtocolFamily.entries.toSet(), universal.mapNotNull { it.acProtocol }.toSet())
        assertEquals(universal.size, universal.map { it.id }.toSet().size)

        val casperFirst = IrDatabase.getAutoScanAcProfiles("Casper")
        assertEquals(29, casperFirst.size)
        assertEquals(AcProtocolFamily.ELECTRA_AUX_104, casperFirst.first().acProtocol)
        assertEquals(AcProtocolFamily.entries.toSet(), casperFirst.mapNotNull { it.acProtocol }.toSet())
    }

    @Test
    fun resolveProfileResolvesCatalogStarterAndDynamicAutoScanIds() {
        assertNotNull(IrDatabase.resolveProfile("ac_casper_1"))
        assertNotNull(IrDatabase.resolveProfile("ac_mitsubishi_heavy_1"))
        assertNotNull(IrDatabase.resolveProfile("tv_samsung_1"))

        for (family in AcProtocolFamily.entries) {
            val scanId = "ac_scan_${family.name.lowercase()}"
            val resolved = IrDatabase.resolveProfile(scanId)
            assertNotNull("Failed to resolve $scanId", resolved)
            assertEquals(family, resolved?.acProtocol)
        }
    }

    @Test
    fun allCatalogProfileIdsAreUniqueAndNonAcButtonsEncodeCleanly() {
        val allProfiles = IrDatabase.brands.flatMap { it.profiles }
        val uniqueIds = allProfiles.map { it.id }.toSet()
        assertEquals("Duplicate profile IDs detected", allProfiles.size, uniqueIds.size)

        for (profile in allProfiles) {
            if (profile.category == DeviceCategory.AC) {
                assertNotNull("${profile.id} missing acProtocol", profile.acProtocol)
            } else {
                assertTrue("${profile.id} has empty buttons", profile.buttons.isNotEmpty())
                for (btn in profile.buttons) {
                    val frame = IrProtocolEncoder.encode(btn.signal)
                    assertTrue("${profile.id}/${btn.id} invalid freq", frame.frequencyHz in 30000..60000)
                    assertTrue("${profile.id}/${btn.id} invalid pattern", frame.patternUs.size >= 2)
                    assertTrue("${profile.id}/${btn.id} non-positive pulse", frame.patternUs.all { it > 0 })
                }
            }
        }
    }

    @Test
    fun casperAndMitsubishiHeavyPrioritizeRealVietnamProtocols() {
        val casper = IrDatabase.getAlternativeProfilesForBrand(DeviceCategory.AC, "Casper")
        assertTrue("Casper must have >= 8 OEM profiles", casper.size >= 8)
        assertEquals(AcProtocolFamily.ELECTRA_AUX_104, casper[0].acProtocol)
        assertEquals(AcProtocolFamily.TCL_112, casper[1].acProtocol)
        assertEquals(AcProtocolFamily.COOLIX_24, casper[2].acProtocol)
        assertEquals(AcProtocolFamily.MIDEA_48, casper[3].acProtocol)

        val mhi = IrDatabase.getAlternativeProfilesForBrand(DeviceCategory.AC, "Mitsubishi Heavy")
        assertTrue(mhi.size >= 2)
        assertEquals(AcProtocolFamily.MITSUBISHI_HEAVY_152, mhi[0].acProtocol)
        assertEquals(AcProtocolFamily.MITSUBISHI_HEAVY_88, mhi[1].acProtocol)
    }

    @Test
    fun vietnameseSearchNormalizationMatchesDiacriticsAndRemoteCodes() {
        assertEquals("dieu hoa da nang", normalizeVietnamese("Điều hòa Đa năng"))
        assertEquals("hoa phat", normalizeVietnamese("Hòa Phát"))
        val acBrands = IrDatabase.getBrandsForCategory(DeviceCategory.AC)
        val matched = acBrands.filter { b ->
            normalizeVietnamese(b.name).contains("ykr") ||
                b.aliases.any { normalizeVietnamese(it).contains("ykr") }
        }
        assertTrue("Searching YKR remote code should find Casper", matched.any { it.name == "Casper" })
    }
}
