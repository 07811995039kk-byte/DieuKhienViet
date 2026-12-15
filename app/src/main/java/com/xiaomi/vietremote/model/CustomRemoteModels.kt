package com.xiaomi.vietremote.model

/**
 * Parses Flipper Zero `.ir` files as well as generic text snippets so users can
 * import community IR profiles (from Flipper-IRDB) for obscure appliances.
 */
object FlipperIrParser {

    fun parse(content: String): List<RemoteButton> {
        val result = mutableListOf<RemoteButton>()
        val lines = content.replace("\r\n", "\n").lines()
        var currentName: String? = null
        var currentType: String? = null
        var currentProtocol: String? = null
        var currentAddress: String? = null
        var currentCommand: String? = null
        var currentFrequency: Int = 38000
        var currentData: String? = null

        fun flush() {
            val name = currentName?.trim().orEmpty()
            if (name.isEmpty()) return
            val signal = buildSignal(
                type = currentType,
                protocol = currentProtocol,
                addressHex = currentAddress,
                commandHex = currentCommand,
                frequency = currentFrequency,
                rawData = currentData
            )
            if (signal != null) {
                val role = guessRole(name)
                result.add(
                    RemoteButton(
                        id = "flipper_${result.size}_${name.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                        labelVi = translateButtonName(name),
                        role = role,
                        signal = signal
                    )
                )
            }
            currentName = null
            currentType = null
            currentProtocol = null
            currentAddress = null
            currentCommand = null
            currentFrequency = 38000
            currentData = null
        }

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val sep = line.indexOf(':')
            if (sep <= 0) continue
            val key = line.substring(0, sep).trim().lowercase()
            val value = line.substring(sep + 1).trim()
            when (key) {
                "name" -> {
                    if (currentName != null) flush()
                    currentName = value
                }
                "type" -> currentType = value.lowercase()
                "protocol" -> currentProtocol = value
                "address" -> currentAddress = value
                "command" -> currentCommand = value
                "frequency" -> currentFrequency = value.toIntOrNull() ?: 38000
                "data" -> currentData = value
            }
        }
        flush()
        return result
    }

    private fun buildSignal(
        type: String?,
        protocol: String?,
        addressHex: String?,
        commandHex: String?,
        frequency: Int,
        rawData: String?
    ): IrSignalSpec? {
        if (type == "raw" && !rawData.isNullOrBlank()) {
            val timings = rawData.split(Regex("\\s+"))
                .mapNotNull { it.toIntOrNull() }
                .filter { it > 0 }
                .toIntArray()
            if (timings.size < 2) return null
            return IrSignalSpec(
                protocol = IrProtocolType.RAW,
                rawFrequencyHz = frequency.coerceIn(20000, 60000),
                rawPatternUs = timings
            )
        }

        val protoName = protocol?.trim()?.uppercase() ?: return null
        val addrBytes = parseFlipperHexBytes(addressHex.orEmpty())
        val cmdBytes = parseFlipperHexBytes(commandHex.orEmpty())
        val addrLe = bytesToLittleEndianLong(addrBytes)
        val cmdLe = bytesToLittleEndianLong(cmdBytes)

        return when {
            protoName == "NEC" || protoName == "NEC42" -> IrSignalSpec(
                protocol = IrProtocolType.NEC,
                address = addrLe and 0xFF,
                command = cmdLe and 0xFF
            )
            protoName == "NECEXT" || protoName == "NEC42EXT" -> IrSignalSpec(
                protocol = IrProtocolType.NEC_EXT,
                address = addrLe and 0xFFFF,
                command = cmdLe and 0xFFFF
            )
            protoName == "SAMSUNG32" -> IrSignalSpec(
                protocol = IrProtocolType.SAMSUNG32,
                address = addrLe and 0xFF,
                command = cmdLe and 0xFF
            )
            protoName == "SIRC" || protoName == "SIRC12" -> IrSignalSpec(
                protocol = IrProtocolType.SONY_SIRC12,
                address = addrLe and 0x1F,
                command = cmdLe and 0x7F,
                repeatCount = 3
            )
            protoName == "SIRC15" -> IrSignalSpec(
                protocol = IrProtocolType.SONY_SIRC15,
                address = addrLe and 0xFF,
                command = cmdLe and 0x7F,
                repeatCount = 3
            )
            protoName == "SIRC20" -> IrSignalSpec(
                protocol = IrProtocolType.SONY_SIRC20,
                address = addrLe and 0x1FFF,
                command = cmdLe and 0x7F,
                repeatCount = 3
            )
            protoName == "RC5" || protoName == "RC5X" -> IrSignalSpec(
                protocol = IrProtocolType.RC5,
                address = addrLe and 0x1F,
                command = cmdLe and 0x7F
            )
            protoName == "RC6" -> IrSignalSpec(
                protocol = IrProtocolType.RC6,
                address = addrLe and 0xFF,
                command = cmdLe and 0xFF
            )
            protoName == "KASEIKYO" -> IrSignalSpec(
                protocol = IrProtocolType.KASEIKYO,
                address = addrLe,
                command = cmdLe
            )
            else -> null
        }
    }

    private fun parseFlipperHexBytes(hex: String): List<Int> =
        hex.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .mapNotNull { it.toIntOrNull(16) }

    private fun bytesToLittleEndianLong(bytes: List<Int>): Long {
        var value = 0L
        bytes.take(4).forEachIndexed { idx, b ->
            value = value or ((b.toLong() and 0xFFL) shl (idx * 8))
        }
        return value
    }

    private fun guessRole(name: String): RemoteButtonRole {
        val n = name.lowercase()
        return when {
            n.contains("power") || n == "pwr" || n.contains("nguon") -> RemoteButtonRole.POWER
            n.contains("mute") -> RemoteButtonRole.MUTE
            n.contains("vol+") || n.contains("vol_up") || n.contains("volume_up") -> RemoteButtonRole.VOL_UP
            n.contains("vol-") || n.contains("vol_dn") || n.contains("vol_down") || n.contains("volume_down") -> RemoteButtonRole.VOL_DOWN
            n.contains("ch+") || n.contains("ch_up") || n.contains("ch_next") -> RemoteButtonRole.CH_UP
            n.contains("ch-") || n.contains("ch_dn") || n.contains("ch_prev") -> RemoteButtonRole.CH_DOWN
            n == "up" -> RemoteButtonRole.UP
            n == "down" -> RemoteButtonRole.DOWN
            n == "left" -> RemoteButtonRole.LEFT
            n == "right" -> RemoteButtonRole.RIGHT
            n == "ok" || n == "enter" || n == "select" -> RemoteButtonRole.OK
            n.contains("home") -> RemoteButtonRole.HOME
            n.contains("back") || n.contains("return") -> RemoteButtonRole.BACK
            n.contains("menu") -> RemoteButtonRole.MENU
            n.contains("source") || n.contains("input") || n.contains("hdmi") -> RemoteButtonRole.INPUT
            else -> RemoteButtonRole.CUSTOM
        }
    }

    private fun translateButtonName(name: String): String {
        return when (name.trim().lowercase()) {
            "power", "pwr" -> "Nguồn"
            "mute" -> "Tắt tiếng"
            "vol_up", "vol+", "volume_up" -> "Âm lượng +"
            "vol_dn", "vol-", "vol_down", "volume_down" -> "Âm lượng -"
            "ch_next", "ch_up", "ch+" -> "Kênh +"
            "ch_prev", "ch_dn", "ch-" -> "Kênh -"
            "up" -> "Lên"
            "down" -> "Xuống"
            "left" -> "Trái"
            "right" -> "Phải"
            "ok", "enter" -> "OK"
            "home" -> "Trang chủ"
            "back", "return" -> "Quay lại"
            "menu" -> "Menu"
            "source", "input" -> "Nguồn vào"
            else -> name.replace('_', ' ')
        }
    }
}
