package com.xiaomi.vietremote.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xiaomi.vietremote.ui.components.GlassCard
import com.xiaomi.vietremote.ui.components.IrPulseIndicator
import com.xiaomi.vietremote.ui.components.SignalStatusBanner
import com.xiaomi.vietremote.ui.theme.CoolCyan
import com.xiaomi.vietremote.ui.theme.LocalExtendedColors
import com.xiaomi.vietremote.ui.theme.MintGreen
import com.xiaomi.vietremote.ui.theme.PowerCoral
import com.xiaomi.vietremote.ui.theme.WarmAmber
import com.xiaomi.vietremote.ui.theme.XiaomiBlue
import com.xiaomi.vietremote.viewmodel.RemoteUiState

private val SCAN_ROOMS = listOf("Phòng khách", "Phòng ngủ", "Phòng ngủ 2", "Phòng bếp", "Phòng làm việc", "Văn phòng")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoScanScreen(
    preferredBrand: String?,
    replaceRemoteId: String?,
    uiState: RemoteUiState,
    onInitScan: (String?, String?) -> Unit,
    onStartScan: () -> Unit,
    onPauseScan: () -> Unit,
    onStopScan: () -> Unit,
    onStepScan: (Int) -> Unit,
    onSetInterval: (Long) -> Unit,
    onVerifyCommand: (Int, Boolean) -> Unit,
    onConfirmSave: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val ext = LocalExtendedColors.current
    val scan = uiState.autoScan
    var showSaveForm by remember { mutableStateOf(false) }
    var deviceName by remember(preferredBrand) {
        mutableStateOf(
            if (!preferredBrand.isNullOrBlank()) "Điều hòa $preferredBrand" else "Điều hòa phòng khách"
        )
    }
    var selectedRoom by remember { mutableStateOf("Phòng khách") }

    LaunchedEffect(preferredBrand, replaceRemoteId) {
        onInitScan(preferredBrand, replaceRemoteId)
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopScan()
        }
    }

    val currentProfile = scan.currentProfile
    val totalProfiles = scan.profiles.size.coerceAtLeast(1)
    val progress = ((scan.currentIndex + 1).toFloat() / totalProfiles.toFloat()).coerceIn(0f, 1f)
    val accentColor = when {
        scan.isRunning -> CoolCyan
        scan.isPaused -> MintGreen
        else -> XiaomiBlue
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (replaceRemoteId != null) "Quét lại mã điều hòa" else "Quét tự động điều hòa",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (!preferredBrand.isNullOrBlank()) {
                                "Ưu tiên $preferredBrand • Tổng ${scan.profiles.size} giao thức"
                            } else {
                                "Tự động thử toàn bộ ${scan.profiles.size} giao thức tại VN"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        onStopScan()
                        onBack()
                    }) {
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
                            accentColor.copy(alpha = if (ext.isDark) 0.20f else 0.14f),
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
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!uiState.lastTransmitBanner.isNullOrBlank()) {
                    SignalStatusBanner(bannerText = uiState.lastTransmitBanner)
                }

                // Speed selector bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        1500L to "Nhanh 1.5s",
                        2200L to "Chuẩn 2.2s",
                        3000L to "Chậm 3.0s"
                    ).forEach { (ms, label) ->
                        val active = scan.intervalMs == ms
                        Surface(
                            onClick = { onSetInterval(ms) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else ext.cardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else ext.glassBorder
                            )
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.primary else ext.subtleText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            )
                        }
                    }
                }

                // Main Radar & Protocol Status Glass Card
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentGlow = accentColor
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top counter & progress bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accentColor.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "Mã ${scan.currentIndex + 1} / $totalProfiles",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = when {
                                    scan.isRunning -> "Đang quét tự động..."
                                    scan.isPaused -> "Đã tạm dừng"
                                    else -> "Sẵn sàng quét"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = accentColor,
                            trackColor = ext.glassBorder
                        )

                        // Animated Radar Emitter Visual
                        val infiniteTransition = rememberInfiniteTransition(label = "autoscan_radar")
                        val wave1 by infiniteTransition.animateFloat(
                            initialValue = 0.75f,
                            targetValue = 1.55f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1300, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "wave1"
                        )
                        val alpha1 by infiniteTransition.animateFloat(
                            initialValue = 0.55f,
                            targetValue = 0f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1300, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "alpha1"
                        )

                        Box(
                            modifier = Modifier.size(134.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (scan.isRunning) {
                                Box(
                                    modifier = Modifier
                                        .size(92.dp)
                                        .scale(wave1)
                                        .alpha(alpha1)
                                        .border(2.5.dp, CoolCyan, CircleShape)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            if (scan.isRunning) {
                                                listOf(XiaomiBlue, CoolCyan)
                                            } else if (scan.isPaused) {
                                                listOf(Color(0xFF059669), MintGreen)
                                            } else {
                                                listOf(Color(0xFF1E3A8A), XiaomiBlue)
                                            }
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (scan.isRunning) Icons.Rounded.Sensors else Icons.Rounded.AcUnit,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }

                        Text(
                            text = currentProfile?.modelLabelVi ?: "Đang tải danh sách...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        val remoteHint = currentProfile?.acProtocol?.remoteHintVi
                        if (!remoteHint.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ext.pillBackground,
                                border = BorderStroke(1.dp, ext.glassBorder)
                            ) {
                                Text(
                                    text = "Mã remote tương thích: $remoteHint",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.subtleText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (scan.lastCommandVi.isNotBlank()) {
                            Text(
                                text = scan.lastCommandVi,
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = "Hướng cụm camera sau Xiaomi 14 vào điều hòa rồi nhấn Bắt đầu. Khi nghe tiếng BÍP hoặc thấy số nhiệt độ nhảy lên 25°C, bấm ngay nút XANH bên dưới!",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.subtleText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // =============================================================
                // PRIMARY ACTION AREA
                // =============================================================
                if (scan.isRunning) {
                    // GIANT GREEN "HEARD BEEP! STOP!" BUTTON
                    Button(
                        onClick = { onPauseScan() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(66.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintGreen,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "ĐÃ KÊU BÍP! DỪNG LẠI",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    // Start or Resume button
                    Button(
                        onClick = {
                            showSaveForm = false
                            onStartScan()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = XiaomiBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (scan.completedSweep) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                scan.completedSweep -> "Quét lại từ mã #1"
                                scan.isPaused -> "Quét tiếp từ mã #${scan.currentIndex + 1}"
                                else -> "Bắt đầu quét tự động (29 giao thức)"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Step-back / Replay / Step-forward fine-tuning bar (solves late reaction!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onStepScan(-1) },
                        enabled = scan.currentIndex > 0,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Lùi 1 mã", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onStepScan(0) },
                        enabled = currentProfile != null,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Phát lại", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onStepScan(1) },
                        enabled = scan.currentIndex < totalProfiles - 1,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Mã tiếp", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                // =============================================================
                // LIVE 3-BUTTON VERIFICATION PANEL (22°C / 27°C / TẮT)
                // =============================================================
                if (!scan.isRunning && currentProfile != null) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Kiểm tra chắc chắn trước khi lưu",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Nếu lỡ tay bấm Dừng hơi chậm sau tiếng bíp, hãy bấm \"Lùi 1 mã\" ở trên rồi thử 3 nút dưới đây:",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.subtleText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = { onVerifyCommand(22, true) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = CoolCyan.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, CoolCyan.copy(alpha = 0.5f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("Thử 22°C", fontWeight = FontWeight.Bold, color = CoolCyan)
                                    }
                                }
                                Surface(
                                    onClick = { onVerifyCommand(27, true) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = WarmAmber.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.5f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("Thử 27°C", fontWeight = FontWeight.Bold, color = WarmAmber)
                                    }
                                }
                                Surface(
                                    onClick = { onVerifyCommand(25, false) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = PowerCoral.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, PowerCoral.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = PowerCoral, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Thử TẮT", fontWeight = FontWeight.Bold, color = PowerCoral)
                                    }
                                }
                            }

                            if (!showSaveForm) {
                                Button(
                                    onClick = {
                                        if (replaceRemoteId != null) {
                                            onConfirmSave("", "")
                                        } else {
                                            if (preferredBrand.isNullOrBlank()) {
                                                val suggested = currentProfile.acProtocol?.displayName
                                                    ?.substringBefore(" (")
                                                    ?.substringBefore(" /")
                                                    ?.trim()
                                                if (!suggested.isNullOrBlank()) {
                                                    deviceName = "Điều hòa $suggested"
                                                }
                                            }
                                            showSaveForm = true
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MintGreen,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (replaceRemoteId != null) {
                                            "Áp dụng bộ mã #${scan.currentIndex + 1} ngay"
                                        } else {
                                            "Đúng mã này! Lưu điều khiển"
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Name & Room Save Form (for brand-new remotes)
                if (showSaveForm && replaceRemoteId == null) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentGlow = MintGreen
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Lưu điều khiển mới",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = deviceName,
                                onValueChange = { deviceName = it },
                                label = { Text("Tên điều khiển") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Chọn phòng", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(SCAN_ROOMS) { room ->
                                    FilterChip(
                                        selected = selectedRoom == room,
                                        onClick = { selectedRoom = room },
                                        label = { Text(room) }
                                    )
                                }
                            }
                            Button(
                                onClick = { onConfirmSave(deviceName, selectedRoom) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MintGreen,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Lưu & mở điều khiển ngay", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}
