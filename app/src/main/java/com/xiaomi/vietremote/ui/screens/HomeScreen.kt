package com.xiaomi.vietremote.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xiaomi.vietremote.data.IrDatabase
import com.xiaomi.vietremote.model.DeviceCategory
import com.xiaomi.vietremote.model.SavedRemote
import com.xiaomi.vietremote.ui.components.IrPulseIndicator
import com.xiaomi.vietremote.ui.components.SignalStatusBanner
import com.xiaomi.vietremote.ui.components.categoryColor
import com.xiaomi.vietremote.ui.components.categoryIcon
import com.xiaomi.vietremote.ui.theme.MintGreen
import com.xiaomi.vietremote.ui.theme.PowerCoral
import com.xiaomi.vietremote.ui.theme.WarmAmber
import com.xiaomi.vietremote.viewmodel.RemoteUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: RemoteUiState,
    onSelectRoom: (String) -> Unit,
    onOpenRemote: (SavedRemote) -> Unit,
    onQuickPower: (SavedRemote) -> Unit,
    onAddDevice: (DeviceCategory?) -> Unit,
    onOpenDiyLab: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onTogglePin: (String) -> Unit,
    onRenameRemote: (String, String, String) -> Unit,
    onDeleteRemote: (String) -> Unit
) {
    var editingRemote by remember { mutableStateOf<SavedRemote?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Điều Khiển Việt",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${IrDatabase.totalBrandCount()} hãng • ${IrDatabase.totalProfileCount()} bộ mã IR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IrPulseIndicator(
                        isTransmitting = uiState.isTransmitting,
                        hasIrHardware = uiState.hardwareInfo?.hasIrEmitter == true
                    )
                    IconButton(onClick = onOpenDiyLab) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = "Nhập mã IR / DIY"
                        )
                    }
                    IconButton(onClick = onOpenDiagnostics) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Chẩn đoán Xiaomi 14 & Cài đặt"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onAddDevice(null) },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Thêm thiết bị") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!uiState.lastTransmitBanner.isNullOrBlank()) {
                item {
                    SignalStatusBanner(bannerText = uiState.lastTransmitBanner)
                }
            }

            // Room filter chips
            if (uiState.rooms.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.rooms) { room ->
                            FilterChip(
                                selected = uiState.selectedRoom == room,
                                onClick = { onSelectRoom(room) },
                                label = { Text(room) }
                            )
                        }
                    }
                }
            }

            // Quick add category strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Thêm nhanh theo loại thiết bị",
                        style = MaterialTheme.typography.titleMedium
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val quickCategories = DeviceCategory.entries.filter { it != DeviceCategory.CUSTOM }
                        items(quickCategories) { cat ->
                            QuickCategoryChip(
                                category = cat,
                                onClick = { onAddDevice(cat) }
                            )
                        }
                    }
                }
            }

            // My Remotes header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Điều khiển của tôi (${uiState.filteredRemotes.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = onOpenDiyLab) {
                        Text("Nhập file .ir / DIY")
                    }
                }
            }

            if (uiState.filteredRemotes.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Chưa có điều khiển nào",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Nhấn \"+ Thêm thiết bị\" để ghép nối điều hòa, tivi, quạt điện, đầu thu TV Box, đèn LED...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(uiState.filteredRemotes, key = { it.id }) { remote ->
                    SavedRemoteCard(
                        remote = remote,
                        onOpen = { onOpenRemote(remote) },
                        onQuickPower = { onQuickPower(remote) },
                        onTogglePin = { onTogglePin(remote.id) },
                        onEdit = { editingRemote = remote },
                        onDelete = { onDeleteRemote(remote.id) }
                    )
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
private fun QuickCategoryChip(
    category: DeviceCategory,
    onClick: () -> Unit
) {
    val accent = categoryColor(category)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .width(84.dp)
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = category.displayNameVi,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = category.shortNameVi,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SavedRemoteCard(
    remote: SavedRemote,
    onOpen: () -> Unit,
    onQuickPower: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = categoryColor(remote.category)
    var menuExpanded by remember { mutableStateOf(false) }

    val subtitle = when (remote.category) {
        DeviceCategory.AC -> {
            if (remote.acState.power) {
                "Đang bật • ${remote.acState.temperatureC}°C • ${remote.acState.mode.shortNameVi}"
            } else {
                "Đang tắt • ${remote.roomName} • ${remote.brand}"
            }
        }
        else -> "${remote.roomName} • ${remote.brand}"
    }

    val isPowerActive = remote.category == DeviceCategory.AC && remote.acState.power

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(remote.category),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = remote.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (remote.isPinned) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Đã ghim",
                            tint = WarmAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isPowerActive) MintGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isPowerActive) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Quick Power toggle right on card
            Surface(
                onClick = onQuickPower,
                shape = CircleShape,
                color = if (isPowerActive) MintGreen.copy(alpha = 0.18f) else PowerCoral.copy(alpha = 0.14f),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Bật/Tắt nhanh",
                        tint = if (isPowerActive) MintGreen else PowerCoral,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Tùy chọn"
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
