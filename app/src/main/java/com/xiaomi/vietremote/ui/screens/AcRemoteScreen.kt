package com.xiaomi.vietremote.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xiaomi.vietremote.model.AcFanSpeed
import com.xiaomi.vietremote.model.AcMode
import com.xiaomi.vietremote.model.AcProtocolFamily
import com.xiaomi.vietremote.model.AcState
import com.xiaomi.vietremote.model.RemoteProfile
import com.xiaomi.vietremote.model.SavedRemote
import com.xiaomi.vietremote.ui.components.IrPulseIndicator
import com.xiaomi.vietremote.ui.components.SignalStatusBanner
import com.xiaomi.vietremote.ui.theme.CoolCyan
import com.xiaomi.vietremote.ui.theme.MintGreen
import com.xiaomi.vietremote.ui.theme.PowerCoral
import com.xiaomi.vietremote.ui.theme.WarmAmber
import com.xiaomi.vietremote.ui.theme.XiaomiBlue
import com.xiaomi.vietremote.viewmodel.RemoteUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcRemoteScreen(
    remote: SavedRemote,
    profile: RemoteProfile?,
    uiState: RemoteUiState,
    onBack: () -> Unit,
    onUpdateAcState: (AcState, Boolean) -> Unit
) {
    val state = remote.acState
    val protocol = profile?.acProtocol ?: AcProtocolFamily.DAIKIN_280

    val lcdStart by animateColorAsState(
        targetValue = when {
            !state.power -> Color(0xFF2B3442)
            state.mode == AcMode.COOL -> Color(0xFF0A66D6)
            state.mode == AcMode.DRY -> Color(0xFF00879E)
            state.mode == AcMode.HEAT -> Color(0xFFD96B00)
            state.mode == AcMode.FAN -> Color(0xFF0D8F68)
            else -> Color(0xFF2F55B8)
        },
        label = "ac_lcd_start"
    )
    val lcdEnd by animateColorAsState(
        targetValue = when {
            !state.power -> Color(0xFF1A202B)
            state.mode == AcMode.COOL -> Color(0xFF00A8CC)
            state.mode == AcMode.DRY -> Color(0xFF1EC4B5)
            state.mode == AcMode.HEAT -> Color(0xFFFF9F1C)
            state.mode == AcMode.FAN -> Color(0xFF2CC48E)
            else -> Color(0xFF4F7DF0)
        },
        label = "ac_lcd_end"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = remote.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${remote.roomName} • ${protocol.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!uiState.lastTransmitBanner.isNullOrBlank()) {
                SignalStatusBanner(bannerText = uiState.lastTransmitBanner)
            }

            // Virtual LCD Display Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(lcdStart, lcdEnd)))
                    .padding(22.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = acModeIcon(state.mode),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (state.power) state.mode.displayNameVi else "ĐANG TẮT",
                                color = Color.White.copy(alpha = 0.92f),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "Gió: ${state.fanSpeed.displayNameVi}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = if (state.power) "${state.temperatureC}" else "--",
                                fontSize = 72.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                lineHeight = 72.sp
                            )
                            Text(
                                text = "°C",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.padding(top = 10.dp, start = 2.dp)
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (state.swingVertical) "Đảo dọc: BẬT" else "Đảo dọc: TẮT",
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelSmall
                            )
                            if (state.swingHorizontal) {
                                Text(
                                    text = "Đảo ngang: BẬT",
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            if (state.timerHours > 0) {
                                Text(
                                    text = "Hẹn tắt: ${state.timerHours} giờ",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Active feature chips on LCD
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (state.turbo) LcdTag("TURBO")
                        if (state.sleep) LcdTag("NGỦ NGON")
                        if (state.eco) LcdTag("ECO")
                        if (!state.ledDisplay) LcdTag("TẮT ĐÈN LED")
                    }
                }
            }

            // Primary Row: Temp -, Big Power, Temp +
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        val nextTemp = (state.temperatureC - 1).coerceAtLeast(protocol.minTemp)
                        onUpdateAcState(state.copy(power = true, temperatureC = nextTemp), false)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(78.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Giảm nhiệt độ", modifier = Modifier.size(28.dp))
                        Text("Giảm °C", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Surface(
                    onClick = {
                        onUpdateAcState(state.copy(power = !state.power), true)
                    },
                    modifier = Modifier.size(86.dp),
                    shape = CircleShape,
                    color = if (state.power) MintGreen else PowerCoral,
                    contentColor = Color.White,
                    shadowElevation = 6.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = "Bật/Tắt điều hòa",
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (state.power) "ĐANG BẬT" else "BẬT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    onClick = {
                        val nextTemp = (state.temperatureC + 1).coerceAtMost(protocol.maxTemp)
                        onUpdateAcState(state.copy(power = true, temperatureC = nextTemp), false)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(78.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tăng nhiệt độ", modifier = Modifier.size(28.dp))
                        Text("Tăng °C", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Operation Mode Selector
            SectionLabel("Chế độ hoạt động")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AcMode.entries.forEach { mode ->
                    val active = state.power && state.mode == mode
                    AcChoiceTile(
                        label = mode.shortNameVi,
                        icon = acModeIcon(mode),
                        selected = active,
                        activeColor = when (mode) {
                            AcMode.COOL -> XiaomiBlue
                            AcMode.DRY -> CoolCyan
                            AcMode.HEAT -> WarmAmber
                            AcMode.FAN -> MintGreen
                            AcMode.AUTO -> MaterialTheme.colorScheme.primary
                        },
                        onClick = {
                            onUpdateAcState(state.copy(power = true, mode = mode), false)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Fan Speed Selector
            SectionLabel("Tốc độ quạt gió")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AcFanSpeed.entries.forEach { speed ->
                    val active = state.power && state.fanSpeed == speed
                    Surface(
                        onClick = {
                            onUpdateAcState(state.copy(power = true, fanSpeed = speed), false)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 1.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = speed.shortNameVi,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Extra Controls Grid (2 rows x 3 cols)
            SectionLabel("Tiện ích mở rộng")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AcToggleCard(
                    label = "Đảo dọc",
                    icon = Icons.Rounded.SwapVert,
                    active = state.swingVertical,
                    onClick = { onUpdateAcState(state.copy(power = true, swingVertical = !state.swingVertical), false) },
                    modifier = Modifier.weight(1f)
                )
                AcToggleCard(
                    label = "Đảo ngang",
                    icon = Icons.Rounded.SwapHoriz,
                    active = state.swingHorizontal,
                    onClick = { onUpdateAcState(state.copy(power = true, swingHorizontal = !state.swingHorizontal), false) },
                    modifier = Modifier.weight(1f)
                )
                AcToggleCard(
                    label = "Làm lạnh nhanh",
                    icon = Icons.Rounded.Bolt,
                    active = state.turbo,
                    onClick = { onUpdateAcState(state.copy(power = true, turbo = !state.turbo, sleep = false), false) },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AcToggleCard(
                    label = "Ngủ ngon",
                    icon = Icons.Rounded.Bedtime,
                    active = state.sleep,
                    onClick = { onUpdateAcState(state.copy(power = true, sleep = !state.sleep, turbo = false), false) },
                    modifier = Modifier.weight(1f)
                )
                AcToggleCard(
                    label = "Tiết kiệm Eco",
                    icon = Icons.Rounded.Eco,
                    active = state.eco,
                    onClick = { onUpdateAcState(state.copy(power = true, eco = !state.eco), false) },
                    modifier = Modifier.weight(1f)
                )
                AcToggleCard(
                    label = if (state.ledDisplay) "Đèn LED: Bật" else "Đèn LED: Tắt",
                    icon = Icons.Rounded.Flare,
                    active = state.ledDisplay,
                    onClick = { onUpdateAcState(state.copy(power = true, ledDisplay = !state.ledDisplay), false) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Timer cycling button
            Surface(
                onClick = {
                    val steps = listOf(0, 1, 2, 3, 4, 6, 8)
                    val curIdx = steps.indexOf(state.timerHours)
                    val nextHrs = steps[(curIdx + 1) % steps.size]
                    onUpdateAcState(state.copy(power = true, timerHours = nextHrs), false)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = if (state.timerHours > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Hẹn giờ tắt điều hòa",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = if (state.timerHours == 0) "Tắt (Nhấn để chọn)" else "${state.timerHours} giờ",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun LcdTag(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White.copy(alpha = 0.22f)
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun AcChoiceTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) activeColor else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        tonalElevation = 1.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(4.dp)
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AcToggleCard(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(68.dp),
        shape = RoundedCornerShape(18.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        tonalElevation = 1.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun acModeIcon(mode: AcMode): ImageVector = when (mode) {
    AcMode.COOL -> Icons.Rounded.AcUnit
    AcMode.DRY -> Icons.Rounded.WaterDrop
    AcMode.FAN -> Icons.Rounded.Air
    AcMode.AUTO -> Icons.Rounded.AutoMode
    AcMode.HEAT -> Icons.Rounded.WbSunny
}
