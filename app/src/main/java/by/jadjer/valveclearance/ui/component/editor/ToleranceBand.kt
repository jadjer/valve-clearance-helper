package by.jadjer.valveclearance.ui.component.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import by.jadjer.valveclearance.ui.theme.WithinToleranceGreen

/**
 * Шкала допуска: серая дорожка, зелёная зона зазора и отметка текущего замера.
 *
 * Отметка уезжает к краю шкалы, когда замер выходит за диапазон: так видно,
 * насколько он далёк от допуска, и видно направление — мало или много.
 *
 * Компонент не завязан на редактор: его можно показывать везде, где нужно
 * положение значения внутри диапазона.
 *
 * @param value текущий замер, мм; `0` — замер не введён, отметки нет.
 * @param tolerance заводской диапазон, который подсвечивается зелёным.
 * @param markerColor цвет отметки — по нему видно оценку замера.
 */
@Composable
internal fun ToleranceBand(
    value: Float,
    tolerance: ClosedFloatingPointRange<Float>,
    markerColor: Color,
    modifier: Modifier = Modifier,
) {
    val span = tolerance.endInclusive - tolerance.start
    if (span <= 0f) return

    // Поля по краям в половину диапазона: видно, насколько замер мимо нормы.
    val margin = span * 0.6f
    val lower = tolerance.start - margin
    val upper = tolerance.endInclusive + margin

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val zoneColor = WithinToleranceGreen.copy(alpha = 0.45f)
    val markerHoleColor = MaterialTheme.colorScheme.surface

    Canvas(modifier = modifier.height(14.dp)) {
        val trackHeight = 6.dp.toPx()
        val top = (size.height - trackHeight) / 2f
        val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, top),
            size = Size(size.width, trackHeight),
            cornerRadius = corner,
        )

        val zoneLeft = size.width * ((tolerance.start - lower) / (upper - lower))
        val zoneRight = size.width * ((tolerance.endInclusive - lower) / (upper - lower))
        drawRoundRect(
            color = zoneColor,
            topLeft = Offset(zoneLeft, top),
            size = Size(zoneRight - zoneLeft, trackHeight),
            cornerRadius = corner,
        )

        if (value > 0f) {
            val markerX = (size.width * ((value - lower) / (upper - lower)))
                .coerceIn(0f, size.width)
            drawCircle(
                color = markerColor,
                radius = 7.dp.toPx(),
                center = Offset(markerX, size.height / 2f),
            )
            drawCircle(
                color = markerHoleColor,
                radius = 3.dp.toPx(),
                center = Offset(markerX, size.height / 2f),
            )
        }
    }
}
