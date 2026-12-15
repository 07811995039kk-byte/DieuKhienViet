package com.xiaomi.vietremote.data

import com.xiaomi.vietremote.model.AcProtocolFamily
import com.xiaomi.vietremote.model.BrandEntry
import com.xiaomi.vietremote.model.DeviceCategory
import com.xiaomi.vietremote.model.IrProtocolType
import com.xiaomi.vietremote.model.IrSignalSpec
import com.xiaomi.vietremote.model.RemoteButton
import com.xiaomi.vietremote.model.RemoteButtonRole
import com.xiaomi.vietremote.model.RemoteProfile

/**
 * Comprehensive offline IR code catalog optimized for Vietnam & Global appliances.
 * Includes multi-code-set profiles per brand so the Smart Pairing Wizard can test
 * code #1, #2, #3... until the physical appliance responds (just like Xiaomi Mi Remote).
 */
object IrDatabase {

    val brands: List<BrandEntry> by lazy {
        buildAcBrands() +
            buildTvBrands() +
            buildFanBrands() +
            buildStbBrands() +
            buildAudioBrands() +
            buildProjectorBrands() +
            buildLightBrands() +
            buildCameraBrands()
    }

    private val profileIndex: Map<String, RemoteProfile> by lazy {
        brands.flatMap { it.profiles }.associateBy { it.id }
    }

    fun getBrandsForCategory(category: DeviceCategory): List<BrandEntry> =
        brands.filter { it.category == category }
            .sortedWith(compareByDescending<BrandEntry> { it.isPopularInVietnam }.thenBy { it.name })

    fun getProfileById(profileId: String): RemoteProfile? = profileIndex[profileId]

    fun getAlternativeProfilesForBrand(category: DeviceCategory, brandName: String): List<RemoteProfile> =
        brands.firstOrNull { it.category == category && it.name == brandName }?.profiles.orEmpty()

    /**
     * Full ordered Auto-Scan AC queue covering ALL 29 HVAC protocols in Vietnam popularity order.
     * If a brand is selected, that brand's protocols are scanned FIRST, then all remaining
     * unique protocols so OEM-rebadged ACs (like Casper/Funiki/Nagakawa) are always found!
     */
    fun getAutoScanAcProfiles(preferredBrand: String? = null): List<RemoteProfile> {
        val seenProtocols = LinkedHashSet<AcProtocolFamily>()
        val result = ArrayList<RemoteProfile>(32)

        if (!preferredBrand.isNullOrBlank()) {
            val brandProfiles = getAlternativeProfilesForBrand(DeviceCategory.AC, preferredBrand)
            for (p in brandProfiles) {
                val proto = p.acProtocol ?: continue
                if (seenProtocols.add(proto)) result.add(p)
            }
        }

        // Remaining universal protocols in Vietnam market popularity order
        val universalOrder = listOf(
            AcProtocolFamily.ELECTRA_AUX_104,
            AcProtocolFamily.COOLIX_24,
            AcProtocolFamily.TCL_112,
            AcProtocolFamily.MIDEA_48,
            AcProtocolFamily.GREE_64,
            AcProtocolFamily.DAIKIN_280,
            AcProtocolFamily.PANASONIC_27,
            AcProtocolFamily.LG_28_V2,
            AcProtocolFamily.MITSUBISHI_HEAVY_152,
            AcProtocolFamily.MITSUBISHI_HEAVY_88,
            AcProtocolFamily.CHIGO_96,
            AcProtocolFamily.SAMSUNG_112,
            AcProtocolFamily.MITSUBISHI_144,
            AcProtocolFamily.MITSUBISHI_112,
            AcProtocolFamily.TOSHIBA_72,
            AcProtocolFamily.SHARP_104,
            AcProtocolFamily.KELON_48,
            AcProtocolFamily.WHIRLPOOL_168,
            AcProtocolFamily.HAIER_104,
            AcProtocolFamily.HAIER_YRW02,
            AcProtocolFamily.DAIKIN_152,
            AcProtocolFamily.KELVINATOR_128,
            AcProtocolFamily.LG_28_V1,
            AcProtocolFamily.SANYO_72,
            AcProtocolFamily.CARRIER_64,
            AcProtocolFamily.FUJITSU_128,
            AcProtocolFamily.HITACHI_224,
            AcProtocolFamily.DAIKIN_160,
            AcProtocolFamily.TRANSCOLD_24
        )
        universalOrder.forEachIndexed { idx, proto ->
            if (seenProtocols.add(proto)) {
                result.add(
                    RemoteProfile(
                        id = "ac_scan_${proto.name.lowercase()}",
                        category = DeviceCategory.AC,
                        brand = preferredBrand?.takeIf { it.isNotBlank() } ?: "Điều hòa Đa năng",
                        modelLabelVi = proto.displayName,
                        codeIndex = result.size + 1,
                        acProtocol = proto,
                        notesVi = "Remote tương thích: ${proto.remoteHintVi}"
                    )
                )
            }
        }
        return result
    }

    /**
     * Resolves a profile even for dynamically generated Auto-Scan profile IDs (`ac_scan_*`).
     */
    fun resolveProfile(profileId: String): RemoteProfile? {
        profileIndex[profileId]?.let { return it }
        if (profileId.startsWith("ac_scan_")) {
            val protoName = profileId.removePrefix("ac_scan_").uppercase()
            val proto = AcProtocolFamily.entries.firstOrNull { it.name == protoName } ?: return null
            return RemoteProfile(
                id = profileId,
                category = DeviceCategory.AC,
                brand = "Điều hòa Đa năng",
                modelLabelVi = proto.displayName,
                codeIndex = 1,
                acProtocol = proto,
                notesVi = "Remote tương thích: ${proto.remoteHintVi}"
            )
        }
        return null
    }

    fun totalBrandCount(): Int = brands.size

    fun totalProfileCount(): Int = profileIndex.size

