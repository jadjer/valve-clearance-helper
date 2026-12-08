package by.jadjer.valveclearance.ui.component.valve

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import by.jadjer.shimcalculator.models.ValveType
import by.jadjer.valveclearance.domain.model.ValveSlot

/** Описание геометрии клапана на схеме. */
internal data class ValveNode(
    val slot: ValveSlot,
    val center: Offset,
    val radius: Float,
)

/**
 * Геометрия клапанов внутри головки: впускные — левая колонка, выпускные — правая,
 * клапаны равномерно распределены по высоте гильзы.
 *
 * Функция `internal`, а не `private`: это чистая математика без Compose, и её
 * раскладку проверяет ValveGeometryTest — без устройства и рендера.
 */
internal fun valveNodes(canvasSize: Size, slots: List<ValveSlot>): List<ValveNode> {
    if (slots.isEmpty() || canvasSize.width <= 0f || canvasSize.height <= 0f) return emptyList()

    val intake = slots.filter { it.valveType == ValveType.INTAKE }
    val exhaust = slots.filter { it.valveType == ValveType.EXHAUST }
    val maxPerSide = maxOf(intake.size, exhaust.size, 1)

    val centerX = canvasSize.width / 2f
    val centerY = canvasSize.height / 2f
    val boreRy = canvasSize.height * 0.42f
    // Оставляем место по вертикали, чтобы клапаны не вылезали за гильзу.
    val verticalLimit = boreRy * 0.94f
    val radius = minOf(
        canvasSize.width * 0.078f,
        verticalLimit / maxPerSide * 0.92f,
    ).coerceAtLeast(canvasSize.width * 0.035f)
    val usableHalfHeight = (verticalLimit - radius).coerceAtLeast(0f)

    fun column(valves: List<ValveSlot>, x: Float): List<ValveNode> = valves.mapIndexed { index, slot ->
        val y = if (valves.size == 1) {
            centerY
        } else {
            centerY - usableHalfHeight + 2f * usableHalfHeight * index / (valves.size - 1)
        }
        ValveNode(slot = slot, center = Offset(x, y), radius = radius)
    }

    // Колонки разведены шире, чем диаметр клапанов: между ними умещаются
    // подписи со значениями замеров.
    val offsetX = canvasSize.width * 0.19f
    return column(intake, centerX - offsetX) + column(exhaust, centerX + offsetX)
}

/** Клапан, в который попала точка нажатия или наведения. */
internal fun List<ValveNode>.nodeAt(position: Offset): ValveNode? = this
    .filter { (it.center - position).getDistance() <= it.radius * 1.6f }
    .minByOrNull { (it.center - position).getDistance() }
