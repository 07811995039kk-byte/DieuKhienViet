package com.xiaomi.vietremote.model

import java.util.UUID

enum class DeviceCategory(
    val id: String,
    val displayNameVi: String,
    val shortNameVi: String,
    val descriptionVi: String
) {
    AC("ac", "Điều hòa", "Điều hòa", "Daikin, Panasonic, LG, Casper, Gree, Midea, Mitsubishi..."),
    TV("tv", "Tivi", "Tivi", "Samsung, LG, Sony, Xiaomi, TCL, Casper, Sharp, Toshiba..."),
    FAN("fan", "Quạt điện", "Quạt", "Mitsubishi, Panasonic, Senko, Asia, Hatari, KDK, Xiaomi..."),
    STB("stb", "Đầu thu / TV Box", "TV Box", "Viettel TV360, FPT Play, MyTV, K+, VTVcab, Android Box..."),
    AUDIO("audio", "Loa / Amply", "Âm thanh", "Sony, JBL, Samsung, LG, Bose, Yamaha, Paramax, Arirang..."),
    PROJECTOR("projector", "Máy chiếu", "Máy chiếu", "Epson, BenQ, Sony, Panasonic, Optoma, Wanbo, Xiaomi..."),
    LIGHT("light", "Đèn LED / Quạt trần", "Đèn LED", "Đèn LED RGB 24/44 phím, Đèn trần IR, Đèn năng lượng mặt trời..."),
    CAMERA("camera", "Máy ảnh", "Máy ảnh", "Canon, Nikon, Sony, Fujifilm, Pentax..."),
    CUSTOM("custom", "Tự tạo / DIY", "Tự tạo", "Tự nhập mã Pronto Hex, NEC, Raw hoặc file Flipper .ir");

    companion object {
        fun fromId(id: String): DeviceCategory =
            entries.firstOrNull { it.id == id } ?: TV
    }
}

enum class IrProtocolType {
    NEC,
    NEC_EXT,
    SAMSUNG32,
    SONY_SIRC12,
    SONY_SIRC15,
    SONY_SIRC20,
    RC5,
    RC6,
    KASEIKYO,
    SHARP,
    JVC,
    PRONTO_HEX,
    RAW
}

data class IrSignalSpec(
    val protocol: IrProtocolType,
    val address: Long = 0L,
    val command: Long = 0L,
    val extra: Long = 0L,
    val prontoHex: String = "",
    val rawFrequencyHz: Int = 38000,
    val rawPatternUs: IntArray = intArrayOf(),
    val repeatCount: Int = 1
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is IrSignalSpec) return false
        return protocol == other.protocol &&
            address == other.address &&
            command == other.command &&
            extra == other.extra &&
            prontoHex == other.prontoHex &&
            rawFrequencyHz == other.rawFrequencyHz &&
            rawPatternUs.contentEquals(other.rawPatternUs) &&
            repeatCount == other.repeatCount
    }

    override fun hashCode(): Int {
        var result = protocol.hashCode()
        result = 31 * result + address.hashCode()
        result = 31 * result + command.hashCode()
        result = 31 * result + extra.hashCode()
        result = 31 * result + prontoHex.hashCode()
        result = 31 * result + rawFrequencyHz
        result = 31 * result + rawPatternUs.contentHashCode()
        result = 31 * result + repeatCount
        return result
    }
}

data class EncodedIrFrame(
    val frequencyHz: Int,
    val patternUs: IntArray,
    val summary: String = ""
) {
    val totalDurationMs: Double
        get() = patternUs.sum() / 1000.0

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EncodedIrFrame) return false
        return frequencyHz == other.frequencyHz &&
            patternUs.contentEquals(other.patternUs) &&
            summary == other.summary
    }

    override fun hashCode(): Int {
        var result = frequencyHz
        result = 31 * result + patternUs.contentHashCode()
        result = 31 * result + summary.hashCode()
        return result
    }
}

enum class RemoteButtonRole(val defaultLabelVi: String) {
    POWER("Nguồn"),
    MUTE("Tắt tiếng"),
    INPUT("Nguồn vào"),
    VOL_UP("Âm lượng +"),
    VOL_DOWN("Âm lượng -"),
    CH_UP("Kênh +"),
    CH_DOWN("Kênh -"),
    UP("Lên"),
    DOWN("Xuống"),
    LEFT("Trái"),
    RIGHT("Phải"),
    OK("OK"),
    HOME("Trang chủ"),
    BACK("Quay lại"),
    MENU("Menu"),
    EXIT("Thoát"),
    INFO("Thông tin"),
    PLAY_PAUSE("Phát / Dừng"),
    STOP("Dừng"),
    REWIND("Tua lại"),
    FAST_FORWARD("Tua tới"),
    PREV("Bài trước"),
    NEXT("Bài sau"),
    NUM_0("0"),
    NUM_1("1"),
    NUM_2("2"),
    NUM_3("3"),
    NUM_4("4"),
    NUM_5("5"),
    NUM_6("6"),
    NUM_7("7"),
    NUM_8("8"),
    NUM_9("9"),
    // Fan / Light / Camera / Extra
    SPEED("Tốc độ"),
    SPEED_UP("Gió +"),
    SPEED_DOWN("Gió -"),
    SWING("Đảo gió"),
    TIMER("Hẹn giờ"),
    MODE("Chế độ"),
    SLEEP("Ngủ"),
    ION("Lọc khí / Ion"),
    BRIGHT_UP("Sáng +"),
    BRIGHT_DOWN("Sáng -"),
    COLOR_RED("Đỏ"),
    COLOR_GREEN("Xanh lá"),
    COLOR_BLUE("Xanh dương"),
    COLOR_WHITE("Trắng"),
    EFFECT_FLASH("Nhấp nháy"),
    EFFECT_STROBE("Chớp nhanh"),
    EFFECT_FADE("Đổi màu dịu"),
    EFFECT_SMOOTH("Chuyển mượt"),
    SHUTTER("Chụp ảnh"),
    SHUTTER_2S("Hẹn 2 giây"),
    RECORD("Quay video"),
    FREEZE("Dừng hình"),
    KEYSTONE_UP("Chỉnh góc +"),
    KEYSTONE_DOWN("Chỉnh góc -"),
    BASS_UP("Bass +"),
    BASS_DOWN("Bass -"),
    BLUETOOTH("Bluetooth"),
    CUSTOM("Nút tùy chỉnh")
}