    // =========================================================================
    // 1. ĐIỀU HÒA (AIR CONDITIONERS) — 30 HÃNG PHỔ BIẾN TẠI VIỆT NAM & QUỐC TẾ
    // =========================================================================
    private fun buildAcBrands(): List<BrandEntry> = listOf(
        acBrand("Daikin", true, listOf("daikin", "arc433", "arc452", "arc470", "arc480", "arc423", "ftkc", "ftka", "ftkq"),
            AcProtocolFamily.DAIKIN_280 to "Daikin Inverter / Chuẩn (Mã 1 - ARC433/452/470)",
            AcProtocolFamily.DAIKIN_152 to "Daikin Dòng mới (Mã 2 - ARC480 / 152-bit)",
            AcProtocolFamily.DAIKIN_160 to "Daikin Dòng cũ (Mã 3 - ARC423 / 160-bit)"
        ),
        acBrand("Panasonic", true, listOf("pana", "panasonic", "nanoe", "a75c", "dke", "nke", "rkr"),
            AcProtocolFamily.PANASONIC_27 to "Panasonic Inverter / Nanoe-G (Mã 1 - DKE/NKE/RKR)",
            AcProtocolFamily.COOLIX_24 to "Panasonic OEM Dự phòng (Mã 2)"
        ),
        acBrand("Casper", true, listOf("casper", "thai lan", "sc-09", "sc-12", "gc-09", "ic-09", "mc-09", "hc-09", "tc-09", "qc-09", "ykr", "rg57", "rg66", "18006644"),
            AcProtocolFamily.ELECTRA_AUX_104 to "Casper Phổ thông / Inverter (Mã 1 - AUX/YKR-H/P/L)",
            AcProtocolFamily.TCL_112 to "Casper Inverter Thái Lan (Mã 2 - TCL 112-bit)",
            AcProtocolFamily.COOLIX_24 to "Casper Dòng RG57/RG66 (Mã 3 - Coolix 24-bit)",
            AcProtocolFamily.MIDEA_48 to "Casper Midea Inverter (Mã 4 - Midea 48-bit)",
            AcProtocolFamily.CHIGO_96 to "Casper OEM (Mã 5 - Chigo ZH/JT-03)",
            AcProtocolFamily.KELON_48 to "Casper OEM (Mã 6 - Kelon 48-bit)",
            AcProtocolFamily.WHIRLPOOL_168 to "Casper OEM (Mã 7 - Hisense/Whirlpool 168-bit)",
            AcProtocolFamily.GREE_64 to "Casper OEM (Mã 8 - Gree 64-bit)",
            AcProtocolFamily.KELVINATOR_128 to "Casper OEM (Mã 9 - Kelvinator 128-bit)"
        ),
        acBrand("LG", true, listOf("lg", "dualcool", "goldstar", "akb"),
            AcProtocolFamily.LG_28_V2 to "LG DualCool / Inverter (Mã 1 - LG2)",
            AcProtocolFamily.LG_28_V1 to "LG Tiêu chuẩn (Mã 2 - LG1)"
        ),
        acBrand("Samsung", true, listOf("samsung", "windfree", "sam sung", "db93", "ar09", "ar12"),
            AcProtocolFamily.SAMSUNG_112 to "Samsung Digital Inverter / WindFree (Mã 1)",
            AcProtocolFamily.COOLIX_24 to "Samsung OEM Dự phòng (Mã 2)"
        ),
        acBrand("Mitsubishi Heavy", true, listOf("mitsubishi heavy", "mitsubishi", "mhi", "heavy", "srk", "rla502", "rkx502", "mitsu"),
            AcProtocolFamily.MITSUBISHI_HEAVY_152 to "Mitsubishi Heavy Inverter (Mã 1 - 152-bit SRK-ZM/ZS/YYP)",
            AcProtocolFamily.MITSUBISHI_HEAVY_88 to "Mitsubishi Heavy Inverter (Mã 2 - 88-bit SRK-ZJ/ZMP/YXP)",
            AcProtocolFamily.MITSUBISHI_144 to "Mitsubishi Electric (Mã 3 - 144-bit dự phòng)",
            AcProtocolFamily.MITSUBISHI_112 to "Mitsubishi Electric (Mã 4 - 112-bit dự phòng)"
        ),
        acBrand("Mitsubishi Electric", true, listOf("mitsubishi", "mitsu", "mr slim", "msy", "msz"),
            AcProtocolFamily.MITSUBISHI_144 to "Mitsubishi Electric Mr.Slim (Mã 1 - 144-bit)",
            AcProtocolFamily.MITSUBISHI_112 to "Mitsubishi Electric Inverter MSY/MSZ (Mã 2 - 112-bit)",
            AcProtocolFamily.MITSUBISHI_HEAVY_152 to "Mitsubishi Heavy 152-bit (Mã 3 - nếu là MHI)",
            AcProtocolFamily.MITSUBISHI_HEAVY_88 to "Mitsubishi Heavy 88-bit (Mã 4 - nếu là MHI)"
        ),
        acBrand("Gree", true, listOf("gree", "tosot", "yan1f", "yb1f"),
            AcProtocolFamily.GREE_64 to "Gree YAN1F / YB1F (Mã 1 - 64-bit)",
            AcProtocolFamily.KELVINATOR_128 to "Gree Mở rộng (Mã 2 - 128-bit)",
            AcProtocolFamily.ELECTRA_AUX_104 to "Gree OEM Dự phòng (Mã 3)"
        ),
        acBrand("Midea", true, listOf("midea", "mideavietnam", "rg57", "rg66", "msaf"),
            AcProtocolFamily.COOLIX_24 to "Midea Phổ thông / Inverter (Mã 1 - Coolix 24-bit)",
            AcProtocolFamily.MIDEA_48 to "Midea RG56 / RG66 (Mã 2 - 48-bit)",
            AcProtocolFamily.ELECTRA_AUX_104 to "Midea OEM Dự phòng (Mã 3)"
        ),
        acBrand("Toshiba", true, listOf("toshiba", "ras", "wh-ub"),
            AcProtocolFamily.TOSHIBA_72 to "Toshiba Inverter / RAS (Mã 1 - 72-bit)",
            AcProtocolFamily.CARRIER_64 to "Toshiba / Carrier OEM (Mã 2 - 64-bit)",
            AcProtocolFamily.COOLIX_24 to "Toshiba OEM Dự phòng (Mã 3)"
        ),
        acBrand("Sharp", true, listOf("sharp", "plasmacluster", "crmc", "ah-x"),
            AcProtocolFamily.SHARP_104 to "Sharp Plasmacluster / J-Tech Inverter (Mã 1)",
            AcProtocolFamily.GREE_64 to "Sharp OEM Dự phòng (Mã 2)"
        ),
        acBrand("Aqua / Sanyo", true, listOf("aqua", "sanyo", "haier", "kcrv", "yr-w02"),
            AcProtocolFamily.HAIER_YRW02 to "Aqua Inverter Đời mới (Mã 1 - YRW02 112-bit)",
            AcProtocolFamily.HAIER_104 to "Aqua / Haier Chuẩn (Mã 2 - 104-bit)",
            AcProtocolFamily.SANYO_72 to "Sanyo / Aqua Cổ điển (Mã 3 - 72-bit)",
            AcProtocolFamily.COOLIX_24 to "Aqua OEM (Mã 4 - Coolix)"
        ),
        acBrand("Funiki (Hòa Phát)", true, listOf("funiki", "hoa phat", "hoaphat", "hsc", "hic"),
            AcProtocolFamily.COOLIX_24 to "Funiki Hòa Phát (Mã 1 - Coolix)",
            AcProtocolFamily.MIDEA_48 to "Funiki Inverter (Mã 2 - Midea 48-bit)",
            AcProtocolFamily.ELECTRA_AUX_104 to "Funiki OEM (Mã 3 - AUX/Electra)",
            AcProtocolFamily.CHIGO_96 to "Funiki OEM (Mã 4 - Chigo)",
            AcProtocolFamily.GREE_64 to "Funiki OEM (Mã 5 - Gree)"
        ),
        acBrand("Nagakawa", true, listOf("nagakawa", "naga", "nis", "ns-c"),
            AcProtocolFamily.ELECTRA_AUX_104 to "Nagakawa (Mã 1 - AUX/Electra)",
            AcProtocolFamily.COOLIX_24 to "Nagakawa (Mã 2 - Coolix)",
            AcProtocolFamily.TCL_112 to "Nagakawa Inverter (Mã 3 - TCL)",
            AcProtocolFamily.CHIGO_96 to "Nagakawa OEM (Mã 4 - Chigo)"
        ),
        acBrand("Electrolux", true, listOf("electrolux", "elec", "esv", "eacm"),
            AcProtocolFamily.ELECTRA_AUX_104 to "Electrolux YKR-H (Mã 1 - AUX/Electra)",
            AcProtocolFamily.TCL_112 to "Electrolux Inverter (Mã 2 - TCL 112-bit)",
            AcProtocolFamily.COOLIX_24 to "Electrolux (Mã 3 - Coolix)",
            AcProtocolFamily.GREE_64 to "Electrolux (Mã 4 - Gree)"
        ),
        acBrand("Comfee", true, listOf("comfee", "cfs"),
            AcProtocolFamily.COOLIX_24 to "Comfee Inverter (Mã 1 - Coolix)",
            AcProtocolFamily.MIDEA_48 to "Comfee (Mã 2 - Midea 48-bit)"
        ),
        acBrand("TCL", true, listOf("tcl", "tac", "gykq"),
            AcProtocolFamily.TCL_112 to "TCL Inverter (Mã 1 - 112-bit)",
            AcProtocolFamily.ELECTRA_AUX_104 to "TCL OEM (Mã 2 - Electra/AUX)",
            AcProtocolFamily.COOLIX_24 to "TCL (Mã 3 - Coolix)"
        ),
        acBrand("Sumikura", true, listOf("sumikura", "sk", "aps"),
            AcProtocolFamily.ELECTRA_AUX_104 to "Sumikura (Mã 1 - AUX/Electra)",
            AcProtocolFamily.COOLIX_24 to "Sumikura (Mã 2 - Coolix)",
            AcProtocolFamily.CHIGO_96 to "Sumikura (Mã 3 - Chigo)",
            AcProtocolFamily.GREE_64 to "Sumikura (Mã 4 - Gree)",
            AcProtocolFamily.TCL_112 to "Sumikura (Mã 5 - TCL)"
        ),
        acBrand("Reetech", true, listOf("reetech", "ree", "rtv"),
            AcProtocolFamily.ELECTRA_AUX_104 to "Reetech (Mã 1 - AUX/Electra)",
            AcProtocolFamily.COOLIX_24 to "Reetech (Mã 2 - Coolix)",
            AcProtocolFamily.TCL_112 to "Reetech (Mã 3 - TCL)",
            AcProtocolFamily.CHIGO_96 to "Reetech (Mã 4 - Chigo)"
        ),
        acBrand("Carrier", false, listOf("carrier", "r11cg"),
            AcProtocolFamily.CARRIER_64 to "Carrier 64-bit (Mã 1)",
            AcProtocolFamily.COOLIX_24 to "Carrier Midea (Mã 2 - Coolix)",
            AcProtocolFamily.TOSHIBA_72 to "Carrier Toshiba (Mã 3 - 72-bit)"
        ),
        acBrand("Haier", false, listOf("haier", "yr-w02"),
            AcProtocolFamily.HAIER_YRW02 to "Haier YRW02 (Mã 1 - 112-bit)",
            AcProtocolFamily.HAIER_104 to "Haier Chuẩn (Mã 2 - 104-bit)",
            AcProtocolFamily.COOLIX_24 to "Haier OEM (Mã 3)"
        ),
        acBrand("Fujitsu / General", false, listOf("fujitsu", "general", "fujitsu general", "ar-rah"),
            AcProtocolFamily.FUJITSU_128 to "Fujitsu / General (128-bit)"
        ),
        acBrand("Hitachi", false, listOf("hitachi", "rar-3u1"),
            AcProtocolFamily.HITACHI_224 to "Hitachi Inverter (Mã 1 - 224-bit)",
            AcProtocolFamily.FUJITSU_128 to "Hitachi (Mã 2 - 128-bit)",
            AcProtocolFamily.COOLIX_24 to "Hitachi OEM (Mã 3)"
        ),
        acBrand("Hisense / Kelon / Whirlpool", true, listOf("hisense", "kelon", "whirlpool", "dg11j1"),
            AcProtocolFamily.WHIRLPOOL_168 to "Hisense / Whirlpool 168-bit (Mã 1 - DG11J1)",
            AcProtocolFamily.KELON_48 to "Kelon / Hisense 48-bit (Mã 2)",
            AcProtocolFamily.GREE_64 to "Hisense OEM (Mã 3 - Gree)",
            AcProtocolFamily.TCL_112 to "Hisense OEM (Mã 4 - TCL)"
        ),
        acBrand("AUX / Chigo / Beko / Kangaroo / Sunhouse", true, listOf("aux", "chigo", "beko", "kangaroo", "sunhouse", "asanzo", "dairry", "korihome", "daikiosan", "ykr"),
            AcProtocolFamily.ELECTRA_AUX_104 to "AUX / OEM Phổ thông (Mã 1 - Electra/AUX)",
            AcProtocolFamily.CHIGO_96 to "Chigo / OEM Phổ thông (Mã 2 - Chigo 96-bit)",
            AcProtocolFamily.COOLIX_24 to "OEM Phổ thông (Mã 3 - Coolix/Midea)",
            AcProtocolFamily.TCL_112 to "OEM Phổ thông (Mã 4 - TCL 112-bit)",
            AcProtocolFamily.GREE_64 to "OEM Phổ thông (Mã 5 - Gree 64-bit)",
            AcProtocolFamily.TRANSCOLD_24 to "OEM Nội địa (Mã 6 - Transcold)"
        ),
        acBrand("Điều hòa Đa năng (Tất cả 29 giao thức)", true, listOf("universal", "da nang", "tat ca", "auto", "khac"),
            *AcProtocolFamily.entries.mapIndexed { i, p -> p to "Mã ${i + 1}: ${p.displayName}" }.toTypedArray()
        )
    )

    private fun acBrand(
        name: String,
        popular: Boolean,
        aliases: List<String>,
        vararg variants: Pair<AcProtocolFamily, String>
    ): BrandEntry {
        val slug = slugify(name)
        return BrandEntry(
            name = name,
            aliases = aliases,
            isPopularInVietnam = popular,
            category = DeviceCategory.AC,
            profiles = variants.mapIndexed { idx, (proto, label) ->
                RemoteProfile(
                    id = "ac_${slug}_${idx + 1}",
                    category = DeviceCategory.AC,
                    brand = name,
                    modelLabelVi = label,
                    codeIndex = idx + 1,
                    acProtocol = proto,
                    notesVi = "${proto.displayName} (${proto.minTemp}°–${proto.maxTemp}°C) • Remote: ${proto.remoteHintVi}"
                )
            }
        )
    }

