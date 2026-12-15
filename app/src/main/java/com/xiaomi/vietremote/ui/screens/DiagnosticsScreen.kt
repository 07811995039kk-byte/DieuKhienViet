package com.xiaomi.vietremote.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xiaomi.vietremote.data.AppPreferences
import com.xiaomi.vietremote.data.IrDatabase
import com.xiaomi.vietremote.model.AcProtocolFamily
import com.xiaomi.vietremote.model.IrProtocolType
import com.xiaomi.vietremote.model.IrSignalSpec
import com.xiaomi.vietremote.ui.components.GlassCard
import com.xiaomi.vietremote.ui.components.IrPulseIndicator
import com.xiaomi.vietremote.ui.components.SignalStatusBanner
import com.xiaomi.vietremote.ui.theme.CoolCyan
import com.xiaomi.vietremote.ui.theme.LocalExtendedColors
import com.xiaomi.vietremote.ui.theme.MintGreen
import com.xiaomi.vietremote.ui.theme.WarmAmber
import com.xiaomi.vietremote.ui.theme.XiaomiBlue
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
    val ext = LocalExtendedColors.current
    val hw = uiState.hardwareInfo
    val prefs = uiState.preferences
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val hwReady = hw?.hasIrEmitter == true

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Xiaomi 14 IR & Cài đặt",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Phiên bản 3.0.0 • ${AcProtocolFamily.entries.size} giao thức Điều hòa",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    IrPulseIndicator(
                        isTransmitting = uiState.isTransmitting,
                        hasIrHardware = hwReady
                    )
                    IconButton(onClick = onRefreshHardware) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Kiểm tra lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (ext.isDark) Color(0xFF0E1B33) else Color(0xFFE3EEFF),
                            ext.canvasDeep,
                            ext.canvasDeep
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!uiState.lastTransmitBanner.isNullOrBlank()) {
                    SignalStatusBanner(bannerText = uiState.lastTransmitBanner)
                }

                // Hardware status Glass Card
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentGlow = if (hwReady) MintGreen else WarmAmber
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (hwReady) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = if (hwReady) MintGreen else WarmAmber,
                                modifier = Modifier.size(30.dp)
                            )
                            Column {
                                Text(
                                    text = if (hwReady) "Mắt hồng ngoại hoạt động tốt" else "Không thấy mắt hồng ngoại",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${hw?.deviceModel ?: "Android"} • ${hw?.androidVersion ?: ""}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.subtleText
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
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ext.pillBackground,
                                border = BorderStroke(1.dp, ext.glassBorder)
                            ) {
                                Text(
                                    text = "Dải tần sóng mang phần cứng: $rangeStr",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CoolCyan,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = XiaomiBlue, contentColor = Color.White)
                        ) {
                            Icon(Icons.Rounded.Sensors, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Phát xung kiểm tra mắt IR (38 kHz)", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Xiaomi 14 HyperOS Guide Glass Card
                GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                                tint = CoolCyan
                            )
                            Text(
                                text = "Mẹo tối ưu trên Xiaomi 14 (HyperOS)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "• Mắt hồng ngoại trên Xiaomi 14 nằm ẩn trong cụm camera sau — hãy hướng phần đỉnh/cụm camera thẳng về thiết bị (1–7m).\n" +
                                "• Khi gặp điều hòa không rõ mã (như Casper, Funiki, Nagakawa, Mitsubishi Heavy), dùng ngay nút \"Quét tự động\" ở Trang chủ để dò tiếng bíp trong vài giây.\n" +
                                "• Kiểm tra mắt IR: Dùng camera điện thoại khác soi vào cụm camera Xiaomi 14 rồi nhấn nút \"Phát xung kiểm tra\" — sẽ thấy tia tím nhấp nháy.\n" +
                                "• Dữ liệu offline: ${IrDatabase.totalBrandCount()} hãng • ${IrDatabase.totalProfileCount()} bộ mã • 100% không quảng cáo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.subtleText
                        )
                    }
                }

                // Settings Glass Card
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Cài đặt ứng dụng",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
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
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.subtleText
                                )
                            }
                            Switch(
                                checked = prefs.hapticFeedback,
                                onCheckedChange = { enabled ->
                                    onUpdatePreferences { it.copy(hapticFeedback = enabled) }
                                }
                            )
                        }

                        HorizontalDivider(color = ext.glassBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Hiện thông số khung xung IR", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Hiển thị tần số, giao thức & mã checksum sau mỗi lần bấm",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.subtleText
                                )
                            }
                            Switch(
                                checked = prefs.showDebugSignal,
                                onCheckedChange = { enabled ->
                                    onUpdatePreferences { it.copy(showDebugSignal = enabled) }
                                }
                            )
                        }

                        HorizontalDivider(color = ext.glassBorder)

                        Text("Giao diện sáng / tối", style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("DARK" to "Tối (Mặc định)", "LIGHT" to "Sáng", "SYSTEM" to "Hệ thống").forEach { (mode, label) ->
                                FilterChip(
                                    selected = prefs.darkThemeMode == mode,
                                    onClick = { onUpdatePreferences { it.copy(darkThemeMode = mode) } },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                // Recent IR Logs Glass Card
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = CoolCyan)
                            Text(
                                text = "Nhật ký tín hiệu IR gần đây (${uiState.transmitLogs.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (uiState.transmitLogs.isEmpty()) {
                            Text(
                                text = "Chưa có tín hiệu nào được phát trong phiên này.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.subtleText
                            )
                        } else {
                            uiState.transmitLogs.take(12).forEach { log ->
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
                                        color = ext.subtleText
                                    )
                                }
                                HorizontalDivider(
                                    color = ext.glassBorder,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(108.dp))
            }
        }
    }
}