data class RemoteButton(
    val id: String,
    val labelVi: String,
    val role: RemoteButtonRole,
    val signal: IrSignalSpec
)

enum class AcProtocolFamily(
    val displayName: String,
    val minTemp: Int = 16,
    val maxTemp: Int = 30
) {
    DAIKIN_280("Daikin 280-bit (ARC433/452/470)", 18, 30),
    DAIKIN_152("Daikin 152-bit (ARC480)", 18, 30),
    PANASONIC_27("Panasonic 27-byte (DKE/NKE/RKR)", 16, 30),
    COOLIX_24("Coolix / Midea / Casper (24-bit)", 17, 30),
    MIDEA_48("Midea / Casper / Comfee (48-bit)", 17, 30),
    GREE_64("Gree / Tosot / OEM (64-bit)", 16, 30),
    LG_28_V2("LG DualCool / Inverter (28-bit LG2)", 16, 30),
    LG_28_V1("LG Tiêu chuẩn (28-bit LG1)", 16, 30),
    SAMSUNG_112("Samsung Inverter / WindFree (112-bit)", 16, 30),
    MITSUBISHI_HEAVY_152("Mitsubishi Heavy 152-bit (SRK-ZM/ZS/YYP)", 17, 31),
    MITSUBISHI_HEAVY_88("Mitsubishi Heavy 88-bit (SRK-ZJ/ZMP/YXP)", 17, 31),
    MITSUBISHI_144("Mitsubishi Electric 144-bit (Mr.Slim)", 16, 31),
    MITSUBISHI_112("Mitsubishi Electric 112-bit (MSY/MSZ)", 16, 31),
    TOSHIBA_72("Toshiba Inverter / RAS (72-bit)", 17, 30),
    SHARP_104("Sharp Plasmacluster (104-bit)", 16, 30),
    TCL_112("TCL / Electrolux / Reetech (112-bit)", 16, 31),
    HAIER_104("Haier / Aqua Inverter (104-bit)", 16, 30),
    FUJITSU_128("Fujitsu / General / Hitachi (128-bit)", 16, 30)
}

enum class AcMode(val displayNameVi: String, val shortNameVi: String) {
    COOL("Làm lạnh", "Lạnh"),
    DRY("Hút ẩm", "Khô"),
    FAN("Chỉ quạt", "Quạt"),
    AUTO("Tự động", "Auto"),
    HEAT("Sưởi ấm", "Sưởi");

    companion object {
        fun fromName(name: String): AcMode =
            entries.firstOrNull { it.name == name } ?: COOL
    }
}

enum class AcFanSpeed(val displayNameVi: String, val shortNameVi: String) {
    AUTO("Tự động", "Auto"),
    QUIET("Êm ái", "Êm"),
    LOW("Nhẹ", "Nhẹ"),
    MEDIUM("Vừa", "Vừa"),
    HIGH("Mạnh", "Mạnh");

    companion object {
        fun fromName(name: String): AcFanSpeed =
            entries.firstOrNull { it.name == name } ?: AUTO
    }
}

data class AcState(
    val power: Boolean = false,
    val temperatureC: Int = 25,
    val mode: AcMode = AcMode.COOL,
    val fanSpeed: AcFanSpeed = AcFanSpeed.AUTO,
    val swingVertical: Boolean = true,
    val swingHorizontal: Boolean = false,
    val turbo: Boolean = false,
    val sleep: Boolean = false,
    val eco: Boolean = false,
    val ledDisplay: Boolean = true,
    val timerHours: Int = 0 // 0 = off, 1..12 hours
)

data class RemoteProfile(
    val id: String,
    val category: DeviceCategory,
    val brand: String,
    val modelLabelVi: String,
    val codeIndex: Int,
    val acProtocol: AcProtocolFamily? = null,
    val buttons: List<RemoteButton> = emptyList(),
    val notesVi: String = ""
)

data class BrandEntry(
    val name: String,
    val aliases: List<String> = emptyList(),
    val isPopularInVietnam: Boolean = false,
    val category: DeviceCategory,
    val profiles: List<RemoteProfile>
)

data class SavedRemote(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val roomName: String = "Phòng khách",
    val category: DeviceCategory,
    val brand: String,
    val profileId: String,
    val isPinned: Boolean = false,
    val acState: AcState = AcState(),
    val customButtons: List<RemoteButton> = emptyList(),
    val lastUsedEpochMs: Long = System.currentTimeMillis()
)

data class IrTransmitLog(
    val timestampMs: Long,
    val deviceName: String,
    val actionLabel: String,
    val frequencyHz: Int,
    val pulseCount: Int,
    val summary: String,
    val simulated: Boolean
)
