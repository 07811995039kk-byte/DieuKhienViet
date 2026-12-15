package com.xiaomi.vietremote.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xiaomi.vietremote.model.DeviceCategory
import com.xiaomi.vietremote.model.RemoteButton
import com.xiaomi.vietremote.model.RemoteButtonRole
import com.xiaomi.vietremote.model.RemoteProfile
import com.xiaomi.vietremote.model.SavedRemote
import com.xiaomi.vietremote.ui.components.GlassCard
import com.xiaomi.vietremote.ui.components.IrPulseIndicator
import com.xiaomi.vietremote.ui.components.ProfileSwitcherSheet
import com.xiaomi.vietremote.ui.components.RemoteActionButton
import com.xiaomi.vietremote.ui.components.SignalStatusBanner
import com.xiaomi.vietremote.ui.components.categoryColor
import com.xiaomi.vietremote.ui.theme.CoolCyan
import com.xiaomi.vietremote.ui.theme.LocalExtendedColors
import com.xiaomi.vietremote.ui.theme.MintGreen
import com.xiaomi.vietremote.ui.theme.PowerCoral
import com.xiaomi.vietremote.ui.theme.XiaomiBlue
import com.xiaomi.vietremote.viewmodel.RemoteUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StandardRemoteScreen(
    remote: SavedRemote,
    profile: RemoteProfile?,
    alternativeProfiles: List<RemoteProfile>,
    uiState: RemoteUiState,
    onBack: () -> Unit,
    onPressButton: (RemoteButton) -> Unit,
    onSwitchProfile: (RemoteProfile) -> Unit
) {
    val ext = LocalExtendedColors.current
    val accent = categoryColor(remote.category)
    val buttons = remember(remote, profile) {
        if (remote.category == DeviceCategory.CUSTOM) remote.customButtons else profile?.buttons.orEmpty()
    }
    val byRole = remember(buttons) { buttons.associateBy { it.role } }
    var showNumpad by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

    val isNavigationCategory = remote.category in setOf(
        DeviceCategory.TV,
        DeviceCategory.STB,
        DeviceCategory.PROJECTOR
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
                            text = "${remote.roomName} • ${profile?.modelLabelVi ?: remote.brand}",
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
                                    text = "Mã #${profile?.codeIndex ?: 1}",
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
                            accent.copy(alpha = if (ext.isDark) 0.16f else 0.10f),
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
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!uiState.lastTransmitBanner.isNullOrBlank()) {
                    SignalStatusBanner(bannerText = uiState.lastTransmitBanner)
                }

                if (buttons.isEmpty()) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Chưa có nút bấm nào cho điều khiển này.",
                            modifier = Modifier.padding(24.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (isNavigationCategory) {
                    TvAndBoxRemoteLayout(
                        byRole = byRole,
                        showNumpad = showNumpad,
                        onToggleNumpad = { showNumpad = !showNumpad },
                        onPress = onPressButton
                    )
                } else {
                    AdaptiveGridRemoteLayout(
                        category = remote.category,
                        buttons = buttons,
                        onPress = onPressButton
                    )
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
            onDismiss = { showProfileSheet = false }
        )
    }
}

