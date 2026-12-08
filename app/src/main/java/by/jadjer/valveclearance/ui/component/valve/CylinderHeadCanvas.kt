package by.jadjer.valveclearance.ui.component.valve

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType
import by.jadjer.valveclearance.domain.model.ClearanceStatus
import by.jadjer.valveclearance.domain.model.ValveSlot
import by.jadjer.valveclearance.domain.model.clearanceStatus
import by.jadjer.valveclearance.ui.common.formatMillimeters
import by.jadjer.valveclearance.ui.theme.ValveExhaustColor
import by.jadjer.valveclearance.ui.theme.ValveIntakeColor
import by.jadjer.valveclearance.ui.theme.WithinToleranceGreen

/**
 * Отрисовка головки цилиндра: гильза, клапаны, подписи и вся интерактивность схемы.
 *
 * Впускные клапаны стоят в левой колонке, выпускные — в правой. Клапан можно
 * выбрать нажатием (с тактильным откликом), при наведении стилусом или мышью он
 * подсвечивается, а измеренные клапаны обводятся цветом допуска: зелёный — зазор
 * в норме, красный — требуется регулировка.
 *
 * @param slots раскладка клапанов одного цилиндра (см. [by.jadjer.valveclearance.domain.model.buildValveLayout]).
 * @param measured замеры по клапанам этого цилиндра, ключ — номер клапана.
 * @param specification сервисные допуски двигателя.
 * @param selectedValveNumber номер выбранного клапана (или `null`).
 * @param onValveSelected вызывается при нажатии на клапан.
 */
