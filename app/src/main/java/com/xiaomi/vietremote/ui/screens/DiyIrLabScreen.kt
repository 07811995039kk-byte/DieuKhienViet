package com.xiaomi.vietremote.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xiaomi.vietremote.model.IrProtocolType
import com.xiaomi.vietremote.model.IrSignalSpec
import com.xiaomi.vietremote.model.RemoteButton
import com.xiaomi.vietremote.model.RemoteButtonRole
import com.xiaomi.vietremote.ui.components.IrPulseIndicator
import com.xiaomi.vietremote.ui.components.SignalStatusBanner
import com.xiaomi.vietremote.viewmodel.RemoteUiState

private const val SAMPLE_FLIPPER_IR = """Filetype: IR signals file
Version: 1
# Ví dụ file .ir từ Flipper-IRDB (Tivi LG)
name: Power
type: parsed
protocol: NEC
address: 04 00 00 00
command: 08 00 00 00
#
name: Vol_up
type: parsed
protocol: NEC
address: 04 00 00 00
command: 02 00 00 00
#
name: Vol_dn
type: parsed
protocol: NEC
address: 04 00 00 00
command: 03 00 00 00
#
name: Mute
type: parsed
protocol: NEC
address: 04 00 00 00
command: 09 00 00 00"""

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiyIrLabScreen(
    uiState: RemoteUiState,
    onBack: () -> Unit,
    onSendRawSpec: (String, IrSignalSpec) -> Unit,
    onParseFlipper: (String) -> List<RemoteButton>,
    onSaveCustomRemote: (String, String, List<RemoteButton>) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    // Tab 0: Manual Code Builder
    var manualProtocol by remember { mutableStateOf(IrProtocolType.NEC) }
    var addrHex by remember { mutableStateOf("04") }
    var cmdHex by remember { mutableStateOf("08") }
    var prontoOrRaw by remember { mutableStateOf("") }
    var rawFreq by remember { mutableStateOf("38000") }
    var btnName by remember { mutableStateOf("Nguồn") }
    var customRemoteName by remember { mutableStateOf("Điều khiển tự tạo") }
    var customRoom by remember { mutableStateOf("Phòng khách") }
    val draftButtons = remember { mutableStateListOf<RemoteButton>() }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Tab 1: Flipper .ir importer
    var flipperText by remember { mutableStateOf("") }
    var flipperRemoteName by remember { mutableStateOf("Remote nhập từ .ir") }
    var parsedFlipperButtons by remember { mutableStateOf<List<RemoteButton>>(emptyList()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tự tạo & Nhập mã IR (DIY)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    IrPulseIndicator(
                        isTransmitting = uiState.isTransmitting,
                        hasIrHardware = uiState.hardwareInfo?.hasIrEmitter == true,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Nhập mã Hex / Pronto") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Nhập file Flipper .ir") }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!uiState.lastTransmitBanner.isNullOrBlank()) {
                    SignalStatusBanner(bannerText = uiState.lastTransmitBanner)
                }

                if (selectedTab == 0) {
                    Text(
                        text = "Tạo nút bấm cho bất kỳ thiết bị hiếm nào bằng mã NEC, Samsung32, Sony SIRC, Pronto Hex hoặc chuỗi xung Raw (µs).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Protocol selector chips
                    val choices = listOf(
                        IrProtocolType.NEC to "NEC",
                        IrProtocolType.NEC_EXT to "NEC-Ext",
                        IrProtocolType.SAMSUNG32 to "Samsung32",
                        IrProtocolType.SONY_SIRC12 to "Sony 12-bit",
                        IrProtocolType.PRONTO_HEX to "Pronto Hex",
                        IrProtocolType.RAW to "Raw (µs)"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        choices.take(3).forEach { (proto, label) ->
                            FilterChip(
                                selected = manualProtocol == proto,
                                onClick = { manualProtocol = proto; validationError = null },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        choices.drop(3).forEach { (proto, label) ->
                            FilterChip(
                                selected = manualProtocol == proto,
                                onClick = { manualProtocol = proto; validationError = null },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = btnName,
                        onValueChange = { btnName = it },
                        label = { Text("Tên nút bấm (vd: Nguồn, Mở quạt...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (manualProtocol == IrProtocolType.PRONTO_HEX) {
                        OutlinedTextField(
                            value = prontoOrRaw,
                            onValueChange = { prontoOrRaw = it },
                            label = { Text("Chuỗi Pronto Hex (bắt đầu bằng 0000 ...)") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (manualProtocol == IrProtocolType.RAW) {
                        OutlinedTextField(
                            value = rawFreq,
                            onValueChange = { rawFreq = it },
                            label = { Text("Tần số sóng mang (Hz, mặc định 38000)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = prontoOrRaw,
                            onValueChange = { prontoOrRaw = it },
                            label = { Text("Chuỗi xung micro giây (vd: 9000 4500 560 560 ...)") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = addrHex,
                                onValueChange = { addrHex = it },
                                label = { Text("Địa chỉ Hex (Address)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = cmdHex,
                                onValueChange = { cmdHex = it },
                                label = { Text("Mã lệnh Hex (Command)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    validationError?.let { err ->
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    fun buildCurrentSpec(): IrSignalSpec? {
                        return when (manualProtocol) {
                            IrProtocolType.PRONTO_HEX -> {
                                if (prontoOrRaw.trim().isEmpty()) {
                                    validationError = "Vui lòng nhập chuỗi Pronto Hex."
                                    null
                                } else {
                                    validationError = null
                                    IrSignalSpec(IrProtocolType.PRONTO_HEX, prontoHex = prontoOrRaw.trim())
                                }
                            }
                            IrProtocolType.RAW -> {
                                val arr = prontoOrRaw.split(Regex("[\\s,;]+"))
                                    .mapNotNull { it.toIntOrNull() }
                                    .filter { it > 0 }
                                    .toIntArray()
                                if (arr.size < 2) {
                                    validationError = "Cần ít nhất 2 giá trị thời gian xung dương (µs)."
                                    null
                                } else {
                                    validationError = null
                                    IrSignalSpec(
                                        IrProtocolType.RAW,
                                        rawFrequencyHz = rawFreq.toIntOrNull() ?: 38000,
                                        rawPatternUs = arr
                                    )
                                }
                            }
                            else -> {
                                val a = addrHex.trim().removePrefix("0x").removePrefix("0X").toLongOrNull(16)
                                val c = cmdHex.trim().removePrefix("0x").removePrefix("0X").toLongOrNull(16)
                                if (a == null || c == null) {
                                    validationError = "Địa chỉ và mã lệnh phải là số hệ 16 (Hex), ví dụ: 04 và 08."
                                    null
                                } else {
                                    validationError = null
                                    IrSignalSpec(manualProtocol, address = a, command = c)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                buildCurrentSpec()?.let { spec ->
                                    onSendRawSpec(btnName.ifBlank { "Thử mã" }, spec)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Sensors, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Phát thử ngay")
                        }
                        Button(
                            onClick = {
                                buildCurrentSpec()?.let { spec ->
                                    draftButtons.add(
                                        RemoteButton(
                                            id = "diy_${System.currentTimeMillis()}_${draftButtons.size}",
                                            labelVi = btnName.trim().ifEmpty { "Nút ${draftButtons.size + 1}" },
                                            role = RemoteButtonRole.CUSTOM,
                                            signal = spec
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Thêm vào bộ nút")
                        }
                    }

                    if (draftButtons.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Danh sách nút đã tạo (${draftButtons.size})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                draftButtons.forEachIndexed { idx, b ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${idx + 1}. ${b.labelVi} (${b.signal.protocol.name})")
                                        IconButton(onClick = { draftButtons.removeAt(idx) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Xóa")
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = customRemoteName,
                                    onValueChange = { customRemoteName = it },
                                    label = { Text("Tên điều khiển") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = customRoom,
                                    onValueChange = { customRoom = it },
                                    label = { Text("Phòng") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        onSaveCustomRemote(customRemoteName, customRoom, draftButtons.toList())
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Lưu điều khiển tự tạo")
                                }
                            }
                        }
                    }
                } else {
                    // TAB 1: Flipper Zero .ir Importer
                    Text(
                        text = "Dán nội dung từ bất kỳ file `.ir` nào trong kho mã mở Flipper-IRDB để tự động biến thành bộ điều khiển trên Xiaomi 14.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                flipperText = SAMPLE_FLIPPER_IR
                                parsedFlipperButtons = onParseFlipper(SAMPLE_FLIPPER_IR)
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Code, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Nạp mẫu .ir")
                        }
                        Button(
                            onClick = {
                                parsedFlipperButtons = onParseFlipper(flipperText)
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Phân tích mã")
                        }
                    }

                    OutlinedTextField(
                        value = flipperText,
                        onValueChange = { flipperText = it },
                        label = { Text("Dán nội dung file .ir vào đây") },
                        minLines = 6,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (parsedFlipperButtons.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Đã nhận diện ${parsedFlipperButtons.size} nút bấm hợp lệ",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                parsedFlipperButtons.forEach { btn ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${btn.labelVi} • ${btn.signal.protocol.name}")
                                        OutlinedButton(
                                            onClick = { onSendRawSpec(btn.labelVi, btn.signal) }
                                        ) {
                                            Text("Thử")
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = flipperRemoteName,
                                    onValueChange = { flipperRemoteName = it },
                                    label = { Text("Tên điều khiển muốn lưu") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        onSaveCustomRemote(flipperRemoteName, "Phòng khách", parsedFlipperButtons)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Lưu vào màn hình chính")
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(108.dp))
            }
        }
    }
}
