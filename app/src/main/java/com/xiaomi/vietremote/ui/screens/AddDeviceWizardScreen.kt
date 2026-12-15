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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xiaomi.vietremote.data.IrDatabase
import com.xiaomi.vietremote.model.BrandEntry
import com.xiaomi.vietremote.model.DeviceCategory
import com.xiaomi.vietremote.model.RemoteButton
import com.xiaomi.vietremote.model.RemoteButtonRole
import com.xiaomi.vietremote.model.RemoteProfile
import com.xiaomi.vietremote.ui.components.IrPulseIndicator
import com.xiaomi.vietremote.ui.components.SignalStatusBanner
import com.xiaomi.vietremote.ui.components.categoryColor
import com.xiaomi.vietremote.ui.components.categoryIcon
import com.xiaomi.vietremote.ui.components.normalizeVietnamese
import com.xiaomi.vietremote.ui.theme.MintGreen
import com.xiaomi.vietremote.ui.theme.PowerCoral
import com.xiaomi.vietremote.viewmodel.RemoteUiState

private val PRESET_ROOMS = listOf("Phòng khách", "Phòng ngủ", "Phòng ngủ 2", "Phòng bếp", "Phòng làm việc", "Văn phòng")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDeviceWizardScreen(
    initialCategory: DeviceCategory?,
    uiState: RemoteUiState,
    onBack: () -> Unit,
    onTestAcProfile: (RemoteProfile, Boolean) -> Unit,
    onTestButton: (String, RemoteButton) -> Unit,
    onSavePairedRemote: (RemoteProfile, String, String) -> Unit,
    onOpenDiyLab: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var selectedBrand by remember { mutableStateOf<BrandEntry?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var profileIdx by remember { mutableIntStateOf(0) }
    var confirmingSave by remember { mutableStateOf(false) }
    var deviceName by remember { mutableStateOf("") }
    var selectedRoom by remember { mutableStateOf("Phòng khách") }

    val title = when {
        selectedCategory == null -> "Chọn loại thiết bị"
        selectedBrand == null -> "Chọn hãng ${selectedCategory!!.displayNameVi}"
        confirmingSave -> "Lưu điều khiển"
        else -> "Dò mã ${selectedBrand!!.name}"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = {
                        when {
                            confirmingSave -> confirmingSave = false
                            selectedBrand != null -> {
                                selectedBrand = null
                                profileIdx = 0
                            }
                            selectedCategory != null && initialCategory == null -> {
                                selectedCategory = null
                                searchQuery = ""
                            }
                            else -> onBack()
                        }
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
                .padding(horizontal = 16.dp)
        ) {
            if (!uiState.lastTransmitBanner.isNullOrBlank()) {
                SignalStatusBanner(bannerText = uiState.lastTransmitBanner)
                Spacer(modifier = Modifier.height(10.dp))
            }

            when {
                // STEP 1: Choose category
                selectedCategory == null -> {
                    val categories = DeviceCategory.entries
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(categories) { cat ->
                            CategoryCard(
                                category = cat,
                                onClick = {
                                    if (cat == DeviceCategory.CUSTOM) {
                                        onOpenDiyLab()
                                    } else {
                                        selectedCategory = cat
                                        searchQuery = ""
                                    }
                                }
                            )
                        }
                    }
                }

                // STEP 2: Search & Pick Brand
                selectedBrand == null -> {
                    val allBrands = remember(selectedCategory) {
                        IrDatabase.getBrandsForCategory(selectedCategory!!)
                    }
                    val filteredBrands = remember(allBrands, searchQuery) {
                        if (searchQuery.isBlank()) allBrands else {
                            val q = normalizeVietnamese(searchQuery.trim())
                            allBrands.filter { b ->
                                normalizeVietnamese(b.name).contains(q) ||
                                    b.aliases.any { normalizeVietnamese(it).contains(q) }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Tìm hãng (vd: Daikin, Casper, Samsung, FPT...)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Xóa")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredBrands) { brand ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        selectedBrand = brand
                                        profileIdx = 0
                                        confirmingSave = false
                                        deviceName = "${selectedCategory!!.shortNameVi} ${brand.name}"
                                    },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = brand.name,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            if (brand.isPopularInVietnam) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = "Phổ biến",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${brand.profiles.size} bộ mã hồng ngoại khả dụng",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // STEP 3B: Name & Save confirmed remote
                confirmingSave -> {
                    val activeProfile = selectedBrand!!.profiles[profileIdx.coerceIn(0, selectedBrand!!.profiles.lastIndex)]
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "Hoàn tất ghép nối",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Đã chọn bộ mã: ${activeProfile.modelLabelVi}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedTextField(
                                value = deviceName,
                                onValueChange = { deviceName = it },
                                label = { Text("Tên điều khiển") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Chọn phòng đặt thiết bị",
                                style = MaterialTheme.typography.labelLarge
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(PRESET_ROOMS) { room ->
                                    FilterChip(
                                        selected = selectedRoom == room,
                                        onClick = { selectedRoom = room },
                                        label = { Text(room) }
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    onSavePairedRemote(activeProfile, deviceName, selectedRoom)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Lưu và sử dụng ngay")
                            }
                        }
                    }
                }

                // STEP 3A: Mi Remote-style Live IR Code Matching Test
                else -> {
                    val profiles = selectedBrand!!.profiles
                    val safeIdx = profileIdx.coerceIn(0, profiles.lastIndex)
                    val activeProfile = profiles[safeIdx]

                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Bộ mã ${safeIdx + 1} / ${profiles.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }

                            Text(
                                text = activeProfile.modelLabelVi,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sensors,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Hướng đỉnh máy Xiaomi 14 về thiết bị và bấm thử nút bên dưới",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Giant circular test Power button
                            Surface(
                                onClick = {
                                    if (activeProfile.category == DeviceCategory.AC) {
                                        onTestAcProfile(activeProfile, true)
                                    } else {
                                        val testBtn = activeProfile.buttons.firstOrNull {
                                            it.role == RemoteButtonRole.POWER || it.role == RemoteButtonRole.SHUTTER
                                        } ?: activeProfile.buttons.firstOrNull()
                                        if (testBtn != null) {
                                            onTestButton(activeProfile.brand, testBtn)
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = PowerCoral,
                                contentColor = MaterialTheme.colorScheme.onError,
                                shadowElevation = 6.dp,
                                modifier = Modifier.size(116.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PowerSettingsNew,
                                        contentDescription = "Bấm thử",
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = if (activeProfile.category == DeviceCategory.AC) "Thử BẬT" else "Bấm thử",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            // Secondary verification test buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (activeProfile.category == DeviceCategory.AC) {
                                    OutlinedButton(
                                        onClick = { onTestAcProfile(activeProfile, false) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Thử TẮT điều hòa")
                                    }
                                } else {
                                    val volBtn = activeProfile.buttons.firstOrNull { it.role == RemoteButtonRole.VOL_UP }
                                    val muteBtn = activeProfile.buttons.firstOrNull { it.role == RemoteButtonRole.MUTE }
                                    if (volBtn != null) {
                                        OutlinedButton(
                                            onClick = { onTestButton(activeProfile.brand, volBtn) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Âm lượng +")
                                        }
                                    }
                                    if (muteBtn != null) {
                                        OutlinedButton(
                                            onClick = { onTestButton(activeProfile.brand, muteBtn) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Tắt tiếng")
                                        }
                                    }
                                }
                            }

                            if (activeProfile.notesVi.isNotBlank()) {
                                Text(
                                    text = activeProfile.notesVi,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Thiết bị có phản hồi (kêu bíp / bật / đổi) không?",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (profiles.size > 1) {
                            OutlinedButton(
                                onClick = { profileIdx = (safeIdx + 1) % profiles.size },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Không, thử mã tiếp")
                            }
                        }
                        Button(
                            onClick = { confirmingSave = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MintGreen)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Có! Lưu lại")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(
    category: DeviceCategory,
    onClick: () -> Unit
) {
    val accent = categoryColor(category)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = category.displayNameVi,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = category.descriptionVi,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
