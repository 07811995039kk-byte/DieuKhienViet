package com.xiaomi.vietremote.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xiaomi.vietremote.data.AppPreferences
import com.xiaomi.vietremote.model.IrProtocolType
import com.xiaomi.vietremote.model.IrSignalSpec
import com.xiaomi.vietremote.ui.components.SignalStatusBanner
import com.xiaomi.vietremote.ui.theme.MintGreen
import com.xiaomi.vietremote.ui.theme.WarmAmber
import com.xiaomi.vietremote.viewmodel.RemoteUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    uiState: RemoteUiState,
    onBack: () -> Unit,
    onRefreshHardware: () -> Unit,
    onTestIrBlaster: (IrSignalSpec) -> Unit,
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit
) {
    val hw = uiState.hardwareInfo
    val prefs = uiState.preferences
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Xiaomi 14 IR & Cài đặt") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    IconButton(onClick = onRefreshHardware) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Kiểm tra lại")
                    }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!uiState.lastTransmitBanner.isNullOrBlank()) {
                SignalStatusBanner(bannerText = uiState.lastTransmitBanner)
            }

            // Hardware status card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (hw?.hasIrEmitter == true) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = if (hw?.hasIrEmitter == true) MintGreen else WarmAmber,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = if (hw?.hasIrEmitter == true) "Mắt hồng ngoại hoạt động tốt" else "Không thấy mắt hồng ngoại",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${hw?.deviceModel ?: "Android"} • ${hw?.androidVersion ?: ""}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = hw?.statusMessageVi.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium
                    )

                    if (hw != null && hw.carrierRangesHz.isNotEmpty()) {
                        val rangeStr = hw.carrierRangesHz.joinToString(", ") {
                            "${it.first / 1000}–${it.last / 1000} kHz"
                        }
                        Text(
                            text = "Dải tần sóng mang phần cứng: $rangeStr",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Button(
                        onClick = {
                            onTestIrBlaster(
                                IrSignalSpec(
                                    protocol = IrProtocolType.NEC,
                                    address = 0x04,
                                    command = 0x08,
                                    repeatCount = 4
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Sensors, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Phát xung kiểm tra mắt IR (38 kHz)")
                    }
                }
            }

            // Xiaomi 14 HyperOS Guide card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Smartphone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Mẹo tối ưu trên Xiaomi 14 (HyperOS)",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "• Vị trí mắt hồng ngoại trên Xiaomi 14 nằm ẩn trong cụm camera sau — hãy hướng phần đỉnh/cụm camera về phía thiết bị (khoảng cách 1–7m).\n" +
                            "• Mẹo kiểm tra nhanh: Dùng camera của điện thoại khác soi vào mắt IR rồi nhấn nút \"Phát xung kiểm tra\" ở trên — bạn sẽ thấy tia sáng tím nhấp nháy.\n" +
                            "• Nếu HyperOS hạn chế ứng dụng: Giữ biểu tượng app → Thông tin ứng dụng → Tiết kiệm pin → chọn \"Không hạn chế\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Settings card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Cài đặt ứng dụng",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Rung phản hồi khi bấm", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Tạo cảm giác bấm nút như điều khiển vật lý",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.hapticFeedback,
                            onCheckedChange = { enabled ->
                                onUpdatePreferences { it.copy(hapticFeedback = enabled) }
                            }
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hiện thông số khung xung IR", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Hiển thị tần số, giao thức & mã checksum sau mỗi lần bấm",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.showDebugSignal,
                            onCheckedChange = { enabled ->
                                onUpdatePreferences { it.copy(showDebugSignal = enabled) }
                            }
                        )
                    }

                    HorizontalDivider()

                    Text("Giao diện sáng / tối", style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("SYSTEM" to "Hệ thống", "LIGHT" to "Sáng", "DARK" to "Tối").forEach { (mode, label) ->
                            FilterChip(
                                selected = prefs.darkThemeMode == mode,
                                onClick = { onUpdatePreferences { it.copy(darkThemeMode = mode) } },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // Recent IR Logs
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Nhật ký tín hiệu IR gần đây (${uiState.transmitLogs.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (uiState.transmitLogs.isEmpty()) {
                        Text(
                            text = "Chưa có tín hiệu nào được phát trong phiên này.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        uiState.transmitLogs.take(10).forEach { log ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "[${timeFmt.format(Date(log.timestampMs))}] ${log.deviceName} — ${log.actionLabel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${log.summary} • ${log.frequencyHz / 1000} kHz • ${log.pulseCount} xung" +
                                        if (log.simulated) " (Mô phỏng)" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(108.dp))
        }
    }
}
