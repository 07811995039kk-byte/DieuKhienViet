package com.xiaomi.vietremote.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xiaomi.vietremote.model.DeviceCategory
import com.xiaomi.vietremote.ui.theme.CoolCyan
import com.xiaomi.vietremote.ui.theme.IndigoAccent
import com.xiaomi.vietremote.ui.theme.MintGreen
import com.xiaomi.vietremote.ui.theme.PowerCoral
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
    DeviceCategory.AUDIO -> Color(0xFFEC4899)
    DeviceCategory.PROJECTOR -> Color(0xFF8B5CF6)
    DeviceCategory.LIGHT -> WarmAmber
    DeviceCategory.CAMERA -> Color(0xFF14B8A6)
    DeviceCategory.CUSTOM -> PowerCoral
}

/**
 * Strips Vietnamese diacritics for fast, forgiving search matching
 * (e.g., "dieu hoa" matches "Điều hòa", "quat" matches "Quạt").
 */
fun normalizeVietnamese(input: String): String {
    val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
    return decomposed
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        .replace('đ', 'd')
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
        targetValue = if (isTransmitting) 1.35f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "ir_led_scale"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = ledColor.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(ledColor)
            )
            Text(
                text = when {
                    isTransmitting -> "Đang phát IR"
                    hasIrHardware -> "IR Sẵn sàng"
                    else -> "Chế độ Demo"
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
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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

@Composable
fun RemoteActionButton(
    label: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    height: Dp = 64.dp,
    tonalElevation: Dp = 2.dp
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(height),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        shadowElevation = 1.dp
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
                Spacer(modifier = Modifier.height(3.dp))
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