    // =========================================================================
    // 2. TIVI (TV) — 20 HÃNG PHỔ BIẾN NHẤT
    // =========================================================================
    private fun buildTvBrands(): List<BrandEntry> = listOf(
        BrandEntry(
            name = "Samsung",
            aliases = listOf("samsung", "sam sung", "qled", "crystal"),
            isPopularInVietnam = true,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_samsung_1",
                    category = DeviceCategory.TV,
                    brand = "Samsung",
                    modelLabelVi = "Samsung Smart TV / QLED / LED (Chuẩn Samsung32)",
                    codeIndex = 1,
                    buttons = samsungTvButtons(0x07),
                    notesVi = "Hỗ trợ hầu hết Tivi Samsung từ 2012 đến nay"
                )
            )
        ),
        BrandEntry(
            name = "LG",
            aliases = listOf("lg", "webos", "oled", "nanocell"),
            isPopularInVietnam = true,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_lg_1",
                    category = DeviceCategory.TV,
                    brand = "LG",
                    modelLabelVi = "LG WebOS / OLED / Smart TV (NEC 0x04)",
                    codeIndex = 1,
                    buttons = lgTvButtons(0x04),
                    notesVi = "Chuẩn hồng ngoại cho toàn bộ Tivi LG"
                )
            )
        ),
        BrandEntry(
            name = "Sony",
            aliases = listOf("sony", "bravia", "google tv"),
            isPopularInVietnam = true,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_sony_1",
                    category = DeviceCategory.TV,
                    brand = "Sony",
                    modelLabelVi = "Sony Bravia / Android TV (SIRC 12-bit 40kHz)",
                    codeIndex = 1,
                    buttons = sonyTvButtons(),
                    notesVi = "Tự động phát 3 khung liên tiếp 40kHz theo chuẩn Sony Bravia"
                )
            )
        ),
        BrandEntry(
            name = "Xiaomi / Mi TV",
            aliases = listOf("xiaomi", "mi tv", "redmi", "p1", "a2", "a pro"),
            isPopularInVietnam = true,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_xiaomi_1",
                    category = DeviceCategory.TV,
                    brand = "Xiaomi / Mi TV",
                    modelLabelVi = "Xiaomi Mi TV / Redmi TV (Mã 1 - NEC 0xDF)",
                    codeIndex = 1,
                    buttons = xiaomiTvButtons(0xDF, extended = false)
                ),
                RemoteProfile(
                    id = "tv_xiaomi_2",
                    category = DeviceCategory.TV,
                    brand = "Xiaomi / Mi TV",
                    modelLabelVi = "Xiaomi TV Quốc tế / A Pro (Mã 2 - NEC 0x00)",
                    codeIndex = 2,
                    buttons = genericNecTvButtons(0x00, power = 0x40, volUp = 0x1A, volDown = 0x1E, chUp = 0x1B, chDown = 0x1F)
                )
            )
        ),
        BrandEntry(
            name = "TCL",
            aliases = listOf("tcl", "ffalcon", "thomson"),
            isPopularInVietnam = true,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_tcl_1",
                    category = DeviceCategory.TV,
                    brand = "TCL",
                    modelLabelVi = "TCL Google TV / Android TV (Mã 1 - NEC 0x00)",
                    codeIndex = 1,
                    buttons = tclTvButtons(0x00)
                ),
                RemoteProfile(
                    id = "tv_tcl_2",
                    category = DeviceCategory.TV,
                    brand = "TCL",
                    modelLabelVi = "TCL Smart TV Đời mới (Mã 2 - NEC Ext 0xF00E)",
                    codeIndex = 2,
                    buttons = genericNecExtTvButtons(0xF00E, power = 0x2B, volUp = 0x02, volDown = 0x03, chUp = 0x00, chDown = 0x01)
                )
            )
        ),
        BrandEntry(
            name = "Panasonic",
            aliases = listOf("panasonic", "viera"),
            isPopularInVietnam = true,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_panasonic_1",
                    category = DeviceCategory.TV,
                    brand = "Panasonic",
                    modelLabelVi = "Panasonic Viera / Smart TV (Kaseikyo 37kHz)",
                    codeIndex = 1,
                    buttons = panasonicTvButtons()
                )
            )
        ),
        BrandEntry(
            name = "Toshiba",
            aliases = listOf("toshiba", "regza"),
            isPopularInVietnam = true,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_toshiba_1",
                    category = DeviceCategory.TV,
                    brand = "Toshiba",
                    modelLabelVi = "Toshiba Regza / Smart TV (NEC 0x40)",
                    codeIndex = 1,
                    buttons = toshibaTvButtons()
                )
            )
        ),
        BrandEntry(
            name = "Sharp",
            aliases = listOf("sharp", "aquos"),
            isPopularInVietnam = true,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_sharp_1",
                    category = DeviceCategory.TV,
                    brand = "Sharp",
                    modelLabelVi = "Sharp Aquos TV (Sharp 15-bit chuẩn)",
                    codeIndex = 1,
                    buttons = sharpTvButtons()
                ),
                RemoteProfile(
                    id = "tv_sharp_2",
                    category = DeviceCategory.TV,
                    brand = "Sharp",
                    modelLabelVi = "Sharp Android TV (NEC 0x40)",
                    codeIndex = 2,
                    buttons = toshibaTvButtons()
                )
            )
        ),
        BrandEntry(
            name = "Casper",
            aliases = listOf("casper", "casper tv"),
            isPopularInVietnam = true,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_casper_1",
                    category = DeviceCategory.TV,
                    brand = "Casper",
                    modelLabelVi = "Casper Android TV / Google TV (Mã 1 - NEC 0x00)",
                    codeIndex = 1,
                    buttons = genericNecTvButtons(0x00, power = 0x0D, volUp = 0x15, volDown = 0x1C, chUp = 0x0B, chDown = 0x0E)
                ),
                RemoteProfile(
                    id = "tv_casper_2",
                    category = DeviceCategory.TV,
                    brand = "Casper",
                    modelLabelVi = "Casper Smart TV (Mã 2 - NEC 0x04)",
                    codeIndex = 2,
                    buttons = lgTvButtons(0x04)
                )
            )
        ),
        BrandEntry(
            name = "Coocaa / Skyworth",
            aliases = listOf("coocaa", "skyworth"),
            isPopularInVietnam = true,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_coocaa_1",
                    category = DeviceCategory.TV,
                    brand = "Coocaa / Skyworth",
                    modelLabelVi = "Coocaa / Skyworth TV (NEC 0x0E)",
                    codeIndex = 1,
                    buttons = genericNecTvButtons(0x0E, power = 0x0C, volUp = 0x18, volDown = 0x19, chUp = 0x16, chDown = 0x17)
                )
            )
        ),
        BrandEntry(
            name = "Philips",
            aliases = listOf("philips"),
            isPopularInVietnam = false,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_philips_1",
                    category = DeviceCategory.TV,
                    brand = "Philips",
                    modelLabelVi = "Philips Smart TV (RC5 36kHz)",
                    codeIndex = 1,
                    buttons = philipsTvButtons(useRc6 = false)
                ),
                RemoteProfile(
                    id = "tv_philips_2",
                    category = DeviceCategory.TV,
                    brand = "Philips",
                    modelLabelVi = "Philips Đời mới (RC6 36kHz)",
                    codeIndex = 2,
                    buttons = philipsTvButtons(useRc6 = true)
                )
            )
        ),
        BrandEntry(
            name = "Asanzo",
            aliases = listOf("asanzo"),
            isPopularInVietnam = true,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_asanzo_1",
                    category = DeviceCategory.TV,
                    brand = "Asanzo",
                    modelLabelVi = "Asanzo LED / Smart TV (Mã 1 - NEC 0x00)",
                    codeIndex = 1,
                    buttons = genericNecTvButtons(0x00, power = 0x08, volUp = 0x15, volDown = 0x1C, chUp = 0x16, chDown = 0x1A)
                ),
                RemoteProfile(
                    id = "tv_asanzo_2",
                    category = DeviceCategory.TV,
                    brand = "Asanzo",
                    modelLabelVi = "Asanzo Smart TV (Mã 2 - NEC 0xBF)",
                    codeIndex = 2,
                    buttons = genericNecTvButtons(0xBF, power = 0x0D, volUp = 0x1A, volDown = 0x1E, chUp = 0x1B, chDown = 0x1F)
                )
            )
        ),
        BrandEntry(
            name = "Hisense",
            aliases = listOf("hisense", "vidaa"),
            isPopularInVietnam = true,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_hisense_1",
                    category = DeviceCategory.TV,
                    brand = "Hisense",
                    modelLabelVi = "Hisense VIDAA / Google TV (NEC 0x04 / 0xBF)",
                    codeIndex = 1,
                    buttons = genericNecTvButtons(0xBF, power = 0x0D, volUp = 0x44, volDown = 0x43, chUp = 0x4A, chDown = 0x4B)
                )
            )
        ),
        BrandEntry(
            name = "Darling / Aqua / FFalcon",
            aliases = listOf("darling", "aqua tv", "ffalcon", "ubell"),
            isPopularInVietnam = false,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_darling_1",
                    category = DeviceCategory.TV,
                    brand = "Darling / Aqua / FFalcon",
                    modelLabelVi = "TV Nội địa / OEM (Mã 1 - NEC 0x00)",
                    codeIndex = 1,
                    buttons = tclTvButtons(0x00)
                ),
                RemoteProfile(
                    id = "tv_darling_2",
                    category = DeviceCategory.TV,
                    brand = "Darling / Aqua / FFalcon",
                    modelLabelVi = "TV Nội địa / OEM (Mã 2 - NEC 0x40)",
                    codeIndex = 2,
                    buttons = toshibaTvButtons()
                )
            )
        ),
        BrandEntry(
            name = "JVC / Vizio / Sansui",
            aliases = listOf("jvc", "vizio", "sansui", "akai", "hitachi"),
            isPopularInVietnam = false,
            category = DeviceCategory.TV,
            profiles = listOf(
                RemoteProfile(
                    id = "tv_jvc_1",
                    category = DeviceCategory.TV,
                    brand = "JVC / Vizio / Sansui",
                    modelLabelVi = "JVC TV (JVC 16-bit)",
                    codeIndex = 1,
                    buttons = jvcTvButtons()
                ),
                RemoteProfile(
                    id = "tv_jvc_2",
                    category = DeviceCategory.TV,
                    brand = "JVC / Vizio / Sansui",
                    modelLabelVi = "Vizio / OEM (NEC 0x04)",
                    codeIndex = 2,
                    buttons = lgTvButtons(0x04)
                )
            )
        )
    )

    // =========================================================================
    // 3. QUẠT ĐIỆN & QUẠT ĐIỀU HÒA (FANS)
    // =========================================================================
    private fun buildFanBrands(): List<BrandEntry> = listOf(
        fanBrand("Mitsubishi Electric", true, listOf("mitsubishi", "lv16", "r30"), 0x01, power = 0x10, speed = 0x11, swing = 0x12, timer = 0x13, mode = 0x14, sleep = 0x15),
        fanBrand("Panasonic / KDK", true, listOf("panasonic", "kdk"), 0x80, power = 0x01, speed = 0x02, swing = 0x03, timer = 0x04, mode = 0x05, sleep = 0x06),
        fanBrand("Senko", true, listOf("senko", "quat treo tuong"), 0x00, power = 0x01, speed = 0x02, swing = 0x03, timer = 0x04, mode = 0x05, sleep = 0x06, altAddr = 0x02),
        fanBrand("Asia / Lifan / Vinawind", true, listOf("asia", "lifan", "vinawind", "thong nhat"), 0x00, power = 0x45, speed = 0x46, swing = 0x47, timer = 0x44, mode = 0x40, sleep = 0x43, altAddr = 0x01),
        fanBrand("Hatari", true, listOf("hatari", "thai lan"), 0x00, power = 0x12, speed = 0x1A, swing = 0x1E, timer = 0x0A, mode = 0x0E, sleep = 0x16),
        fanBrand("Xiaomi / Smartmi", true, listOf("xiaomi", "smartmi", "mi fan"), 0xDF, power = 0x01, speed = 0x02, swing = 0x03, timer = 0x04, mode = 0x05, sleep = 0x06),
        fanBrand("Kangaroo / Sunhouse (Quạt điều hòa)", true, listOf("kangaroo", "sunhouse", "quat hoi nuoc"), 0x00, power = 0x08, speed = 0x09, swing = 0x0A, timer = 0x0B, mode = 0x0C, sleep = 0x0D, altAddr = 0xFF),
        fanBrand("Daikiosan / Boss / Midea", true, listOf("daikiosan", "boss", "midea", "nakami"), 0x00, power = 0x10, speed = 0x11, swing = 0x12, timer = 0x13, mode = 0x14, sleep = 0x15),
        fanBrand("Sharp / Toshiba Fan", false, listOf("sharp", "toshiba"), 0x40, power = 0x01, speed = 0x02, swing = 0x03, timer = 0x04, mode = 0x05, sleep = 0x06),
        fanBrand("Dyson (Quạt không cánh)", false, listOf("dyson", "pure cool"), 0x02, power = 0x01, speed = 0x02, swing = 0x08, timer = 0x09, mode = 0x0A, sleep = 0x0B)
    )

    private fun fanBrand(
        name: String,
        popular: Boolean,
        aliases: List<String>,
        addr: Int,
        power: Int,
        speed: Int,
        swing: Int,
        timer: Int,
        mode: Int,
        sleep: Int,
        altAddr: Int? = null
    ): BrandEntry {
        val slug = slugify(name)
        val profiles = mutableListOf(
            RemoteProfile(
                id = "fan_${slug}_1",
                category = DeviceCategory.FAN,
                brand = name,
                modelLabelVi = "$name (Mã 1 - NEC 0x${addr.toString(16).uppercase().padStart(2, '0')})",
                codeIndex = 1,
                buttons = buildFanButtons(addr, power, speed, swing, timer, mode, sleep)
            )
        )
        if (altAddr != null) {
            profiles.add(
                RemoteProfile(
                    id = "fan_${slug}_2",
                    category = DeviceCategory.FAN,
                    brand = name,
                    modelLabelVi = "$name (Mã 2 Dự phòng - NEC 0x${altAddr.toString(16).uppercase().padStart(2, '0')})",
                    codeIndex = 2,
                    buttons = buildFanButtons(altAddr, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06)
                )
            )
        }
        return BrandEntry(name, aliases, popular, DeviceCategory.FAN, profiles)
    }

    private fun buildFanButtons(
        addr: Int,
        power: Int,
        speed: Int,
        swing: Int,
        timer: Int,
        mode: Int,
        sleep: Int
    ): List<RemoteButton> = listOf(
        necBtn("power", "Nguồn", RemoteButtonRole.POWER, addr, power),
        necBtn("speed", "Tốc độ gió", RemoteButtonRole.SPEED, addr, speed),
        necBtn("speed_up", "Gió mạnh +", RemoteButtonRole.SPEED_UP, addr, (speed + 1) and 0xFF),
        necBtn("speed_down", "Gió nhẹ -", RemoteButtonRole.SPEED_DOWN, addr, (speed + 2) and 0xFF),
        necBtn("swing", "Đảo gió / Quay", RemoteButtonRole.SWING, addr, swing),
        necBtn("timer", "Hẹn giờ tắt", RemoteButtonRole.TIMER, addr, timer),
        necBtn("mode", "Gió tự nhiên", RemoteButtonRole.MODE, addr, mode),
        necBtn("sleep", "Chế độ ngủ", RemoteButtonRole.SLEEP, addr, sleep),
        necBtn("ion", "Lọc khí / Làm mát", RemoteButtonRole.ION, addr, (sleep + 1) and 0xFF)
    )

    // =========================================================================
    // 4. ĐẦU THU / TV BOX (STB) — NHÀ MẠNG VIỆT NAM & ANDROID BOX
    // =========================================================================
    private fun buildStbBrands(): List<BrandEntry> = listOf(
        stbBrand("Viettel TV360", true, listOf("viettel", "tv360", "nexttv"), 0x00, power = 0x40, volUp = 0x1A, volDown = 0x1E, chUp = 0x1B, chDown = 0x1F),
        stbBrand("FPT Play Box", true, listOf("fpt", "fpt play", "fpt telecom"), 0x40, power = 0x12, volUp = 0x1A, volDown = 0x1E, chUp = 0x1B, chDown = 0x1F),
        stbBrand("VNPT MyTV", true, listOf("vnpt", "mytv", "smartbox"), 0x00, power = 0x0A, volUp = 0x15, volDown = 0x1C, chUp = 0x0B, chDown = 0x0E),
        stbBrand("K+ (HD / TV Box)", true, listOf("k+", "kplus", "vstv"), 0x04, power = 0x08, volUp = 0x02, volDown = 0x03, chUp = 0x00, chDown = 0x01),
        stbBrand("VTVcab / SCTV", true, listOf("vtvcab", "sctv", "truyen hinh cap"), 0x00, power = 0x01, volUp = 0x10, volDown = 0x11, chUp = 0x12, chDown = 0x13),
        stbBrand("Xiaomi Mi Box (S / 4K)", true, listOf("xiaomi", "mi box", "mibox"), 0xDF, power = 0x40, volUp = 0x09, volDown = 0x0B, chUp = 0x0C, chDown = 0x0D),
        stbBrand("Android TV Box (X96 / TX3 / H96 / MXQ)", true, listOf("x96", "tx3", "h96", "mxq", "tanix", "android box"), 0x00, power = 0x40, volUp = 0x18, volDown = 0x10, chUp = 0x12, chDown = 0x15),
        stbBrand("Đầu thu DVB-T2 (VTC / Hùng Việt / LTP)", true, listOf("dvbt2", "vtc", "hung viet", "ltp", "avg", "mobitv"), 0x00, power = 0x0A, volUp = 0x1A, volDown = 0x1E, chUp = 0x1B, chDown = 0x1F)
    )

    private fun stbBrand(
        name: String,
        popular: Boolean,
        aliases: List<String>,
        addr: Int,
        power: Int,
        volUp: Int,
        volDown: Int,
        chUp: Int,
        chDown: Int
    ): BrandEntry {
        val slug = slugify(name)
        return BrandEntry(
            name = name,
            aliases = aliases,
            isPopularInVietnam = popular,
            category = DeviceCategory.STB,
            profiles = listOf(
                RemoteProfile(
                    id = "stb_${slug}_1",
                    category = DeviceCategory.STB,
                    brand = name,
                    modelLabelVi = "$name (Mã 1 - NEC 0x${addr.toString(16).uppercase().padStart(2, '0')})",
                    codeIndex = 1,
                    buttons = genericNecTvButtons(addr, power, volUp, volDown, chUp, chDown)
                ),
                RemoteProfile(
                    id = "stb_${slug}_2",
                    category = DeviceCategory.STB,
                    brand = name,
                    modelLabelVi = "$name (Mã 2 Dự phòng - NEC 0xFE)",
                    codeIndex = 2,
                    buttons = genericNecTvButtons(0xFE, 0x40, 0x18, 0x10, 0x12, 0x15)
                )
            )
        )
    }

    // =========================================================================
    // 5. LOA / AMPLY / SOUNDBAR (AUDIO)
    // =========================================================================
    private fun buildAudioBrands(): List<BrandEntry> = listOf(
        BrandEntry("Sony Audio / Soundbar", listOf("sony", "soundbar", "ht"), true, DeviceCategory.AUDIO, listOf(
            RemoteProfile("audio_sony_1", DeviceCategory.AUDIO, "Sony Audio / Soundbar", "Sony Audio (SIRC 12-bit)", 1, buttons = listOf(
                sircBtn("power", "Nguồn", RemoteButtonRole.POWER, 0x10, 0x15),
                sircBtn("mute", "Tắt tiếng", RemoteButtonRole.MUTE, 0x10, 0x14),
                sircBtn("vol_up", "Âm lượng +", RemoteButtonRole.VOL_UP, 0x10, 0x12),
                sircBtn("vol_down", "Âm lượng -", RemoteButtonRole.VOL_DOWN, 0x10, 0x13),
                sircBtn("input", "Nguồn vào", RemoteButtonRole.INPUT, 0x10, 0x25),
                sircBtn("play", "Phát / Dừng", RemoteButtonRole.PLAY_PAUSE, 0x10, 0x32),
                sircBtn("prev", "Bài trước", RemoteButtonRole.PREV, 0x10, 0x30),
                sircBtn("next", "Bài sau", RemoteButtonRole.NEXT, 0x10, 0x31),
                sircBtn("bt", "Bluetooth", RemoteButtonRole.BLUETOOTH, 0x10, 0x5E)
            ))
        )),
        audioNecBrand("Samsung Soundbar", true, listOf("samsung", "hw"), 0x07, useSamsung32 = true),
        audioNecBrand("LG Soundbar", true, listOf("lg", "sn", "sp"), 0x04),
        audioNecBrand("JBL Bar / PartyBox", true, listOf("jbl", "harman"), 0x00),
        audioNecBrand("Paramax / Arirang / Dalton", true, listOf("paramax", "arirang", "dalton", "nanomax", "karaoke", "loa keo"), 0x00),
        audioNecBrand("Edifier / Microlab", true, listOf("edifier", "microlab"), 0x08),
        audioNecBrand("Yamaha / Bose / Denon", false, listOf("yamaha", "bose", "denon", "onkyo"), 0x7A)
    )

    private fun audioNecBrand(name: String, popular: Boolean, aliases: List<String>, addr: Int, useSamsung32: Boolean = false): BrandEntry {
        val slug = slugify(name)
        val proto = if (useSamsung32) IrProtocolType.SAMSUNG32 else IrProtocolType.NEC
        fun btn(id: String, label: String, role: RemoteButtonRole, cmd: Int) =
            RemoteButton(id, label, role, IrSignalSpec(proto, addr.toLong(), cmd.toLong()))
        return BrandEntry(
            name = name,
            aliases = aliases,
            isPopularInVietnam = popular,
            category = DeviceCategory.AUDIO,
            profiles = listOf(
                RemoteProfile(
                    id = "audio_${slug}_1",
                    category = DeviceCategory.AUDIO,
                    brand = name,
                    modelLabelVi = "$name (Chuẩn ${proto.name})",
                    codeIndex = 1,
                    buttons = listOf(
                        btn("power", "Nguồn", RemoteButtonRole.POWER, if (useSamsung32) 0x02 else 0x08),
                        btn("mute", "Tắt tiếng", RemoteButtonRole.MUTE, if (useSamsung32) 0x0F else 0x09),
                        btn("vol_up", "Âm lượng +", RemoteButtonRole.VOL_UP, if (useSamsung32) 0x07 else 0x02),
                        btn("vol_down", "Âm lượng -", RemoteButtonRole.VOL_DOWN, if (useSamsung32) 0x0B else 0x03),
                        btn("input", "Nguồn vào", RemoteButtonRole.INPUT, if (useSamsung32) 0x01 else 0x0B),
                        btn("bt", "Bluetooth", RemoteButtonRole.BLUETOOTH, 0x16),
                        btn("bass_up", "Bass +", RemoteButtonRole.BASS_UP, 0x18),
                        btn("bass_down", "Bass -", RemoteButtonRole.BASS_DOWN, 0x19),
                        btn("play", "Phát / Dừng", RemoteButtonRole.PLAY_PAUSE, 0x47),
                        btn("prev", "Bài trước", RemoteButtonRole.PREV, 0x45),
                        btn("next", "Bài sau", RemoteButtonRole.NEXT, 0x48)
                    )
                )
            )
        )
    }

    // =========================================================================
    // 6. MÁY CHIẾU (PROJECTORS)
    // =========================================================================
    private fun buildProjectorBrands(): List<BrandEntry> = listOf(
        projectorBrand("Epson", true, listOf("epson", "eb"), 0x83, power = 0x90, input = 0x91, volUp = 0x96, volDown = 0x97),
        projectorBrand("BenQ", true, listOf("benq"), 0x00, power = 0x02, input = 0x04, volUp = 0x0A, volDown = 0x0B),
        projectorBrand("Wanbo / Xiaomi Projector", true, listOf("wanbo", "xiaomi", "beecube"), 0xDF, power = 0x40, input = 0x0E, volUp = 0x09, volDown = 0x0B),
        projectorBrand("Optoma / ViewSonic", false, listOf("optoma", "viewsonic", "acer"), 0x32, power = 0x02, input = 0x08, volUp = 0x0C, volDown = 0x0D),
        projectorBrand("Sony / Panasonic Projector", false, listOf("sony", "panasonic"), 0x01, power = 0x15, input = 0x25, volUp = 0x12, volDown = 0x13)
    )

    private fun projectorBrand(name: String, popular: Boolean, aliases: List<String>, addr: Int, power: Int, input: Int, volUp: Int, volDown: Int): BrandEntry {
        val slug = slugify(name)
        return BrandEntry(
            name = name,
            aliases = aliases,
            isPopularInVietnam = popular,
            category = DeviceCategory.PROJECTOR,
            profiles = listOf(
                RemoteProfile(
                    id = "proj_${slug}_1",
                    category = DeviceCategory.PROJECTOR,
                    brand = name,
                    modelLabelVi = "$name (NEC Chuẩn)",
                    codeIndex = 1,
                    buttons = listOf(
                        necBtn("power", "Nguồn", RemoteButtonRole.POWER, addr, power),
                        necBtn("input", "Nguồn HDMI/VGA", RemoteButtonRole.INPUT, addr, input),
                        necBtn("mute", "Tắt tiếng", RemoteButtonRole.MUTE, addr, 0x0F),
                        necBtn("freeze", "Dừng hình", RemoteButtonRole.FREEZE, addr, 0x18),
                        necBtn("vol_up", "Âm lượng +", RemoteButtonRole.VOL_UP, addr, volUp),
                        necBtn("vol_down", "Âm lượng -", RemoteButtonRole.VOL_DOWN, addr, volDown),
                        necBtn("up", "Lên", RemoteButtonRole.UP, addr, 0x40),
                        necBtn("down", "Xuống", RemoteButtonRole.DOWN, addr, 0x41),
                        necBtn("left", "Trái", RemoteButtonRole.LEFT, addr, 0x07),
                        necBtn("right", "Phải", RemoteButtonRole.RIGHT, addr, 0x06),
                        necBtn("ok", "OK", RemoteButtonRole.OK, addr, 0x44),
                        necBtn("menu", "Menu", RemoteButtonRole.MENU, addr, 0x43),
                        necBtn("back", "Quay lại", RemoteButtonRole.BACK, addr, 0x28),
                        necBtn("ks_up", "Chỉnh góc +", RemoteButtonRole.KEYSTONE_UP, addr, 0x52),
                        necBtn("ks_down", "Chỉnh góc -", RemoteButtonRole.KEYSTONE_DOWN, addr, 0x53)
                    )
                )
            )
        )
    }

    // =========================================================================
    // 7. ĐÈN LED RGB / ĐÈN NĂNG LƯỢNG MẶT TRỜI / ĐÈN TRẦN IR
    // =========================================================================
    private fun buildLightBrands(): List<BrandEntry> = listOf(
        BrandEntry(
            name = "Đèn LED dây RGB (24/44 phím)",
            aliases = listOf("led", "rgb", "24 phim", "44 phim", "den day"),
            isPopularInVietnam = true,
            category = DeviceCategory.LIGHT,
            profiles = listOf(
                RemoteProfile(
                    id = "light_rgb24_1",
                    category = DeviceCategory.LIGHT,
                    brand = "Đèn LED dây RGB (24/44 phím)",
                    modelLabelVi = "LED RGB 24/44 Phím Phổ Thông (NEC 0x00)",
                    codeIndex = 1,
                    buttons = listOf(
                        necBtn("on", "Bật đèn", RemoteButtonRole.POWER, 0x00, 0x03),
                        necBtn("off", "Tắt đèn", RemoteButtonRole.EXIT, 0x00, 0x02),
                        necBtn("bright_up", "Tăng sáng", RemoteButtonRole.BRIGHT_UP, 0x00, 0x00),
                        necBtn("bright_down", "Giảm sáng", RemoteButtonRole.BRIGHT_DOWN, 0x00, 0x01),
                        necBtn("red", "Đỏ (R)", RemoteButtonRole.COLOR_RED, 0x00, 0x04),
                        necBtn("green", "Xanh lá (G)", RemoteButtonRole.COLOR_GREEN, 0x00, 0x05),
                        necBtn("blue", "Xanh dương (B)", RemoteButtonRole.COLOR_BLUE, 0x00, 0x06),
                        necBtn("white", "Trắng (W)", RemoteButtonRole.COLOR_WHITE, 0x00, 0x07),
                        necBtn("flash", "Nhấp nháy", RemoteButtonRole.EFFECT_FLASH, 0x00, 0x0B),
                        necBtn("strobe", "Chớp nhanh", RemoteButtonRole.EFFECT_STROBE, 0x00, 0x0F),
                        necBtn("fade", "Đổi màu dịu", RemoteButtonRole.EFFECT_FADE, 0x00, 0x13),
                        necBtn("smooth", "Chuyển mượt", RemoteButtonRole.EFFECT_SMOOTH, 0x00, 0x17)
                    )
                ),
                RemoteProfile(
                    id = "light_rgb24_2",
                    category = DeviceCategory.LIGHT,
                    brand = "Đèn LED dây RGB (24/44 phím)",
                    modelLabelVi = "LED RGB Mã phụ (NEC Ext 0xEF00)",
                    codeIndex = 2,
                    buttons = listOf(
                        necExtBtn("on", "Bật đèn", RemoteButtonRole.POWER, 0xEF00, 0x03),
                        necExtBtn("off", "Tắt đèn", RemoteButtonRole.EXIT, 0xEF00, 0x02),
                        necExtBtn("bright_up", "Tăng sáng", RemoteButtonRole.BRIGHT_UP, 0xEF00, 0x00),
                        necExtBtn("bright_down", "Giảm sáng", RemoteButtonRole.BRIGHT_DOWN, 0xEF00, 0x01),
                        necExtBtn("red", "Đỏ (R)", RemoteButtonRole.COLOR_RED, 0xEF00, 0x04),
                        necExtBtn("green", "Xanh lá (G)", RemoteButtonRole.COLOR_GREEN, 0xEF00, 0x05),
                        necExtBtn("blue", "Xanh dương (B)", RemoteButtonRole.COLOR_BLUE, 0xEF00, 0x06),
                        necExtBtn("white", "Trắng (W)", RemoteButtonRole.COLOR_WHITE, 0xEF00, 0x07)
                    )
                )
            )
        ),
        BrandEntry(
            name = "Đèn năng lượng mặt trời (Solar)",
            aliases = listOf("solar", "nang luong mat troi", "jindian", "jd"),
            isPopularInVietnam = true,
            category = DeviceCategory.LIGHT,
            profiles = listOf(
                RemoteProfile(
                    id = "light_solar_1",
                    category = DeviceCategory.LIGHT,
                    brand = "Đèn năng lượng mặt trời (Solar)",
                    modelLabelVi = "Đèn Solar Jindian / Phổ thông (NEC 0x00)",
                    codeIndex = 1,
                    buttons = listOf(
                        necBtn("on", "Bật (ON)", RemoteButtonRole.POWER, 0x00, 0x45),
                        necBtn("off", "Tắt (OFF)", RemoteButtonRole.EXIT, 0x00, 0x47),
                        necBtn("auto", "Tự động (AUTO)", RemoteButtonRole.MODE, 0x00, 0x46),
                        necBtn("bright_up", "Sáng 100%", RemoteButtonRole.BRIGHT_UP, 0x00, 0x40),
                        necBtn("bright_down", "Sáng 50%", RemoteButtonRole.BRIGHT_DOWN, 0x00, 0x19),
                        necBtn("h3", "Hẹn 3 Giờ", RemoteButtonRole.TIMER, 0x00, 0x0C),
                        necBtn("h5", "Hẹn 5 Giờ", RemoteButtonRole.SLEEP, 0x00, 0x18),
                        necBtn("h8", "Hẹn 8 Giờ", RemoteButtonRole.INFO, 0x00, 0x5E)
                    )
                )
            )
        ),
        BrandEntry(
            name = "Đèn trần / Quạt trần IR (Rạng Đông / MPE / Yeelight)",
            aliases = listOf("rang dong", "mpe", "yeelight", "den tran"),
            isPopularInVietnam = true,
            category = DeviceCategory.LIGHT,
            profiles = listOf(
                RemoteProfile(
                    id = "light_ceiling_1",
                    category = DeviceCategory.LIGHT,
                    brand = "Đèn trần / Quạt trần IR (Rạng Đông / MPE / Yeelight)",
                    modelLabelVi = "Đèn trần đổi 3 màu IR (NEC 0x00)",
                    codeIndex = 1,
                    buttons = listOf(
                        necBtn("power", "Bật / Tắt", RemoteButtonRole.POWER, 0x00, 0x12),
                        necBtn("bright_up", "Tăng sáng", RemoteButtonRole.BRIGHT_UP, 0x00, 0x09),
                        necBtn("bright_down", "Giảm sáng", RemoteButtonRole.BRIGHT_DOWN, 0x00, 0x1D),
                        necBtn("mode", "Đổi màu Trắng/Vàng", RemoteButtonRole.MODE, 0x00, 0x1C),
                        necBtn("sleep", "Đèn ngủ", RemoteButtonRole.SLEEP, 0x00, 0x15),
                        necBtn("timer", "Hẹn giờ 30p", RemoteButtonRole.TIMER, 0x00, 0x16)
                    )
                )
            )
        )
    )

    // =========================================================================
    // 8. MÁY ẢNH (CAMERAS) — CHỤP ẢNH TỪ XA CHÍNH XÁC
    // =========================================================================
    private fun buildCameraBrands(): List<BrandEntry> = listOf(
        BrandEntry("Canon (EOS RC-6)", listOf("canon", "eos", "rc6"), true, DeviceCategory.CAMERA, listOf(
            RemoteProfile("cam_canon_1", DeviceCategory.CAMERA, "Canon (EOS RC-6)", "Canon RC-6 (32.7kHz Chuẩn)", 1, buttons = listOf(
                RemoteButton("shutter", "Chụp ngay", RemoteButtonRole.SHUTTER,
                    IrSignalSpec(IrProtocolType.RAW, rawFrequencyHz = 32700, rawPatternUs = intArrayOf(500, 7330, 500))),
                RemoteButton("shutter_2s", "Hẹn 2 giây", RemoteButtonRole.SHUTTER_2S,
                    IrSignalSpec(IrProtocolType.RAW, rawFrequencyHz = 32700, rawPatternUs = intArrayOf(500, 5360, 500)))
            ))
        )),
        BrandEntry("Nikon (ML-L3)", listOf("nikon", "mll3", "dslr"), true, DeviceCategory.CAMERA, listOf(
            RemoteProfile("cam_nikon_1", DeviceCategory.CAMERA, "Nikon (ML-L3)", "Nikon ML-L3 (38.4kHz Chuẩn)", 1, buttons = listOf(
                RemoteButton("shutter", "Chụp ảnh", RemoteButtonRole.SHUTTER,
                    IrSignalSpec(
                        IrProtocolType.RAW,
                        rawFrequencyHz = 38400,
                        rawPatternUs = intArrayOf(2000, 27830, 390, 1580, 410, 3580, 400, 63200, 2000, 27830, 390, 1580, 410, 3580, 400)
                    ))
            ))
        )),
        BrandEntry("Sony Alpha (RMT-DSLR1)", listOf("sony", "alpha", "nex", "a6000", "a7"), true, DeviceCategory.CAMERA, listOf(
            RemoteProfile("cam_sony_1", DeviceCategory.CAMERA, "Sony Alpha (RMT-DSLR1)", "Sony RMT-DSLR1 (SIRC-20 40kHz)", 1, buttons = listOf(
                RemoteButton("shutter", "Chụp ngay", RemoteButtonRole.SHUTTER,
                    IrSignalSpec(IrProtocolType.SONY_SIRC20, address = 0x1E3A, command = 0x2D, repeatCount = 3)),
                RemoteButton("shutter_2s", "Hẹn 2 giây", RemoteButtonRole.SHUTTER_2S,
                    IrSignalSpec(IrProtocolType.SONY_SIRC20, address = 0x1E3A, command = 0x37, repeatCount = 3)),
                RemoteButton("record", "Quay Video", RemoteButtonRole.RECORD,
                    IrSignalSpec(IrProtocolType.SONY_SIRC20, address = 0x1E3A, command = 0x48, repeatCount = 3))
            ))
        )),
        BrandEntry("Pentax / Fujifilm", listOf("pentax", "fujifilm", "fuji"), false, DeviceCategory.CAMERA, listOf(
            RemoteProfile("cam_pentax_1", DeviceCategory.CAMERA, "Pentax / Fujifilm", "Pentax Remote F (38kHz)", 1, buttons = listOf(
                RemoteButton("shutter", "Chụp ảnh", RemoteButtonRole.SHUTTER,
                    IrSignalSpec(
                        IrProtocolType.RAW,
                        rawFrequencyHz = 38000,
                        rawPatternUs = intArrayOf(13000, 3000, 1000, 1000, 1000, 1000, 1000, 1000, 1000, 1000, 1000, 1000, 1000, 1000, 1000)
                    ))
            ))
        ))
    )

    // =========================================================================
    // TV BUTTON BUILDERS (EXACT VERIFIED HEX MAPS)
    // =========================================================================
    private fun samsungTvButtons(addr: Int): List<RemoteButton> {
        fun s(id: String, label: String, role: RemoteButtonRole, cmd: Int) =
            RemoteButton(id, label, role, IrSignalSpec(IrProtocolType.SAMSUNG32, addr.toLong(), cmd.toLong()))
        return listOf(
            s("power", "Nguồn", RemoteButtonRole.POWER, 0x02),
            s("input", "Nguồn vào", RemoteButtonRole.INPUT, 0x01),
            s("mute", "Tắt tiếng", RemoteButtonRole.MUTE, 0x0F),
            s("vol_up", "Âm lượng +", RemoteButtonRole.VOL_UP, 0x07),
            s("vol_down", "Âm lượng -", RemoteButtonRole.VOL_DOWN, 0x0B),
            s("ch_up", "Kênh +", RemoteButtonRole.CH_UP, 0x12),
            s("ch_down", "Kênh -", RemoteButtonRole.CH_DOWN, 0x10),
            s("up", "Lên", RemoteButtonRole.UP, 0x60),
            s("down", "Xuống", RemoteButtonRole.DOWN, 0x61),
            s("left", "Trái", RemoteButtonRole.LEFT, 0x65),
            s("right", "Phải", RemoteButtonRole.RIGHT, 0x62),
            s("ok", "OK", RemoteButtonRole.OK, 0x68),
            s("home", "Smart Hub", RemoteButtonRole.HOME, 0x79),
            s("back", "Quay lại", RemoteButtonRole.BACK, 0x58),
            s("menu", "Menu", RemoteButtonRole.MENU, 0x1A),
            s("exit", "Thoát", RemoteButtonRole.EXIT, 0x2D),
            s("info", "Thông tin", RemoteButtonRole.INFO, 0x1F),
            s("play", "Phát / Dừng", RemoteButtonRole.PLAY_PAUSE, 0x47),
            s("rew", "Tua lại", RemoteButtonRole.REWIND, 0x45),
            s("ff", "Tua tới", RemoteButtonRole.FAST_FORWARD, 0x48),
            s("n1", "1", RemoteButtonRole.NUM_1, 0x04),
            s("n2", "2", RemoteButtonRole.NUM_2, 0x05),
            s("n3", "3", RemoteButtonRole.NUM_3, 0x06),
            s("n4", "4", RemoteButtonRole.NUM_4, 0x08),
            s("n5", "5", RemoteButtonRole.NUM_5, 0x09),
            s("n6", "6", RemoteButtonRole.NUM_6, 0x0A),
            s("n7", "7", RemoteButtonRole.NUM_7, 0x0C),
            s("n8", "8", RemoteButtonRole.NUM_8, 0x0D),
            s("n9", "9", RemoteButtonRole.NUM_9, 0x0E),
            s("n0", "0", RemoteButtonRole.NUM_0, 0x11)
        )
    }

    private fun lgTvButtons(addr: Int): List<RemoteButton> = listOf(
        necBtn("power", "Nguồn", RemoteButtonRole.POWER, addr, 0x08),
        necBtn("input", "Nguồn vào", RemoteButtonRole.INPUT, addr, 0x0B),
        necBtn("mute", "Tắt tiếng", RemoteButtonRole.MUTE, addr, 0x09),
        necBtn("vol_up", "Âm lượng +", RemoteButtonRole.VOL_UP, addr, 0x02),
        necBtn("vol_down", "Âm lượng -", RemoteButtonRole.VOL_DOWN, addr, 0x03),
        necBtn("ch_up", "Kênh +", RemoteButtonRole.CH_UP, addr, 0x00),
        necBtn("ch_down", "Kênh -", RemoteButtonRole.CH_DOWN, addr, 0x01),
        necBtn("up", "Lên", RemoteButtonRole.UP, addr, 0x40),
        necBtn("down", "Xuống", RemoteButtonRole.DOWN, addr, 0x41),
        necBtn("left", "Trái", RemoteButtonRole.LEFT, addr, 0x07),
        necBtn("right", "Phải", RemoteButtonRole.RIGHT, addr, 0x06),
        necBtn("ok", "OK", RemoteButtonRole.OK, addr, 0x44),
        necBtn("home", "Trang chủ", RemoteButtonRole.HOME, addr, 0x7C),
        necBtn("back", "Quay lại", RemoteButtonRole.BACK, addr, 0x28),
        necBtn("menu", "Cài đặt", RemoteButtonRole.MENU, addr, 0x43),
        necBtn("exit", "Thoát", RemoteButtonRole.EXIT, addr, 0x5B),
        necBtn("info", "Thông tin", RemoteButtonRole.INFO, addr, 0xAA),
        necBtn("play", "Phát / Dừng", RemoteButtonRole.PLAY_PAUSE, addr, 0xB0),
        necBtn("rew", "Tua lại", RemoteButtonRole.REWIND, addr, 0x8F),
        necBtn("ff", "Tua tới", RemoteButtonRole.FAST_FORWARD, addr, 0x8E),
        necBtn("n1", "1", RemoteButtonRole.NUM_1, addr, 0x11),
        necBtn("n2", "2", RemoteButtonRole.NUM_2, addr, 0x12),
        necBtn("n3", "3", RemoteButtonRole.NUM_3, addr, 0x13),
        necBtn("n4", "4", RemoteButtonRole.NUM_4, addr, 0x14),
        necBtn("n5", "5", RemoteButtonRole.NUM_5, addr, 0x15),
        necBtn("n6", "6", RemoteButtonRole.NUM_6, addr, 0x16),
        necBtn("n7", "7", RemoteButtonRole.NUM_7, addr, 0x17),
        necBtn("n8", "8", RemoteButtonRole.NUM_8, addr, 0x18),
        necBtn("n9", "9", RemoteButtonRole.NUM_9, addr, 0x19),
        necBtn("n0", "0", RemoteButtonRole.NUM_0, addr, 0x10)
    )

    private fun sonyTvButtons(): List<RemoteButton> = listOf(
        sircBtn("power", "Nguồn", RemoteButtonRole.POWER, 0x01, 0x15),
        sircBtn("input", "Nguồn vào", RemoteButtonRole.INPUT, 0x01, 0x25),
        sircBtn("mute", "Tắt tiếng", RemoteButtonRole.MUTE, 0x01, 0x14),
        sircBtn("vol_up", "Âm lượng +", RemoteButtonRole.VOL_UP, 0x01, 0x12),
        sircBtn("vol_down", "Âm lượng -", RemoteButtonRole.VOL_DOWN, 0x01, 0x13),
        sircBtn("ch_up", "Kênh +", RemoteButtonRole.CH_UP, 0x01, 0x10),
        sircBtn("ch_down", "Kênh -", RemoteButtonRole.CH_DOWN, 0x01, 0x11),
        sircBtn("up", "Lên", RemoteButtonRole.UP, 0x01, 0x74),
        sircBtn("down", "Xuống", RemoteButtonRole.DOWN, 0x01, 0x75),
        sircBtn("left", "Trái", RemoteButtonRole.LEFT, 0x01, 0x34),
        sircBtn("right", "Phải", RemoteButtonRole.RIGHT, 0x01, 0x33),
        sircBtn("ok", "OK", RemoteButtonRole.OK, 0x01, 0x65),
        sircBtn("home", "Home", RemoteButtonRole.HOME, 0x01, 0x60),
        sircBtn("back", "Quay lại", RemoteButtonRole.BACK, 0x01, 0x62),
        sircBtn("menu", "Menu", RemoteButtonRole.MENU, 0x01, 0x60),
        sircBtn("exit", "Thoát", RemoteButtonRole.EXIT, 0x01, 0x63),
        sircBtn("info", "Thông tin", RemoteButtonRole.INFO, 0x01, 0x3A),
        sircBtn("n1", "1", RemoteButtonRole.NUM_1, 0x01, 0x00),
        sircBtn("n2", "2", RemoteButtonRole.NUM_2, 0x01, 0x01),
        sircBtn("n3", "3", RemoteButtonRole.NUM_3, 0x01, 0x02),
        sircBtn("n4", "4", RemoteButtonRole.NUM_4, 0x01, 0x03),
        sircBtn("n5", "5", RemoteButtonRole.NUM_5, 0x01, 0x04),
        sircBtn("n6", "6", RemoteButtonRole.NUM_6, 0x01, 0x05),
        sircBtn("n7", "7", RemoteButtonRole.NUM_7, 0x01, 0x06),
        sircBtn("n8", "8", RemoteButtonRole.NUM_8, 0x01, 0x07),
        sircBtn("n9", "9", RemoteButtonRole.NUM_9, 0x01, 0x08),
        sircBtn("n0", "0", RemoteButtonRole.NUM_0, 0x01, 0x09)
    )

    private fun xiaomiTvButtons(addr: Int, extended: Boolean): List<RemoteButton> {
        fun b(id: String, label: String, role: RemoteButtonRole, cmd: Int) =
            if (extended) necExtBtn(id, label, role, addr, cmd) else necBtn(id, label, role, addr, cmd)
        return listOf(
            b("power", "Nguồn", RemoteButtonRole.POWER, 0x40),
            b("input", "Nguồn vào", RemoteButtonRole.INPUT, 0x0E),
            b("mute", "Tắt tiếng", RemoteButtonRole.MUTE, 0x0A),
            b("vol_up", "Âm lượng +", RemoteButtonRole.VOL_UP, 0x09),
            b("vol_down", "Âm lượng -", RemoteButtonRole.VOL_DOWN, 0x0B),
            b("ch_up", "Kênh +", RemoteButtonRole.CH_UP, 0x0C),
            b("ch_down", "Kênh -", RemoteButtonRole.CH_DOWN, 0x0D),
            b("up", "Lên", RemoteButtonRole.UP, 0x1A),
            b("down", "Xuống", RemoteButtonRole.DOWN, 0x1B),
            b("left", "Trái", RemoteButtonRole.LEFT, 0x1C),
            b("right", "Phải", RemoteButtonRole.RIGHT, 0x1D),
            b("ok", "OK", RemoteButtonRole.OK, 0x1E),
            b("home", "Trang chủ", RemoteButtonRole.HOME, 0x03),
            b("back", "Quay lại", RemoteButtonRole.BACK, 0x04),
            b("menu", "Menu", RemoteButtonRole.MENU, 0x05),
            b("exit", "Thoát", RemoteButtonRole.EXIT, 0x06)
        )
    }

    private fun tclTvButtons(addr: Int): List<RemoteButton> =
        genericNecTvButtons(addr, power = 0x0F, volUp = 0x10, volDown = 0x11, chUp = 0x12, chDown = 0x13)

    private fun toshibaTvButtons(): List<RemoteButton> = listOf(
        necBtn("power", "Nguồn", RemoteButtonRole.POWER, 0x40, 0x12),
        necBtn("input", "Nguồn vào", RemoteButtonRole.INPUT, 0x40, 0x0F),
        necBtn("mute", "Tắt tiếng", RemoteButtonRole.MUTE, 0x40, 0x10),
        necBtn("vol_up", "Âm lượng +", RemoteButtonRole.VOL_UP, 0x40, 0x1A),
        necBtn("vol_down", "Âm lượng -", RemoteButtonRole.VOL_DOWN, 0x40, 0x1E),
        necBtn("ch_up", "Kênh +", RemoteButtonRole.CH_UP, 0x40, 0x1B),
        necBtn("ch_down", "Kênh -", RemoteButtonRole.CH_DOWN, 0x40, 0x1F),
        necBtn("up", "Lên", RemoteButtonRole.UP, 0x40, 0x19),
        necBtn("down", "Xuống", RemoteButtonRole.DOWN, 0x40, 0x1D),
        necBtn("left", "Trái", RemoteButtonRole.LEFT, 0x40, 0x42),
        necBtn("right", "Phải", RemoteButtonRole.RIGHT, 0x40, 0x40),
        necBtn("ok", "OK", RemoteButtonRole.OK, 0x40, 0x21),
        necBtn("home", "Trang chủ", RemoteButtonRole.HOME, 0x40, 0x5B),
        necBtn("back", "Quay lại", RemoteButtonRole.BACK, 0x40, 0x43),
        necBtn("menu", "Menu", RemoteButtonRole.MENU, 0x40, 0x5B),
        necBtn("exit", "Thoát", RemoteButtonRole.EXIT, 0x40, 0x54),
        necBtn("n1", "1", RemoteButtonRole.NUM_1, 0x40, 0x01),
        necBtn("n2", "2", RemoteButtonRole.NUM_2, 0x40, 0x02),
        necBtn("n3", "3", RemoteButtonRole.NUM_3, 0x40, 0x03),
        necBtn("n4", "4", RemoteButtonRole.NUM_4, 0x40, 0x04),
        necBtn("n5", "5", RemoteButtonRole.NUM_5, 0x40, 0x05),
        necBtn("n6", "6", RemoteButtonRole.NUM_6, 0x40, 0x06),
        necBtn("n7", "7", RemoteButtonRole.NUM_7, 0x40, 0x07),
        necBtn("n8", "8", RemoteButtonRole.NUM_8, 0x40, 0x08),
        necBtn("n9", "9", RemoteButtonRole.NUM_9, 0x40, 0x09),
        necBtn("n0", "0", RemoteButtonRole.NUM_0, 0x40, 0x00)
    )

    private fun panasonicTvButtons(): List<RemoteButton> {
        fun p(id: String, label: String, role: RemoteButtonRole, cmd: Int) =
            RemoteButton(id, label, role, IrSignalSpec(IrProtocolType.KASEIKYO, address = 0x0080, command = cmd.toLong(), extra = 0x0220))
        return listOf(
            p("power", "Nguồn", RemoteButtonRole.POWER, 0x3D),
            p("input", "Nguồn vào", RemoteButtonRole.INPUT, 0x05),
            p("mute", "Tắt tiếng", RemoteButtonRole.MUTE, 0x32),
            p("vol_up", "Âm lượng +", RemoteButtonRole.VOL_UP, 0x20),
            p("vol_down", "Âm lượng -", RemoteButtonRole.VOL_DOWN, 0x21),
            p("ch_up", "Kênh +", RemoteButtonRole.CH_UP, 0x34),
            p("ch_down", "Kênh -", RemoteButtonRole.CH_DOWN, 0x35),
            p("up", "Lên", RemoteButtonRole.UP, 0x4A),
            p("down", "Xuống", RemoteButtonRole.DOWN, 0x4B),
            p("left", "Trái", RemoteButtonRole.LEFT, 0x4E),
            p("right", "Phải", RemoteButtonRole.RIGHT, 0x4F),
            p("ok", "OK", RemoteButtonRole.OK, 0x49),
            p("home", "Home", RemoteButtonRole.HOME, 0x4C),
            p("back", "Quay lại", RemoteButtonRole.BACK, 0xD4),
            p("menu", "Menu", RemoteButtonRole.MENU, 0x4C),
            p("exit", "Thoát", RemoteButtonRole.EXIT, 0xD3),
            p("n1", "1", RemoteButtonRole.NUM_1, 0x10),
            p("n2", "2", RemoteButtonRole.NUM_2, 0x11),
            p("n3", "3", RemoteButtonRole.NUM_3, 0x12),
            p("n4", "4", RemoteButtonRole.NUM_4, 0x13),
            p("n5", "5", RemoteButtonRole.NUM_5, 0x14),
            p("n6", "6", RemoteButtonRole.NUM_6, 0x15),
            p("n7", "7", RemoteButtonRole.NUM_7, 0x16),
            p("n8", "8", RemoteButtonRole.NUM_8, 0x17),
            p("n9", "9", RemoteButtonRole.NUM_9, 0x18),
            p("n0", "0", RemoteButtonRole.NUM_0, 0x19)
        )
    }

    private fun sharpTvButtons(): List<RemoteButton> {
        fun sh(id: String, label: String, role: RemoteButtonRole, cmd: Int) =
            RemoteButton(id, label, role, IrSignalSpec(IrProtocolType.SHARP, address = 0x01, command = cmd.toLong()))
        return listOf(
            sh("power", "Nguồn", RemoteButtonRole.POWER, 0x16),
            sh("input", "Nguồn vào", RemoteButtonRole.INPUT, 0x13),
            sh("mute", "Tắt tiếng", RemoteButtonRole.MUTE, 0x17),
            sh("vol_up", "Âm lượng +", RemoteButtonRole.VOL_UP, 0x14),
            sh("vol_down", "Âm lượng -", RemoteButtonRole.VOL_DOWN, 0x15),
            sh("ch_up", "Kênh +", RemoteButtonRole.CH_UP, 0x11),
            sh("ch_down", "Kênh -", RemoteButtonRole.CH_DOWN, 0x12),
            sh("up", "Lên", RemoteButtonRole.UP, 0x57),
            sh("down", "Xuống", RemoteButtonRole.DOWN, 0x20),
            sh("left", "Trái", RemoteButtonRole.LEFT, 0xD7),
            sh("right", "Phải", RemoteButtonRole.RIGHT, 0xD8),
            sh("ok", "OK", RemoteButtonRole.OK, 0x52),
            sh("menu", "Menu", RemoteButtonRole.MENU, 0x4A),
            sh("back", "Quay lại", RemoteButtonRole.BACK, 0xE4),
            sh("n1", "1", RemoteButtonRole.NUM_1, 0x01),
            sh("n2", "2", RemoteButtonRole.NUM_2, 0x02),
            sh("n3", "3", RemoteButtonRole.NUM_3, 0x03),
            sh("n4", "4", RemoteButtonRole.NUM_4, 0x04),
            sh("n5", "5", RemoteButtonRole.NUM_5, 0x05),
            sh("n6", "6", RemoteButtonRole.NUM_6, 0x06),
            sh("n7", "7", RemoteButtonRole.NUM_7, 0x07),
            sh("n8", "8", RemoteButtonRole.NUM_8, 0x08),
            sh("n9", "9", RemoteButtonRole.NUM_9, 0x09),
            sh("n0", "0", RemoteButtonRole.NUM_0, 0x0A)
        )
    }

    private fun philipsTvButtons(useRc6: Boolean): List<RemoteButton> {
        val proto = if (useRc6) IrProtocolType.RC6 else IrProtocolType.RC5
        fun ph(id: String, label: String, role: RemoteButtonRole, cmd: Int) =
            RemoteButton(id, label, role, IrSignalSpec(proto, address = 0x00, command = cmd.toLong()))
        return listOf(
            ph("power", "Nguồn", RemoteButtonRole.POWER, 0x0C),
            ph("input", "Nguồn vào", RemoteButtonRole.INPUT, 0x38),
            ph("mute", "Tắt tiếng", RemoteButtonRole.MUTE, 0x0D),
            ph("vol_up", "Âm lượng +", RemoteButtonRole.VOL_UP, 0x10),
            ph("vol_down", "Âm lượng -", RemoteButtonRole.VOL_DOWN, 0x11),
            ph("ch_up", "Kênh +", RemoteButtonRole.CH_UP, 0x20),
            ph("ch_down", "Kênh -", RemoteButtonRole.CH_DOWN, 0x21),
            ph("up", "Lên", RemoteButtonRole.UP, 0x58),
            ph("down", "Xuống", RemoteButtonRole.DOWN, 0x59),
            ph("left", "Trái", RemoteButtonRole.LEFT, 0x5A),
            ph("right", "Phải", RemoteButtonRole.RIGHT, 0x5B),
            ph("ok", "OK", RemoteButtonRole.OK, 0x5C),
            ph("home", "Home", RemoteButtonRole.HOME, 0x54),
            ph("back", "Quay lại", RemoteButtonRole.BACK, 0x0A),
            ph("n1", "1", RemoteButtonRole.NUM_1, 0x01),
            ph("n2", "2", RemoteButtonRole.NUM_2, 0x02),
            ph("n3", "3", RemoteButtonRole.NUM_3, 0x03),
            ph("n4", "4", RemoteButtonRole.NUM_4, 0x04),
            ph("n5", "5", RemoteButtonRole.NUM_5, 0x05),
            ph("n6", "6", RemoteButtonRole.NUM_6, 0x06),
            ph("n7", "7", RemoteButtonRole.NUM_7, 0x07),
            ph("n8", "8", RemoteButtonRole.NUM_8, 0x08),
            ph("n9", "9", RemoteButtonRole.NUM_9, 0x09),
            ph("n0", "0", RemoteButtonRole.NUM_0, 0x00)
        )
    }

    private fun jvcTvButtons(): List<RemoteButton> {
        fun j(id: String, label: String, role: RemoteButtonRole, cmd: Int) =
            RemoteButton(id, label, role, IrSignalSpec(IrProtocolType.JVC, address = 0x03, command = cmd.toLong()))
        return listOf(
            j("power", "Nguồn", RemoteButtonRole.POWER, 0x17),
            j("input", "Nguồn vào", RemoteButtonRole.INPUT, 0x13),
            j("mute", "Tắt tiếng", RemoteButtonRole.MUTE, 0x1C),
            j("vol_up", "Âm lượng +", RemoteButtonRole.VOL_UP, 0x1E),
            j("vol_down", "Âm lượng -", RemoteButtonRole.VOL_DOWN, 0x1F),
            j("ch_up", "Kênh +", RemoteButtonRole.CH_UP, 0x19),
            j("ch_down", "Kênh -", RemoteButtonRole.CH_DOWN, 0x18),
            j("up", "Lên", RemoteButtonRole.UP, 0x19),
            j("down", "Xuống", RemoteButtonRole.DOWN, 0x18),
            j("left", "Trái", RemoteButtonRole.LEFT, 0x1F),
            j("right", "Phải", RemoteButtonRole.RIGHT, 0x1E),
            j("ok", "OK", RemoteButtonRole.OK, 0x2F),
            j("menu", "Menu", RemoteButtonRole.MENU, 0x2E)
        )
    }

    private fun genericNecTvButtons(
        addr: Int,
        power: Int,
        volUp: Int,
        volDown: Int,
        chUp: Int,
        chDown: Int
    ): List<RemoteButton> = listOf(
        necBtn("power", "Nguồn", RemoteButtonRole.POWER, addr, power),
        necBtn("input", "Nguồn vào", RemoteButtonRole.INPUT, addr, 0x0B),
        necBtn("mute", "Tắt tiếng", RemoteButtonRole.MUTE, addr, 0x09),
        necBtn("vol_up", "Âm lượng +", RemoteButtonRole.VOL_UP, addr, volUp),
        necBtn("vol_down", "Âm lượng -", RemoteButtonRole.VOL_DOWN, addr, volDown),
        necBtn("ch_up", "Kênh +", RemoteButtonRole.CH_UP, addr, chUp),
        necBtn("ch_down", "Kênh -", RemoteButtonRole.CH_DOWN, addr, chDown),
        necBtn("up", "Lên", RemoteButtonRole.UP, addr, 0x40),
        necBtn("down", "Xuống", RemoteButtonRole.DOWN, addr, 0x41),
        necBtn("left", "Trái", RemoteButtonRole.LEFT, addr, 0x07),
        necBtn("right", "Phải", RemoteButtonRole.RIGHT, addr, 0x06),
        necBtn("ok", "OK", RemoteButtonRole.OK, addr, 0x44),
        necBtn("home", "Trang chủ", RemoteButtonRole.HOME, addr, 0x03),
        necBtn("back", "Quay lại", RemoteButtonRole.BACK, addr, 0x04),
        necBtn("menu", "Menu", RemoteButtonRole.MENU, addr, 0x43),
        necBtn("exit", "Thoát", RemoteButtonRole.EXIT, addr, 0x5B),
        necBtn("n1", "1", RemoteButtonRole.NUM_1, addr, 0x01),
        necBtn("n2", "2", RemoteButtonRole.NUM_2, addr, 0x02),
        necBtn("n3", "3", RemoteButtonRole.NUM_3, addr, 0x03),
        necBtn("n4", "4", RemoteButtonRole.NUM_4, addr, 0x04),
        necBtn("n5", "5", RemoteButtonRole.NUM_5, addr, 0x05),
        necBtn("n6", "6", RemoteButtonRole.NUM_6, addr, 0x06),
        necBtn("n7", "7", RemoteButtonRole.NUM_7, addr, 0x07),
        necBtn("n8", "8", RemoteButtonRole.NUM_8, addr, 0x08),
        necBtn("n9", "9", RemoteButtonRole.NUM_9, addr, 0x09),
        necBtn("n0", "0", RemoteButtonRole.NUM_0, addr, 0x00)
    )

    private fun genericNecExtTvButtons(
        addr16: Int,
        power: Int,
        volUp: Int,
        volDown: Int,
        chUp: Int,
        chDown: Int
    ): List<RemoteButton> = listOf(
        necExtBtn("power", "Nguồn", RemoteButtonRole.POWER, addr16, power),
        necExtBtn("input", "Nguồn vào", RemoteButtonRole.INPUT, addr16, 0x0B),
        necExtBtn("mute", "Tắt tiếng", RemoteButtonRole.MUTE, addr16, 0x09),
        necExtBtn("vol_up", "Âm lượng +", RemoteButtonRole.VOL_UP, addr16, volUp),
        necExtBtn("vol_down", "Âm lượng -", RemoteButtonRole.VOL_DOWN, addr16, volDown),
        necExtBtn("ch_up", "Kênh +", RemoteButtonRole.CH_UP, addr16, chUp),
        necExtBtn("ch_down", "Kênh -", RemoteButtonRole.CH_DOWN, addr16, chDown),
        necExtBtn("up", "Lên", RemoteButtonRole.UP, addr16, 0x40),
        necExtBtn("down", "Xuống", RemoteButtonRole.DOWN, addr16, 0x41),
        necExtBtn("left", "Trái", RemoteButtonRole.LEFT, addr16, 0x07),
        necExtBtn("right", "Phải", RemoteButtonRole.RIGHT, addr16, 0x06),
        necExtBtn("ok", "OK", RemoteButtonRole.OK, addr16, 0x44),
        necExtBtn("home", "Trang chủ", RemoteButtonRole.HOME, addr16, 0x7C),
        necExtBtn("back", "Quay lại", RemoteButtonRole.BACK, addr16, 0x28),
        necExtBtn("menu", "Menu", RemoteButtonRole.MENU, addr16, 0x43)
    )

    private fun necBtn(id: String, label: String, role: RemoteButtonRole, addr: Int, cmd: Int) =
        RemoteButton(id, label, role, IrSignalSpec(IrProtocolType.NEC, addr.toLong(), cmd.toLong()))

    private fun necExtBtn(id: String, label: String, role: RemoteButtonRole, addr16: Int, cmd: Int) =
        RemoteButton(id, label, role, IrSignalSpec(IrProtocolType.NEC_EXT, addr16.toLong(), cmd.toLong()))

    private fun sircBtn(id: String, label: String, role: RemoteButtonRole, addr: Int, cmd: Int) =
        RemoteButton(id, label, role, IrSignalSpec(IrProtocolType.SONY_SIRC12, addr.toLong(), cmd.toLong(), repeatCount = 3))

    private fun slugify(text: String): String =
        text.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
}
