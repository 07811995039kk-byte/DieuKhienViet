package com.xiaomi.vietremote.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
import com.xiaomi.vietremote.ui.components.GlassCard
import com.xiaomi.vietremote.ui.components.IrPulseIndicator
import com.xiaomi.vietremote.ui.components.ProfileSwitcherSheet
import com.xiaomi.vietremote.ui.components.SignalStatusBanner
import com.xiaomi.vietremote.ui.theme.CoolCyan
import com.xiaomi.vietremote.ui.theme.LocalExtendedColors
import com.xiaomi.vietremote.ui.theme.MintGreen
import com.xiaomi.vietremote.ui.theme.PowerCoral
import com.xiaomi.vietremote.ui.theme.WarmAmber
import com.xiaomi.vietremote.ui.theme.XiaomiBlue
import com.xiaomi.vietremote.viewmodel.RemoteUiState
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcRemoteScreen(
    remote: SavedRemote,
    profile: RemoteProfile?,
    alternativeProfiles: List<RemoteProfile>,
    uiState: RemoteUiState,
    onBack: () -> Unit,
    onUpdateAcState: (AcState, Boolean) -> Unit,
    onSwitchProfile: (RemoteProfile) -> Unit,
    onLaunchAutoScan: () -> Unit
) {
    val ext = LocalExtendedColors.current
    val state = remote.acState
    val protocol = profile?.acProtocol ?: AcProtocolFamily.MITSUBISHI_HEAVY_152
    var showProfileSheet by remember { mutableStateOf(false) }

    val primaryAccent by animateColorAsState(
        targetValue = when {
            !state.power -> Color(0xFF475569)
            state.mode == AcMode.COOL -> CoolCyan
            state.mode == AcMode.DRY -> Color(0xFF14B8A6)
            state.mode == AcMode.HEAT -> WarmAmber
            state.mode == AcMode.FAN -> MintGreen
            else -> XiaomiBlue
        },
        label = "ac_primary_accent"
    )
    val secondaryAccent by animateColorAsState(
        targetValue = when {
            !state.power -> Color(0xFF334155)
            state.mode == AcMode.COOL -> Color(0xFF0A66FF)
            state.mode == AcMode.DRY -> Color(0xFF0284C7)
            state.mode == AcMode.HEAT -> Color(0xFFFF5E3A)
            state.mode == AcMode.FAN -> Color(0xFF059669)
            else -> Color(0xFF6366F1)
        },
        label = "ac_secondary_accent"
    )

    val tempFraction = ((state.temperatureC - protocol.minTemp).toFloat() /
        (protocol.maxTemp - protocol.minTemp).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = if (state.power) tempFraction else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "thermostat_arc"
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = remote.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${remote.roomName} • ${protocol.displayName}",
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
                    if (alternativeProfiles.size > 1) {
                        val activeCodeNum = remember(alternativeProfiles, remote.profileId, profile) {
                            val idx = alternativeProfiles.indexOfFirst { it.id == remote.profileId }
                            if (idx >= 0) idx + 1 else (profile?.codeIndex ?: 1)
                        }
                        Surface(
                            onClick = { showProfileSheet = true },
                            shape = RoundedCornerShape(999.dp),
                            color = ext.cardElevated,
                            border = BorderStroke(1.dp, ext.glassBorder),
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Mã #$activeCodeNum",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    IrPulseIndicator(
                        isTransmitting = uiState.isTransmitting,
                        hasIrHardware = uiState.hardwareInfo?.hasIrEmitter == true,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            primaryAccent.copy(alpha = if (ext.isDark) 0.22f else 0.16f),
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
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!uiState.lastTransmitBanner.isNullOrBlank()) {
                    SignalStatusBanner(bannerText = uiState.lastTransmitBanner)
                }

                // =============================================================
                // FLAGSHIP CIRCULAR THERMOSTAT DIAL (Nest / Dyson / HyperOS Pro)
                // =============================================================
                Box(
                    modifier = Modifier.size(276.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = if (ext.isDark) Color(0xFF1E293B) else Color(0xFFDCE5F2)
                    val tickInactive = if (ext.isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
                    val totalTicks = (protocol.maxTemp - protocol.minTemp).coerceAtLeast(1)
                    val latestState by rememberUpdatedState(state)
                    val latestUpdate by rememberUpdatedState(onUpdateAcState)

                    fun applyDialTouch(pos: Offset, canvasW: Float, canvasH: Float) {
                        val cx = canvasW / 2f
                        val cy = canvasH / 2f
                        val dx = pos.x - cx
                        val dy = pos.y - cy
                        val dist = hypot(dx, dy)
                        if (dist < minOf(canvasW, canvasH) * 0.23f) return
                        var deg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                        if (deg < 0f) deg += 360f
                        val rel = (deg - 140f + 360f) % 360f
                        val clampedRel = when {
                            rel <= 260f -> rel
                            rel <= 310f -> 260f
                            else -> 0f
                        }
                        val frac = (clampedRel / 260f).coerceIn(0f, 1f)
                        val targetTemp = (protocol.minTemp + (frac * (protocol.maxTemp - protocol.minTemp)).roundToInt())
                            .coerceIn(protocol.minTemp, protocol.maxTemp)
                        val cur = latestState
                        if (targetTemp != cur.temperatureC || !cur.power) {
                            latestUpdate(cur.copy(power = true, temperatureC = targetTemp), false)
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(protocol) {
                                detectTapGestures { offset ->
                                    applyDialTouch(offset, size.width.toFloat(), size.height.toFloat())
                                }
                            }
                            .pointerInput(protocol) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    applyDialTouch(change.position, size.width.toFloat(), size.height.toFloat())
                                }
                            }
                    ) {
                        val strokePx = 16.dp.toPx()
                        val pad = 26.dp.toPx()
                        val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                        val topLeft = Offset(pad, pad)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val outerTickR = size.minDimension / 2f - 6.dp.toPx()
                        val innerTickR = size.minDimension / 2f - 13.dp.toPx()

                        // Subtle ambient halo inside dial when ON
                        if (state.power) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        primaryAccent.copy(alpha = if (ext.isDark) 0.22f else 0.14f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = size.minDimension * 0.48f
                                ),
                                center = center,
                                radius = size.minDimension * 0.48f
                            )
                        }

                        // Degree tick marks around 260° sweep (140° to 400°)
                        for (i in 0..totalTicks) {
                            val t = i.toFloat() / totalTicks.toFloat()
                            val angleRad = (140.0 + 260.0 * t) * PI / 180.0
                            val cosA = cos(angleRad).toFloat()
                            val sinA = sin(angleRad).toFloat()
                            val start = Offset(center.x + innerTickR * cosA, center.y + innerTickR * sinA)
                            val end = Offset(center.x + outerTickR * cosA, center.y + outerTickR * sinA)
                            val activeTick = state.power && t <= animatedFraction + 0.001f
                            drawLine(
                                color = if (activeTick) primaryAccent else tickInactive,
                                start = start,
                                end = end,
                                strokeWidth = if (activeTick) 2.6.dp.toPx() else 1.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Background track arc
                        drawArc(
                            color = trackColor,
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        // Active luminous gradient sweep arc
                        if (state.power) {
                            val sweep = (260f * animatedFraction).coerceAtLeast(6f)
                            drawArc(
                                brush = Brush.sweepGradient(
                                    0.0f to secondaryAccent,
                                    0.5f to primaryAccent,
                                    1.0f to secondaryAccent
                                ),
                                startAngle = 140f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )

                            // Glowing knob orb on the active arc endpoint
                            val knobAngleRad = (140.0 + 260.0 * animatedFraction) * PI / 180.0
                            val arcRadius = arcSize.width / 2f
                            val knobCenter = Offset(
                                center.x + arcRadius * cos(knobAngleRad).toFloat(),
                                center.y + arcRadius * sin(knobAngleRad).toFloat()
                            )
                            drawCircle(
                                color = primaryAccent.copy(alpha = 0.35f),
                                radius = 14.dp.toPx(),
                                center = knobCenter
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 8.dp.toPx(),
                                center = knobCenter
                            )
                            drawCircle(
                                color = primaryAccent,
                                radius = 4.5.dp.toPx(),
                                center = knobCenter
                            )
                        }
                    }

                    // Center Thermostat Digital Readout
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = primaryAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = acModeIcon(state.mode),
                                    contentDescription = null,
                                    tint = primaryAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (state.power) state.mode.displayNameVi.uppercase() else "ĐANG TẮT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryAccent
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = if (state.power) "${state.temperatureC}" else "--",
                                fontSize = 74.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-3).sp,
                                lineHeight = 74.sp,
                                color = if (state.power) MaterialTheme.colorScheme.onBackground else ext.subtleText
                            )
                            Text(
                                text = "°C",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.power) primaryAccent else ext.subtleText,
                                modifier = Modifier.padding(top = 10.dp, start = 2.dp)
                            )
                        }

                        Text(
                            text = if (state.power) {
                                "Gió ${state.fanSpeed.shortNameVi} • ${if (state.swingVertical) "Đảo gió" else "Cố định"}"
                            } else {
                                "Nhấn nút nguồn để khởi động"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.subtleText
                        )

                        if (state.power && (state.turbo || state.sleep || state.eco || state.timerHours > 0)) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (state.turbo) MiniStatusBadge("TURBO", WarmAmber)
                                if (state.sleep) MiniStatusBadge("NGỦ", Color(0xFF818CF8))
                                if (state.eco) MiniStatusBadge("ECO", MintGreen)
                                if (state.timerHours > 0) MiniStatusBadge("${state.timerHours}H", CoolCyan)
                            }
                        }
                    }
                }

                // =============================================================
                // SCULPTED PRIMARY CONTROLS:  [ - ]   ( POWER )   [ + ]
                // =============================================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleTactileButton(
                        icon = Icons.Rounded.Remove,
                        label = "Giảm",
                        onClick = {
                            val next = (state.temperatureC - 1).coerceAtLeast(protocol.minTemp)
                            onUpdateAcState(state.copy(power = true, temperatureC = next), false)
                        }
                    )

                    // Central Glowing Power Dome
                    val powerInteraction = remember { MutableInteractionSource() }
                    val powerPressed by powerInteraction.collectIsPressedAsState()
                    val powerScale by animateFloatAsState(
                        targetValue = if (powerPressed) 0.92f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessHigh),
                        label = "power_dome_scale"
                    )
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .scale(powerScale)
                            .clip(CircleShape)
                            .background(
                                if (state.power) {
                                    Brush.radialGradient(listOf(MintGreen.copy(alpha = 0.28f), Color.Transparent))
                                } else {
                                    Brush.radialGradient(listOf(PowerCoral.copy(alpha = 0.28f), Color.Transparent))
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            onClick = { onUpdateAcState(state.copy(power = !state.power), true) },
                            interactionSource = powerInteraction,
                            shape = CircleShape,
                            color = if (state.power) MintGreen else PowerCoral,
                            contentColor = Color.White,
                            shadowElevation = 10.dp,
                            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.size(76.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = "Bật/Tắt điều hòa",
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }

                    CircleTactileButton(
                        icon = Icons.Rounded.Add,
                        label = "Tăng",
                        onClick = {
                            val next = (state.temperatureC + 1).coerceAtMost(protocol.maxTemp)
                            onUpdateAcState(state.copy(power = true, temperatureC = next), false)
                        }
                    )
                }

                // Quick Comfort Temp Presets (Vietnam favorites: 22° 24° 26° 28°)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(22 to "Mát sâu", 25 to "Dễ chịu", 27 to "Tiết kiệm", 28 to "Ban đêm").forEach { (temp, tag) ->
                        val active = state.power && state.temperatureC == temp
                        Surface(
                            onClick = { onUpdateAcState(state.copy(power = true, temperatureC = temp), false) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) primaryAccent.copy(alpha = 0.22f) else ext.cardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (active) primaryAccent else ext.glassBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${temp}°C",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) primaryAccent else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.subtleText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // =============================================================
                // OPERATION MODE PANEL
                // =============================================================
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Chế độ hoạt động",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.subtleText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            AcMode.entries.forEach { mode ->
                                val active = state.power && state.mode == mode
                                val modeColor = when (mode) {
                                    AcMode.COOL -> CoolCyan
                                    AcMode.DRY -> Color(0xFF14B8A6)
                                    AcMode.HEAT -> WarmAmber
                                    AcMode.FAN -> MintGreen
                                    AcMode.AUTO -> XiaomiBlue
                                }
                                Surface(
                                    onClick = { onUpdateAcState(state.copy(power = true, mode = mode), false) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(62.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (active) modeColor else ext.cardElevated,
                                    contentColor = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                    border = BorderStroke(1.dp, if (active) modeColor else ext.glassBorder)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(acModeIcon(mode), contentDescription = mode.displayNameVi, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = mode.shortNameVi,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // =============================================================
                // FAN SPEED PANEL WITH VISUAL STRENGTH BARS
                // =============================================================
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tốc độ quạt gió",
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.subtleText
                            )
                            Text(
                                text = state.fanSpeed.displayNameVi,
                                style = MaterialTheme.typography.labelLarge,
                                color = primaryAccent
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            AcFanSpeed.entries.forEachIndexed { idx, speed ->
                                val active = state.power && state.fanSpeed == speed
                                Surface(
                                    onClick = { onUpdateAcState(state.copy(power = true, fanSpeed = speed), false) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(15.dp),
                                    color = if (active) primaryAccent.copy(alpha = 0.22f) else ext.cardElevated,
                                    border = BorderStroke(1.dp, if (active) primaryAccent else ext.glassBorder)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        if (idx > 0) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.Bottom,
                                                modifier = Modifier.height(12.dp)
                                            ) {
                                                for (bar in 1..4) {
                                                    val lit = bar <= idx
                                                    Box(
                                                        modifier = Modifier
                                                            .width(3.dp)
                                                            .height((3 + bar * 2).dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(
                                                                when {
                                                                    lit && active -> primaryAccent
                                                                    lit -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                                                    else -> ext.glassBorder
                                                                }
                                                            )
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(3.dp))
                                        }
                                        Text(
                                            text = speed.shortNameVi,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) primaryAccent else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // =============================================================
                // SMART FEATURES 2x3 FROSTED GRID + TIMER
                // =============================================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AcFeatureGlassTile(
                        label = "Đảo dọc",
                        icon = Icons.Rounded.SwapVert,
                        active = state.power && state.swingVertical,
                        accent = primaryAccent,
                        onClick = { onUpdateAcState(state.copy(power = true, swingVertical = !state.swingVertical), false) },
                        modifier = Modifier.weight(1f)
                    )
                    AcFeatureGlassTile(
                        label = "Đảo ngang",
                        icon = Icons.Rounded.SwapHoriz,
                        active = state.power && state.swingHorizontal,
                        accent = primaryAccent,
                        onClick = { onUpdateAcState(state.copy(power = true, swingHorizontal = !state.swingHorizontal), false) },
                        modifier = Modifier.weight(1f)
                    )
                    AcFeatureGlassTile(
                        label = "Turbo",
                        icon = Icons.Rounded.Bolt,
                        active = state.power && state.turbo,
                        accent = WarmAmber,
                        onClick = { onUpdateAcState(state.copy(power = true, turbo = !state.turbo, sleep = false), false) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AcFeatureGlassTile(
                        label = "Ngủ ngon",
                        icon = Icons.Rounded.Bedtime,
                        active = state.power && state.sleep,
                        accent = Color(0xFF818CF8),
                        onClick = { onUpdateAcState(state.copy(power = true, sleep = !state.sleep, turbo = false), false) },
                        modifier = Modifier.weight(1f)
                    )
                    AcFeatureGlassTile(
                        label = "Tiết kiệm",
                        icon = Icons.Rounded.Eco,
                        active = state.power && state.eco,
                        accent = MintGreen,
                        onClick = { onUpdateAcState(state.copy(power = true, eco = !state.eco), false) },
                        modifier = Modifier.weight(1f)
                    )
                    AcFeatureGlassTile(
                        label = if (state.ledDisplay) "Đèn LED" else "Tắt LED",
                        icon = Icons.Rounded.Flare,
                        active = state.power && state.ledDisplay,
                        accent = CoolCyan,
                        onClick = { onUpdateAcState(state.copy(power = true, ledDisplay = !state.ledDisplay), false) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Sleek Timer Pill Bar
                Surface(
                    onClick = {
                        val steps = listOf(0, 1, 2, 3, 4, 6, 8)
                        val nextHrs = steps[(steps.indexOf(state.timerHours) + 1) % steps.size]
                        onUpdateAcState(state.copy(power = true, timerHours = nextHrs), false)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = if (state.timerHours > 0) primaryAccent.copy(alpha = 0.16f) else ext.cardSurface,
                    border = BorderStroke(1.dp, if (state.timerHours > 0) primaryAccent else ext.glassBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = primaryAccent)
                            Text("Hẹn giờ tự động tắt", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = if (state.timerHours == 0) "Tắt" else "Sau ${state.timerHours} giờ",
                            style = MaterialTheme.typography.labelLarge,
                            color = primaryAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showProfileSheet && alternativeProfiles.isNotEmpty()) {
        ProfileSwitcherSheet(
            brandName = remote.brand,
            currentProfileId = remote.profileId,
            profiles = alternativeProfiles,
            onSelectProfile = { selected ->
                onSwitchProfile(selected)
                showProfileSheet = false
            },
            onDismiss = { showProfileSheet = false },
            onLaunchAutoScan = onLaunchAutoScan
        )
    }
}

@Composable
private fun CircleTactileButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val ext = LocalExtendedColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "temp_btn_scale"
    )
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = ext.cardSurface,
        border = BorderStroke(1.dp, ext.glassBorder),
        shadowElevation = 4.dp,
        modifier = Modifier
            .size(66.dp)
            .scale(scale)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun AcFeatureGlassTile(
    label: String,
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "feat_scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .height(74.dp)
            .scale(scale),
        shape = RoundedCornerShape(20.dp),
        color = if (active) accent.copy(alpha = 0.18f) else ext.cardSurface,
        border = BorderStroke(1.dp, if (active) accent.copy(alpha = 0.7f) else ext.glassBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) accent else ext.subtleText,
                    modifier = Modifier.size(21.dp)
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (active) accent else ext.glassBorder)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) MaterialTheme.colorScheme.onSurface else ext.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Start)
            )
        }
    }
}

@Composable
private fun MiniStatusBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.2f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

private fun acModeIcon(mode: AcMode): ImageVector = when (mode) {
    AcMode.COOL -> Icons.Rounded.AcUnit
    AcMode.DRY -> Icons.Rounded.WaterDrop
    AcMode.FAN -> Icons.Rounded.Air
    AcMode.AUTO -> Icons.Rounded.AutoMode
    AcMode.HEAT -> Icons.Rounded.WbSunny
}