@Composable
private fun TvAndBoxRemoteLayout(
    byRole: Map<RemoteButtonRole, RemoteButton>,
    showNumpad: Boolean,
    onToggleNumpad: () -> Unit,
    onPress: (RemoteButton) -> Unit
) {
    val ext = LocalExtendedColors.current

    // Top Hardware Action Dock
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        byRole[RemoteButtonRole.POWER]?.let { btn ->
            RemoteActionButton(
                label = "Nguồn",
                icon = Icons.Rounded.PowerSettingsNew,
                onClick = { onPress(btn) },
                containerColor = PowerCoral,
                contentColor = Color.White,
                activeAccent = PowerCoral,
                modifier = Modifier.weight(1f)
            )
        }
        byRole[RemoteButtonRole.INPUT]?.let { btn ->
            RemoteActionButton(
                label = "Nguồn vào",
                icon = Icons.Rounded.Input,
                onClick = { onPress(btn) },
                modifier = Modifier.weight(1f)
            )
        }
        byRole[RemoteButtonRole.MUTE]?.let { btn ->
            RemoteActionButton(
                label = "Tắt tiếng",
                icon = Icons.AutoMirrored.Rounded.VolumeOff,
                onClick = { onPress(btn) },
                modifier = Modifier.weight(1f)
            )
        }
        if (byRole.containsKey(RemoteButtonRole.NUM_1)) {
            RemoteActionButton(
                label = if (showNumpad) "Ẩn số" else "Phím số",
                icon = Icons.Rounded.Dialpad,
                onClick = onToggleNumpad,
                containerColor = if (showNumpad) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else ext.cardElevated,
                contentColor = if (showNumpad) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                activeAccent = if (showNumpad) MaterialTheme.colorScheme.primary else null,
                modifier = Modifier.weight(1f)
            )
        }
    }

    // Expandable Frosted Numpad 0..9
    if (showNumpad) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val rows = listOf(
                    listOf(RemoteButtonRole.NUM_1, RemoteButtonRole.NUM_2, RemoteButtonRole.NUM_3),
                    listOf(RemoteButtonRole.NUM_4, RemoteButtonRole.NUM_5, RemoteButtonRole.NUM_6),
                    listOf(RemoteButtonRole.NUM_7, RemoteButtonRole.NUM_8, RemoteButtonRole.NUM_9),
                    listOf(RemoteButtonRole.INFO, RemoteButtonRole.NUM_0, RemoteButtonRole.EXIT)
                )
                rows.forEach { r ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        r.forEach { role ->
                            val b = byRole[role]
                            if (b != null) {
                                Surface(
                                    onClick = { onPress(b) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = ext.cardElevated,
                                    border = BorderStroke(1.dp, ext.glassBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = b.labelVi,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    // Sculpted Siri / Mi Remote Pro Circular Touch D-Pad
    if (byRole.containsKey(RemoteButtonRole.UP) || byRole.containsKey(RemoteButtonRole.OK)) {
        Box(
            modifier = Modifier
                .size(252.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(ext.cardElevated, ext.cardSurface)
                    )
                )
                .border(
                    1.5.dp,
                    Brush.verticalGradient(listOf(ext.glassBorder, ext.glassBorder.copy(alpha = 0.25f))),
                    CircleShape
                )
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            // Subtle inner guide ring
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .border(1.dp, ext.glassBorder.copy(alpha = 0.5f), CircleShape)
            )

            byRole[RemoteButtonRole.UP]?.let { btn ->
                IconButton(
                    onClick = { onPress(btn) },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .size(58.dp)
                ) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Lên", modifier = Modifier.size(34.dp))
                }
            }
            byRole[RemoteButtonRole.DOWN]?.let { btn ->
                IconButton(
                    onClick = { onPress(btn) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(58.dp)
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Xuống", modifier = Modifier.size(34.dp))
                }
            }
            byRole[RemoteButtonRole.LEFT]?.let { btn ->
                IconButton(
                    onClick = { onPress(btn) },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(58.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Trái", modifier = Modifier.size(34.dp))
                }
            }
            byRole[RemoteButtonRole.RIGHT]?.let { btn ->
                IconButton(
                    onClick = { onPress(btn) },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(58.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Phải", modifier = Modifier.size(34.dp))
                }
            }

            byRole[RemoteButtonRole.OK]?.let { btn ->
                val okInteraction = remember { MutableInteractionSource() }
                val okPressed by okInteraction.collectIsPressedAsState()
                val okScale by animateFloatAsState(
                    targetValue = if (okPressed) 0.90f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessHigh),
                    label = "ok_dome_scale"
                )
                Surface(
                    onClick = { onPress(btn) },
                    interactionSource = okInteraction,
                    shape = CircleShape,
                    color = Color.Transparent,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .size(88.dp)
                        .scale(okScale)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(XiaomiBlue, CoolCyan)))
                        .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "OK",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }

    // Sculpted Dual Rockers (Volume | Home/Menu/Back | Channel)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SculptedRocker(
            title = "Âm lượng",
            topBtn = byRole[RemoteButtonRole.VOL_UP],
            bottomBtn = byRole[RemoteButtonRole.VOL_DOWN],
            topIcon = Icons.AutoMirrored.Rounded.VolumeUp,
            bottomIcon = Icons.AutoMirrored.Rounded.VolumeDown,
            onPress = onPress,
            modifier = Modifier.weight(1f)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            byRole[RemoteButtonRole.HOME]?.let { btn ->
                RemoteActionButton(
                    label = btn.labelVi,
                    icon = Icons.Rounded.Home,
                    onClick = { onPress(btn) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 56.dp
                )
            }
            byRole[RemoteButtonRole.MENU]?.let { btn ->
                RemoteActionButton(
                    label = btn.labelVi,
                    icon = Icons.Rounded.Menu,
                    onClick = { onPress(btn) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 56.dp
                )
            }
            byRole[RemoteButtonRole.BACK]?.let { btn ->
                RemoteActionButton(
                    label = "Quay lại",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    onClick = { onPress(btn) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 56.dp
                )
            }
        }

        val chUp = byRole[RemoteButtonRole.CH_UP] ?: byRole[RemoteButtonRole.KEYSTONE_UP]
        val chDown = byRole[RemoteButtonRole.CH_DOWN] ?: byRole[RemoteButtonRole.KEYSTONE_DOWN]
        val rockerTitle = if (byRole.containsKey(RemoteButtonRole.CH_UP)) "Kênh" else "Góc chiếu"
        SculptedRocker(
            title = rockerTitle,
            topBtn = chUp,
            bottomBtn = chDown,
            topIcon = Icons.Rounded.KeyboardArrowUp,
            bottomIcon = Icons.Rounded.KeyboardArrowDown,
            onPress = onPress,
            modifier = Modifier.weight(1f)
        )
    }

    // Bottom Media & Utilities Row
    val mediaButtons = listOfNotNull(
        byRole[RemoteButtonRole.REWIND],
        byRole[RemoteButtonRole.PLAY_PAUSE],
        byRole[RemoteButtonRole.FAST_FORWARD],
        byRole[RemoteButtonRole.FREEZE],
        byRole[RemoteButtonRole.EXIT],
        byRole[RemoteButtonRole.INFO]
    ).distinctBy { it.id }

    if (mediaButtons.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            mediaButtons.take(4).forEach { btn ->
                RemoteActionButton(
                    label = btn.labelVi,
                    icon = iconForRole(btn.role),
                    onClick = { onPress(btn) },
                    modifier = Modifier.weight(1f),
                    height = 58.dp
                )
            }
        }
    }
}

@Composable
private fun SculptedRocker(
    title: String,
    topBtn: RemoteButton?,
    bottomBtn: RemoteButton?,
    topIcon: ImageVector,
    bottomIcon: ImageVector,
    onPress: (RemoteButton) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    Surface(
        modifier = modifier.height(188.dp),
        shape = RoundedCornerShape(30.dp),
        color = ext.cardSurface,
        border = BorderStroke(1.dp, ext.glassBorder),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = { topBtn?.let(onPress) },
                enabled = topBtn != null,
                modifier = Modifier.size(58.dp)
            ) {
                Icon(topIcon, contentDescription = "$title +", modifier = Modifier.size(28.dp))
            }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                color = ext.glassBorder
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = ext.subtleText,
                fontWeight = FontWeight.SemiBold
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                color = ext.glassBorder
            )
            IconButton(
                onClick = { bottomBtn?.let(onPress) },
                enabled = bottomBtn != null,
                modifier = Modifier.size(58.dp)
            ) {
                Icon(bottomIcon, contentDescription = "$title -", modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun AdaptiveGridRemoteLayout(
    category: DeviceCategory,
    buttons: List<RemoteButton>,
    onPress: (RemoteButton) -> Unit
) {
    val primaryBtn = buttons.firstOrNull {
        it.role == RemoteButtonRole.POWER || it.role == RemoteButtonRole.SHUTTER
    }
    val remaining = if (primaryBtn != null) buttons.filterNot { it.id == primaryBtn.id } else buttons

    if (primaryBtn != null) {
        val isShutter = primaryBtn.role == RemoteButtonRole.SHUTTER
        val domeColor = if (isShutter) XiaomiBlue else PowerCoral
        Box(
            modifier = Modifier
                .size(134.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(domeColor.copy(alpha = 0.28f), Color.Transparent))),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                onClick = { onPress(primaryBtn) },
                shape = CircleShape,
                color = domeColor,
                contentColor = Color.White,
                shadowElevation = 10.dp,
                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier.size(104.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isShutter) Icons.Rounded.PhotoCamera else Icons.Rounded.PowerSettingsNew,
                        contentDescription = primaryBtn.labelVi,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = primaryBtn.labelVi,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Special glowing color swatch row for RGB LED Strips
    val colorRoles = setOf(
        RemoteButtonRole.COLOR_RED,
        RemoteButtonRole.COLOR_GREEN,
        RemoteButtonRole.COLOR_BLUE,
        RemoteButtonRole.COLOR_WHITE
    )
    val colorBtns = remaining.filter { it.role in colorRoles }
    val otherBtns = if (category == DeviceCategory.LIGHT && colorBtns.isNotEmpty()) {
        remaining.filterNot { it.role in colorRoles }
    } else {
        remaining
    }

    if (category == DeviceCategory.LIGHT && colorBtns.isNotEmpty()) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Bảng màu nhanh RGB",
                    style = MaterialTheme.typography.labelLarge,
                    color = LocalExtendedColors.current.subtleText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    colorBtns.forEach { btn ->
                        val (bg, fg) = buttonColorsForRole(btn.role)
                        Surface(
                            onClick = { onPress(btn) },
                            shape = CircleShape,
                            color = bg,
                            contentColor = fg,
                            shadowElevation = 6.dp,
                            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.45f)),
                            modifier = Modifier.size(62.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = btn.labelVi.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    otherBtns.chunked(2).forEach { rowBtns ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rowBtns.forEach { btn ->
                val (bg, fg) = buttonColorsForRole(btn.role)
                RemoteActionButton(
                    label = btn.labelVi,
                    icon = iconForRole(btn.role),
                    onClick = { onPress(btn) },
                    containerColor = bg,
                    contentColor = fg,
                    height = 74.dp,
                    modifier = Modifier.weight(1f)
                )
            }
            if (rowBtns.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun buttonColorsForRole(role: RemoteButtonRole): Pair<Color, Color> {
    val ext = LocalExtendedColors.current
    return when (role) {
        RemoteButtonRole.COLOR_RED -> Color(0xFFFF3B30) to Color.White
        RemoteButtonRole.COLOR_GREEN -> MintGreen to Color.White
        RemoteButtonRole.COLOR_BLUE -> XiaomiBlue to Color.White
        RemoteButtonRole.COLOR_WHITE -> Color(0xFFF8FAFC) to Color(0xFF0F172A)
        RemoteButtonRole.POWER -> PowerCoral to Color.White
        else -> ext.cardElevated to MaterialTheme.colorScheme.onSurface
    }
}

private fun iconForRole(role: RemoteButtonRole): ImageVector = when (role) {
    RemoteButtonRole.POWER -> Icons.Rounded.PowerSettingsNew
    RemoteButtonRole.MUTE -> Icons.AutoMirrored.Rounded.VolumeOff
    RemoteButtonRole.VOL_UP -> Icons.AutoMirrored.Rounded.VolumeUp
    RemoteButtonRole.VOL_DOWN -> Icons.AutoMirrored.Rounded.VolumeDown
    RemoteButtonRole.INPUT -> Icons.Rounded.Input
    RemoteButtonRole.PLAY_PAUSE -> Icons.Rounded.PlayArrow
    RemoteButtonRole.REWIND -> Icons.Rounded.FastRewind
    RemoteButtonRole.FAST_FORWARD -> Icons.Rounded.FastForward
    RemoteButtonRole.PREV -> Icons.Rounded.SkipPrevious
    RemoteButtonRole.NEXT -> Icons.Rounded.SkipNext
    RemoteButtonRole.SPEED, RemoteButtonRole.SPEED_UP, RemoteButtonRole.SPEED_DOWN -> Icons.Rounded.Speed
    RemoteButtonRole.SWING -> Icons.Rounded.SwapHoriz
    RemoteButtonRole.TIMER -> Icons.Rounded.Timer
    RemoteButtonRole.SLEEP -> Icons.Rounded.Bedtime
    RemoteButtonRole.MODE, RemoteButtonRole.ION -> Icons.Rounded.Air
    RemoteButtonRole.BRIGHT_UP, RemoteButtonRole.BRIGHT_DOWN,
    RemoteButtonRole.EFFECT_FLASH, RemoteButtonRole.EFFECT_STROBE,
    RemoteButtonRole.EFFECT_FADE, RemoteButtonRole.EFFECT_SMOOTH,
    RemoteButtonRole.COLOR_RED, RemoteButtonRole.COLOR_GREEN,
    RemoteButtonRole.COLOR_BLUE, RemoteButtonRole.COLOR_WHITE -> Icons.Rounded.Lightbulb
    RemoteButtonRole.SHUTTER, RemoteButtonRole.SHUTTER_2S -> Icons.Rounded.PhotoCamera
    RemoteButtonRole.RECORD -> Icons.Rounded.Videocam
    RemoteButtonRole.INFO -> Icons.Rounded.Info
    RemoteButtonRole.EXIT -> Icons.Rounded.Close
    RemoteButtonRole.BASS_UP -> Icons.Rounded.Add
    RemoteButtonRole.BASS_DOWN -> Icons.Rounded.Remove
    else -> Icons.Rounded.Tune
}