@Composable
internal fun CylinderHead(
    slots: List<ValveSlot>,
    measured: Map<Int, ValveMeasurement>,
    specification: ValveSpecification,
    selectedValveNumber: Int?,
    onValveSelected: (ValveSlot) -> Unit,
) {
    val intakeColor = ValveIntakeColor
    val exhaustColor = ValveExhaustColor
    val withinToleranceColor = WithinToleranceGreen
    val outOfToleranceColor = MaterialTheme.colorScheme.error
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val boreFill = MaterialTheme.colorScheme.surface
    val boreStroke = MaterialTheme.colorScheme.outlineVariant
    val textMeasurer = rememberTextMeasurer()
    val haptic = LocalHapticFeedback.current

    // Значения уже введённых замеров: подписи рядом с клапанами, чтобы схема
    // показывала не только статус, но и сами числа. Формат — общий с редактором
    // и инструкцией, иначе та же толщина печаталась бы по-разному.
    val valueLabels = remember(measured) {
        measured.mapValues { entry ->
            formatMillimeters(entry.value.clearance)
        }
    }

    // Клапан под курсором стилуса или мыши.
    var hoveredValveNumber by remember { mutableStateOf<Int?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // Пульсация выбранного клапана. Анимация создаётся только когда есть выбор,
    // чтобы не гонять кадры впустую.
    val pulse = if (selectedValveNumber != null) {
        val transition = rememberInfiniteTransition(label = "valvePulse")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "valvePulseValue",
        ).value
    } else {
        0f
    }

    // Плавное «заполнение» клапана, как только для него введены замеры.
    val fills = mutableMapOf<Int, Float>()
    for (slot in slots) {
        val target = if (slot.valveNumber in measured) 1f else 0f
        fills[slot.valveNumber] = key(slot.valveNumber) {
            animateFloatAsState(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
                label = "valveFill",
            ).value
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2.2f)
            .onSizeChanged { canvasSize = it }
            .pointerInput(slots, canvasSize) {
                detectTapGestures { offset ->
                    val node = valveNodes(canvasSize.toSize(), slots).nodeAt(offset)
                    if (node != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onValveSelected(node.slot)
                    }
                }
            }
            .pointerInput(slots, canvasSize) {
                // Наведение стилуса или мыши: подсвечиваем клапан под указателем.
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.lastOrNull()
                        when {
                            event.type == PointerEventType.Exit -> hoveredValveNumber = null
                            change == null || change.pressed -> hoveredValveNumber = null
                            else -> hoveredValveNumber = valveNodes(canvasSize.toSize(), slots)
                                .nodeAt(change.position)
                                ?.slot
                                ?.valveNumber
                        }
                    }
                }
            },
    ) {
        val nodes = valveNodes(size, slots)
        val boreRx = size.width * 0.34f
        val boreRy = size.height * 0.42f
        val boreTopLeft = Offset(size.width / 2f - boreRx, size.height / 2f - boreRy)
        val boreSize = Size(boreRx * 2f, boreRy * 2f)

        // Гильза цилиндра.
        drawOval(color = boreFill, topLeft = boreTopLeft, size = boreSize)
        drawOval(
            color = boreStroke,
            topLeft = boreTopLeft,
            size = boreSize,
            style = Stroke(width = 2.dp.toPx()),
        )

        nodes.forEach { node ->
            val measurement = measured[node.slot.valveNumber]
            val isSelected = node.slot.valveNumber == selectedValveNumber
            val isHovered = node.slot.valveNumber == hoveredValveNumber
            val fill = fills[node.slot.valveNumber] ?: 0f
            val valveColor = if (node.slot.valveType == ValveType.INTAKE) intakeColor else exhaustColor

            val status = if (measurement == null) {
                ClearanceStatus.NOT_MEASURED
            } else {
                clearanceStatus(node.slot.valveType, measurement.clearance, specification)
            }
            val statusColor = when (status) {
                ClearanceStatus.WITHIN_TOLERANCE -> withinToleranceColor
                ClearanceStatus.OUT_OF_TOLERANCE -> outOfToleranceColor
                else -> null
            }

            val baseRadius = when {
                isSelected -> node.radius * (1f + 0.08f * pulse)
                isHovered -> node.radius * 1.06f
                else -> node.radius
            }

            if (isSelected) {
                // Ореол и пульсирующее кольцо вокруг выбранного клапана.
                drawCircle(
                    color = valveColor.copy(alpha = 0.16f + 0.20f * pulse),
                    radius = baseRadius * (1.22f + 0.22f * pulse),
                    center = node.center,
                )
                drawCircle(
                    color = valveColor.copy(alpha = 0.30f + 0.45f * (1f - pulse)),
                    radius = baseRadius * 1.16f,
                    center = node.center,
                    style = Stroke(width = 2.dp.toPx()),
                )
            } else if (isHovered) {
                drawCircle(
                    color = valveColor.copy(alpha = 0.35f),
                    radius = baseRadius * 1.18f,
                    center = node.center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }

            // Тарелка клапана: заливка и обводка.
            drawCircle(
                color = valveColor.copy(alpha = 0.14f + 0.86f * fill),
                radius = baseRadius,
                center = node.center,
            )
            drawCircle(
                color = valveColor.copy(alpha = 0.45f + 0.55f * fill),
                radius = baseRadius,
                center = node.center,
                style = Stroke(width = 1.5.dp.toPx()),
            )

            // Кольцо допуска для измеренных клапанов.
            if (statusColor != null) {
                drawCircle(
                    color = statusColor,
                    radius = baseRadius * 1.09f,
                    center = node.center,
                    style = Stroke(width = 2.5.dp.toPx()),
                )
            }

            // Номер клапана.
            val layout = textMeasurer.measure(
                text = node.slot.valveNumber.toString(),
                style = TextStyle(
                    color = if (fill > 0.5f || isSelected) Color.White else valveColor,
                    fontSize = (baseRadius * 0.9f).toSp(),
                    fontWeight = FontWeight.SemiBold,
                ),
            )
            drawText(
                textLayoutResult = layout,
                topLeft = node.center - Offset(layout.size.width / 2f, layout.size.height / 2f),
            )

            // Значение замера — со стороны гильзы, чтобы не спорить с номером клапана.
            val label = valueLabels[node.slot.valveNumber] ?: return@forEach
            val labelLayout = textMeasurer.measure(
                text = label,
                style = TextStyle(
                    color = statusColor ?: labelColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            val gap = baseRadius + 7.dp.toPx()
            val labelX = if (node.slot.valveType == ValveType.INTAKE) {
                node.center.x + gap
            } else {
                node.center.x - gap - labelLayout.size.width
            }
            drawText(
                textLayoutResult = labelLayout,
                topLeft = Offset(labelX, node.center.y - labelLayout.size.height / 2f),
            )
        }
    }
}
