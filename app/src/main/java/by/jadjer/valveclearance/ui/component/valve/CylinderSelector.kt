package by.jadjer.valveclearance.ui.component.valve

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

private val CylinderChipSize = 40.dp
private val CylinderChipSpacing = 8.dp

/**
 * Ряд «таблеток» с номерами цилиндров.
 *
 * Схема показывается всегда для одного цилиндра, поэтому при нескольких цилиндрах
 * нужен переключатель: он прокручивается горизонтально и сам подводит выбранный
 * цилиндр в видимую область.
 */
@Composable
internal fun CylinderSelector(
    cylinders: List<Int>,
    selectedCylinder: Int,
    onCylinderSelected: (Int) -> Unit,
) {
    val scrollState = rememberScrollState()
    val haptic = LocalHapticFeedback.current
    val stepPx = with(LocalDensity.current) { (CylinderChipSize + CylinderChipSpacing).toPx() }

    LaunchedEffect(selectedCylinder, cylinders) {
        val index = cylinders.indexOf(selectedCylinder)
        if (index >= 0 && scrollState.maxValue > 0) {
            scrollState.animateScrollTo((index * stepPx).toInt().coerceIn(0, scrollState.maxValue))
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(CylinderChipSpacing),
    ) {
        cylinders.forEach { cylinder ->
            key(cylinder) {
                CylinderChip(
                    cylinder = cylinder,
                    selected = cylinder == selectedCylinder,
                    onClick = {
                        if (cylinder != selectedCylinder) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onCylinderSelected(cylinder)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun CylinderChip(cylinder: Int, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.85f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "cylinderChipScale",
    )
    val container by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(durationMillis = 220),
        label = "cylinderChipContainer",
    )
    val content by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 220),
        label = "cylinderChipContent",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(durationMillis = 220),
        label = "cylinderChipBorder",
    )

    Box(
        modifier = Modifier
            .size(CylinderChipSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(container)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = cylinder.toString(),
            style = MaterialTheme.typography.titleSmall,
            color = content,
        )
    }
}
