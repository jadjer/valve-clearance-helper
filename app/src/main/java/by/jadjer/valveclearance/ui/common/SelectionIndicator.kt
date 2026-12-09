package by.jadjer.valveclearance.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import by.jadjer.valveclearance.ui.icon.AppIcons

/**
 * Кружок отметки записи в стиле Material 3.
 *
 * Размер фиксирован, а в обычном списке индикатор просто прозрачный: так карточка
 * не дёргается и не меняет высоту при входе в режим выбора. Поэтому место под
 * индикатор резервируется в разметке всегда, даже когда выбора ещё нет.
 *
 * @param visible показывать ли индикатор: включает плавное проявление.
 * @param selected отмечена ли запись — от этого зависят цвет контура и галочка.
 */
@Composable
fun SelectionIndicator(
    visible: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        label = "selectionIndicatorAlpha",
    )
    val outlineColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outline
        },
        label = "selectionIndicatorColor",
    )

    Box(
        modifier = modifier
            .size(20.dp)
            .alpha(alpha),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (selected) outlineColor else Color.Transparent)
                .border(width = 2.dp, color = outlineColor, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}
