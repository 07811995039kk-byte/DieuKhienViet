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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.xiaomi.vietremote.ui.components.GlassCard
import com.xiaomi.vietremote.ui.components.IrPulseIndicator
import com.xiaomi.vietremote.ui.components.SignalStatusBanner
import com.xiaomi.vietremote.ui.components.categoryGradient
import com.xiaomi.vietremote.ui.components.categoryIcon
import com.xiaomi.vietremote.ui.components.normalizeVietnamese
import com.xiaomi.vietremote.ui.theme.CoolCyan
import com.xiaomi.vietremote.ui.theme.LocalExtendedColors
import com.xiaomi.vietremote.ui.theme.MintGreen
import com.xiaomi.vietremote.ui.theme.PowerCoral
import com.xiaomi.vietremote.ui.theme.XiaomiBlue
import com.xiaomi.vietremote.viewmodel.RemoteUiState

private val PRESET_ROOMS = listOf("Phòng khách", "Phòng ngủ", "Phòng ngủ 2", "Phòng bếp", "Phòng làm việc", "Văn phòng")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDeviceWizardScreen(
    initialCategory: DeviceCategory?,
    uiState: RemoteUiState,
    showBackButton: Boolean = true,
    onBack: () -> Unit,
    onTestAcProfile: (RemoteProfile, Boolean) -> Unit,
    onTestButton: (String, RemoteButton) -> Unit,
    onSavePairedRemote: (RemoteProfile, String, String) -> Unit,
    onOpenDiyLab: () -> Unit,
    onLaunchAutoScan: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var selectedBrand by remember { mutableStateOf<BrandEntry?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var profileIdx by remember { mutableIntStateOf(0) }
    var confirmingSave by remember { mutableStateOf(false) }
    var deviceName by remember { mutableStateOf("") }
    var selectedRoom by remember { mutableStateOf("Phòng khách") }

    val stepNumber = when {
        selectedCategory == null -> 1
        selectedBrand == null -> 2
        else -> 3
    }

    val title = when {
        selectedCategory == null -> "Thêm thiết bị mới"
        selectedBrand == null -> "Chọn hãng ${selectedCategory!!.displayNameVi}"
        confirmingSave -> "Đặt tên & Lưu"
        else -> "Dò mã ${selectedBrand!!.name}"
    }

    val canStepBack = confirmingSave || selectedBrand != null || (selectedCategory != null && initialCategory == null)

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "Bước $stepNumber / 3",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.subtleText
                        )
                    }
                },
                navigationIcon = {
                    if (showBackButton || canStepBack) {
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ext.canvasDeep)
                .padding(innerPadding)
                .padding(horizontal = 18.dp)
        ) {
            // Sleek 3-step progress bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (s in 1..3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (s <= stepNumber) {
                                    Brush.horizontalGradient(listOf(XiaomiBlue, CoolCyan))
                                } else {
                                    Brush.horizontalGradient(listOf(ext.glassBorder, ext.glassBorder))
                                }
                            )
                    )
                }
            }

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
                        contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp)
                    ) {
                        items(categories) { cat ->
                            CategoryGlassCard(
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
                    val popularBrands = remember(allBrands) {
                        allBrands.filter { it.isPopularInVietnam }.take(8)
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
                        placeholder = { Text("Tìm hãng hoặc mã remote (Casper, YKR-H, RG57...)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Xóa")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (selectedCategory == DeviceCategory.AC) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onLaunchAutoScan(null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoolCyan,
                                contentColor = Color(0xFF06131F)
                            )
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Bật Quét Tự Động (29 giao thức)",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (searchQuery.isBlank() && popularBrands.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(popularBrands) { brand ->
                                Surface(
                                    onClick = {
                                        selectedBrand = brand
                                        profileIdx = 0
                                        confirmingSave = false
                                        deviceName = "${selectedCategory!!.shortNameVi} ${brand.name}"
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = brand.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 104.dp)
                    ) {
                        items(filteredBrands) { brand ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        selectedBrand = brand
                                        profileIdx = 0
                                        confirmingSave = false
                                        deviceName = "${selectedCategory!!.shortNameVi} ${brand.name}"
                                    },
                                shape = RoundedCornerShape(18.dp),
                                color = ext.cardSurface,
                                border = BorderStroke(1.dp, ext.glassBorder)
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
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (brand.isPopularInVietnam) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = "Phổ biến VN",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${brand.profiles.size} bộ mã hồng ngoại khả dụng",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.subtleText
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = ext.subtleText
                                    )
                                }
                            }
                        }
                    }
                }

                // STEP 3B: Confirm Name & Room
                confirmingSave -> {
                    val activeProfile = selectedBrand!!.profiles[profileIdx.coerceIn(0, selectedBrand!!.profiles.lastIndex)]
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(text = "Hoàn tất ghép nối", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Bộ mã đã chọn: ${activeProfile.modelLabelVi}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedTextField(
                                value = deviceName,
                                onValueChange = { deviceName = it },
                                label = { Text("Tên hiển thị") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(text = "Chọn phòng", style = MaterialTheme.typography.labelLarge)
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
                                onClick = { onSavePairedRemote(activeProfile, deviceName, selectedRoom) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Lưu và sử dụng ngay", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // STEP 3A: Smart IR Pairing with Animated Radar Pulse
                else -> {
                    val profiles = selectedBrand!!.profiles
                    val safeIdx = profileIdx.coerceIn(0, profiles.lastIndex)
                    val activeProfile = profiles[safeIdx]

                    val infiniteTransition = rememberInfiniteTransition(label = "ir_radar")
                    val radarScale by infiniteTransition.animateFloat(
                        initialValue = 0.85f,
                        targetValue = 1.45f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1500, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "radar_scale"
                    )
                    val radarAlpha by infiniteTransition.animateFloat(
                        initialValue = 0.45f,
                        targetValue = 0.0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1500, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "radar_alpha"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 104.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (activeProfile.category == DeviceCategory.AC) {
                            Button(
                                onClick = { onLaunchAutoScan(selectedBrand?.name) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CoolCyan,
                                    contentColor = Color(0xFF06131F)
                                )
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(19.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Bật Quét Tự Động cho ${selectedBrand!!.name}", fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            accentGlow = CoolCyan
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = CoolCyan.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, CoolCyan.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "Bộ mã ${safeIdx + 1} / ${profiles.size}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CoolCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                    )
                                }

                                Text(
                                    text = activeProfile.modelLabelVi,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )

                                activeProfile.acProtocol?.remoteHintVi?.takeIf { it.isNotBlank() }?.let { hint ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ext.pillBackground,
                                        border = BorderStroke(1.dp, ext.glassBorder)
                                    ) {
                                        Text(
                                            text = "Remote tương thích: $hint",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.subtleText,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Sensors, contentDescription = null, tint = CoolCyan, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Hướng cụm camera Xiaomi 14 về thiết bị và bấm thử",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.subtleText
                                    )
                                }

                                // Giant animated Radar Power Test Dome
                                Box(
                                    modifier = Modifier.size(152.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(116.dp)
                                            .scale(radarScale)
                                            .alpha(radarAlpha)
                                            .border(2.dp, PowerCoral, CircleShape)
                                    )
                                    Surface(
                                        onClick = {
                                            if (activeProfile.category == DeviceCategory.AC) {
                                                onTestAcProfile(activeProfile, true)
                                            } else {
                                                val testBtn = activeProfile.buttons.firstOrNull {
                                                    it.role == RemoteButtonRole.POWER || it.role == RemoteButtonRole.SHUTTER
                                                } ?: activeProfile.buttons.firstOrNull()
                                                if (testBtn != null) onTestButton(activeProfile.brand, testBtn)
                                            }
                                        },
                                        shape = CircleShape,
                                        color = PowerCoral,
                                        contentColor = Color.White,
                                        shadowElevation = 10.dp,
                                        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.35f)),
                                        modifier = Modifier.size(112.dp)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Bấm thử", modifier = Modifier.size(42.dp))
                                            Text(
                                                text = if (activeProfile.category == DeviceCategory.AC) "Thử BẬT" else "Bấm thử",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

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
                                        color = ext.subtleText,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "Thiết bị có kêu bíp / bật / phản hồi không?",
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
                                        .height(54.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text("Chưa, mã tiếp")
                                }
                            }
                            Button(
                                onClick = { confirmingSave = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MintGreen, contentColor = Color.White)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Có! Lưu ngay", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryGlassCard(
    category: DeviceCategory,
    onClick: () -> Unit
) {
    val ext = LocalExtendedColors.current
    val gradient = categoryGradient(category)
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.linearGradient(gradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = category.displayNameVi,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = category.descriptionVi,
                style = MaterialTheme.typography.labelSmall,
                color = ext.subtleText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
