package com.xiaomi.vietremote.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xiaomi.vietremote.model.DeviceCategory
import com.xiaomi.vietremote.model.RemoteProfile
import com.xiaomi.vietremote.ui.theme.CoolCyan
import com.xiaomi.vietremote.ui.theme.IndigoAccent
import com.xiaomi.vietremote.ui.theme.LocalExtendedColors
import com.xiaomi.vietremote.ui.theme.MintGreen
import com.xiaomi.vietremote.ui.theme.PowerCoral
import com.xiaomi.vietremote.ui.theme.RosePink
import com.xiaomi.vietremote.ui.theme.VioletGlow
import com.xiaomi.vietremote.ui.theme.WarmAmber
import com.xiaomi.vietremote.ui.theme.XiaomiBlue
import java.text.Normalizer

fun categoryIcon(category: DeviceCategory): ImageVector = when (category) {
    DeviceCategory.AC -> Icons.Rounded.AcUnit
    DeviceCategory.TV -> Icons.Rounded.Tv
    DeviceCategory.FAN -> Icons.Rounded.Air
    DeviceCategory.STB -> Icons.Rounded.Router
    DeviceCategory.AUDIO -> Icons.Rounded.Speaker
    DeviceCategory.PROJECTOR -> Icons.Rounded.Videocam
    DeviceCategory.LIGHT -> Icons.Rounded.Lightbulb
    DeviceCategory.CAMERA -> Icons.Rounded.PhotoCamera
    DeviceCategory.CUSTOM -> Icons.Rounded.Science
}

fun categoryColor(category: DeviceCategory): Color = when (category) {
    DeviceCategory.AC -> CoolCyan
    DeviceCategory.TV -> XiaomiBlue
    DeviceCategory.FAN -> MintGreen
    DeviceCategory.STB -> IndigoAccent
    DeviceCategory.AUDIO -> RosePink
    DeviceCategory.PROJECTOR -> VioletGlow
    DeviceCategory.LIGHT -> WarmAmber
    DeviceCategory.CAMERA -> Color(0xFF14B8A6)
    DeviceCategory.CUSTOM -> PowerCoral
}

fun categoryGradient(category: DeviceCategory): List<Color> = when (category) {
    DeviceCategory.AC -> listOf(Color(0xFF0077E6), CoolCyan)
    DeviceCategory.TV -> listOf(Color(0xFF2563EB), Color(0xFF60A5FA))
    DeviceCategory.FAN -> listOf(Color(0xFF059669), MintGreen)
    DeviceCategory.STB -> listOf(Color(0xFF4F46E5), Color(0xFF818CF8))
    DeviceCategory.AUDIO -> listOf(Color(0xFFDB2777), RosePink)
    DeviceCategory.PROJECTOR -> listOf(Color(0xFF7C3AED), VioletGlow)
    DeviceCategory.LIGHT -> listOf(Color(0xFFEA580C), WarmAmber)
    DeviceCategory.CAMERA -> listOf(Color(0xFF0D9488), Color(0xFF2DD4BF))
    DeviceCategory.CUSTOM -> listOf(Color(0xFFE11D48), PowerCoral)
}

fun normalizeVietnamese(input: String): String {
    val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
    return decomposed
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        .replace('đ', 'd')
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    accentGlow: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalExtendedColors.current
    val borderBrush = if (accentGlow != null) {
        Brush.verticalGradient(
            listOf(accentGlow.copy(alpha = 0.55f), accentGlow.copy(alpha = 0.14f))
        )
    } else {
        Brush.verticalGradient(
            listOf(ext.glassBorder, ext.glassBorder.copy(alpha = 0.35f))
        )
    }
    val bgBrush = if (accentGlow != null) {
        Brush.linearGradient(
            listOf(
                accentGlow.copy(alpha = if (ext.isDark) 0.18f else 0.10f),
                ext.cardSurface
            )
        )
    } else {
        Brush.verticalGradient(listOf(ext.cardSurface, ext.cardSurface))
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderBrush, shape),
        content = content
    )
}

@Composable
fun IrPulseIndicator(
    isTransmitting: Boolean,
    hasIrHardware: Boolean,
    modifier: Modifier = Modifier
) {
    val ledColor by animateColorAsState(
        targetValue = when {
            isTransmitting -> PowerCoral
            hasIrHardware -> MintGreen
            else -> WarmAmber
        },
        animationSpec = tween(durationMillis = 120),
        label = "ir_led_color"
    )
    val scale by animateFloatAsState(
        targetValue = if (isTransmitting) 1.55f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "ir_led_scale"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = ledColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, ledColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(12.dp)) {
                if (isTransmitting) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .scale(scale)
                            .clip(CircleShape)
                            .background(ledColor.copy(alpha = 0.35f))
                    )
                }
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(ledColor)
                )
            }
            Text(
                text = when {
                    isTransmitting -> "Đang phát"
                    hasIrHardware -> "IR Sẵn sàng"
                    else -> "Demo"
                },
                style = MaterialTheme.typography.labelSmall,
                color = ledColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun SignalStatusBanner(
    bannerText: String?,
    modifier: Modifier = Modifier
) {
    if (bannerText.isNullOrBlank()) return
    val ext = LocalExtendedColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (ext.isDark) 0.55f else 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Sensors,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = bannerText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tactile sculpted hardware-feel button with smooth physical press squish animation.
 */
@Composable
fun RemoteActionButton(
    label: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    activeAccent: Color? = null,
    height: Dp = 66.dp,
    shape: Shape = RoundedCornerShape(20.dp)
) {
    val ext = LocalExtendedColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "btn_press_scale"
    )
    val bg = containerColor ?: ext.cardElevated
    val borderColor = activeAccent?.copy(alpha = 0.6f) ?: ext.glassBorder

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .height(height)
            .scale(scale),
        shape = shape,
        color = bg,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (activeAccent != null) 4.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSwitcherSheet(
    brandName: String,
    currentProfileId: String,
    profiles: List<RemoteProfile>,
    onSelectProfile: (RemoteProfile) -> Unit,
    onDismiss: () -> Unit,
    onLaunchAutoScan: (() -> Unit)? = null
) {
    val ext = LocalExtendedColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ext.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Đổi bộ mã IR — $brandName",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Chọn nhanh bộ mã khác (${profiles.size} mã khả dụng) hoặc dùng Quét Tự Động để dò tiếng bíp.",
                style = MaterialTheme.typography.bodyMedium,
                color = ext.subtleText
            )
            if (onLaunchAutoScan != null) {
                Button(
                    onClick = {
                        onDismiss()
                        onLaunchAutoScan()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoolCyan,
                        contentColor = Color(0xFF06131F)
                    )
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Quét tự động tìm mã phù hợp", fontWeight = FontWeight.Bold)
                }
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(profiles, key = { it.id }) { profile ->
                    val selected = profile.id == currentProfileId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectProfile(profile) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else ext.cardElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else ext.glassBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.modelLabelVi,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (profile.notesVi.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = profile.notesVi,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.subtleText
                                    )
                                }
                            }
                            if (selected) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Đang chọn",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
