package com.xiaomi.vietremote.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xiaomi.vietremote.data.IrDatabase
import com.xiaomi.vietremote.model.AcMode
import com.xiaomi.vietremote.model.AcState
import com.xiaomi.vietremote.model.DeviceCategory
import com.xiaomi.vietremote.model.SavedRemote
import com.xiaomi.vietremote.ui.components.GlassCard
import com.xiaomi.vietremote.ui.components.IrPulseIndicator
import com.xiaomi.vietremote.ui.components.SignalStatusBanner
import com.xiaomi.vietremote.ui.components.categoryColor
import com.xiaomi.vietremote.ui.components.categoryGradient
import com.xiaomi.vietremote.ui.components.categoryIcon
import com.xiaomi.vietremote.ui.theme.CoolCyan
import com.xiaomi.vietremote.ui.theme.LocalExtendedColors
import com.xiaomi.vietremote.ui.theme.MintGreen
import com.xiaomi.vietremote.ui.theme.PowerCoral
import com.xiaomi.vietremote.ui.theme.WarmAmber
import com.xiaomi.vietremote.ui.theme.XiaomiBlue
import com.xiaomi.vietremote.viewmodel.RemoteUiState

@Composable
fun HomeScreen(
    uiState: RemoteUiState,
    onSelectRoom: (String) -> Unit,
    onOpenRemote: (SavedRemote) -> Unit,
    onQuickPower: (SavedRemote) -> Unit,
    onQuickAcTempChange: (SavedRemote, AcState) -> Unit,
    onAddDevice: (DeviceCategory?) -> Unit,
    onLaunchAutoScan: () -> Unit,
    onTogglePin: (String) -> Unit,
    onRenameRemote: (String, String, String) -> Unit,
    onDeleteRemote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    var editingRemote by remember { mutableStateOf<SavedRemote?>(null) }

    val activeCount = remember(uiState.savedRemotes) {
        uiState.savedRemotes.count { it.category == DeviceCategory.AC && it.acState.power }
    }

    Box(
        modifier = modifier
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
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Flagship Smart Home Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(XiaomiBlue, CoolCyan))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sensors,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Điều Khiển Việt",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${uiState.savedRemotes.size} thiết bị • $activeCount đang hoạt động",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.subtleText
                            )
                        }
                    }

                    IrPulseIndicator(
                        isTransmitting = uiState.isTransmitting,
                        hasIrHardware = uiState.hardwareInfo?.hasIrEmitter == true
                    )
                }
            }

            if (!uiState.lastTransmitBanner.isNullOrBlank()) {
                item {
                    SignalStatusBanner(bannerText = uiState.lastTransmitBanner)
                }
            }

            // 1-Tap Flagship Auto-Scan AC Hero Banner
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onLaunchAutoScan),
                    shape = RoundedCornerShape(22.dp),
                    accentGlow = CoolCyan
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(XiaomiBlue, CoolCyan))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quét tự động tìm mã điều hòa",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Thử lần lượt 29 giao thức (Casper, Mitsubishi, Daikin...) • Kêu bíp là bấm Dừng",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.subtleText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = CoolCyan
                        )
                    }
                }
            }

            // Room Selector Pill Bar
            if (uiState.rooms.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.rooms) { room ->
                            val selected = uiState.selectedRoom == room
                            Surface(
                                onClick = { onSelectRoom(room) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else ext.cardSurface,
                                contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else ext.glassBorder
                                )
                            ) {
                                Text(
                                    text = room,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Smart Home 2-Column Device Tiles Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Thiết bị trong nhà",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${IrDatabase.totalBrandCount()} hãng • ${IrDatabase.totalProfileCount()} mã IR",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.subtleText
                    )
                }
            }

            if (uiState.filteredRemotes.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = "Chưa có điều khiển nào",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Chọn một danh mục bên dưới hoặc chạm nút Thêm mới để ghép nối điều hòa, tivi, quạt điện...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.subtleText
                            )
                        }
                    }
                }
            } else {
                val rows = uiState.filteredRemotes.chunked(2)
                items(rows) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { remote ->
                            SmartDeviceTile(
                                remote = remote,
                                onOpen = { onOpenRemote(remote) },
                                onQuickPower = { onQuickPower(remote) },
                                onQuickAcTempChange = { newState -> onQuickAcTempChange(remote, newState) },
                                onTogglePin = { onTogglePin(remote.id) },
                                onEdit = { editingRemote = remote },
                                onDelete = { onDeleteRemote(remote.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            // Add-new tile in empty 2nd slot for visual balance
                            AddDeviceGhostTile(
                                onClick = { onAddDevice(null) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Quick Category Discovery Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Thêm nhanh thiết bị",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val quickCategories = DeviceCategory.entries.filter { it != DeviceCategory.CUSTOM }
                        items(quickCategories) { cat ->
                            QuickCategoryTile(
                                category = cat,
                                onClick = { onAddDevice(cat) }
                            )
                        }
                    }
                }
            }
        }
    }

    editingRemote?.let { target ->
        RenameRemoteDialog(
            remote = target,
            onDismiss = { editingRemote = null },
            onConfirm = { newName, newRoom ->
                onRenameRemote(target.id, newName, newRoom)
                editingRemote = null
            }
        )
    }
}

@Composable
private fun SmartDeviceTile(
    remote: SavedRemote,
    onOpen: () -> Unit,
    onQuickPower: () -> Unit,
    onQuickAcTempChange: (AcState) -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    val isAc = remote.category == DeviceCategory.AC
    val isAcOn = isAc && remote.acState.power
    val activeAccent = when {
        isAcOn && remote.acState.mode == AcMode.HEAT -> WarmAmber
        isAcOn && remote.acState.mode == AcMode.FAN -> MintGreen
        isAcOn -> CoolCyan
        else -> null
    }
    val iconGradient = categoryGradient(remote.category)

    GlassCard(
        modifier = modifier
            .height(192.dp)
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(26.dp),
        accentGlow = activeAccent
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top row: Glowing Icon Badge + Quick Power Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            if (isAcOn) {
                                Brush.linearGradient(iconGradient)
                            } else {
                                Brush.linearGradient(
                                    listOf(
                                        categoryColor(remote.category).copy(alpha = 0.22f),
                                        categoryColor(remote.category).copy(alpha = 0.10f)
                                    )
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(remote.category),
                        contentDescription = null,
                        tint = if (isAcOn) Color.White else categoryColor(remote.category),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = onQuickPower,
                        shape = CircleShape,
                        color = if (isAcOn) MintGreen else PowerCoral.copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            if (isAcOn) MintGreen else PowerCoral.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = "Bật/Tắt nhanh",
                                tint = if (isAcOn) Color.White else PowerCoral,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Tùy chọn",
                                tint = ext.subtleText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (remote.isPinned) "Bỏ ghim" else "Ghim lên đầu") },
                                leadingIcon = {
                                    Icon(
                                        if (remote.isPinned) Icons.Rounded.StarBorder else Icons.Rounded.Star,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onTogglePin()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Đổi tên / phòng") },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Xóa điều khiển", color = PowerCoral) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = PowerCoral) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            // Middle: Device title & room
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = remote.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (remote.isPinned) {
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = WarmAmber,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = "${remote.roomName} • ${remote.brand}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bottom: Live AC inline temp controller OR Quick open pill
            if (isAc) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ext.pillBackground)
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            val next = (remote.acState.temperatureC - 1).coerceAtLeast(16)
                            onQuickAcTempChange(remote.acState.copy(power = true, temperatureC = next))
                        },
                        shape = CircleShape,
                        color = ext.cardSurface,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Giảm", modifier = Modifier.size(16.dp))
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isAcOn) "${remote.acState.temperatureC}°C" else "Đang tắt",
                            fontSize = if (isAcOn) 16.sp else 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isAcOn) CoolCyan else ext.subtleText
                        )
                        if (isAcOn) {
                            Text(
                                text = remote.acState.mode.shortNameVi,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.subtleText
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            val next = (remote.acState.temperatureC + 1).coerceAtMost(31)
                            onQuickAcTempChange(remote.acState.copy(power = true, temperatureC = next))
                        },
                        shape = CircleShape,
                        color = ext.cardSurface,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Tăng", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.pillBackground,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Chạm để điều khiển",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddDeviceGhostTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    Box(
        modifier = modifier
            .height(192.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(ext.cardSurface.copy(alpha = 0.5f))
            .border(1.dp, ext.glassBorder, RoundedCornerShape(26.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Thêm thiết bị",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = "Thêm thiết bị",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun QuickCategoryTile(
    category: DeviceCategory,
    onClick: () -> Unit
) {
    val ext = LocalExtendedColors.current
    val gradient = categoryGradient(category)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = ext.cardSurface,
        border = BorderStroke(1.dp, ext.glassBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(gradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = category.displayNameVi,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = category.shortNameVi,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun RenameRemoteDialog(
    remote: SavedRemote,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember(remote.id) { mutableStateOf(remote.displayName) }
    var room by remember(remote.id) { mutableStateOf(remote.roomName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chỉnh sửa điều khiển") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tên hiển thị") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Tên phòng") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, room) }) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}
