package by.jadjer.valveclearance.domain.repository

import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.valveclearance.domain.model.allWithinTolerance

/**
 * Вердикт, который сохранённая запись получает под действующими допусками транспорта.
 *
 * @property status новый статус записи.
 * @property stage этап, соответствующий новому статусу.
 */
data class RecalculatedSession(
    val status: SessionStatus,
    val stage: MeasurementStage,
)

/**
 * Пересчитывает вердикт сохранённого замера под новые допуски транспорта.
 *
 * Допуски правятся в карточке транспорта, и после этого старые оценки перестают
 * соответствовать действительности: запись, закрытая как «регулировка не требуется»,
 * может выйти из нового диапазона, а запись, ждавшая шайб, — наоборот, в него
 * уложиться. Поэтому при сохранении транспорта вердикты считаются заново
 * по сохранённым замерам.
 *
 * Отрегулированное измерение ([SessionStatus.COMPLETED]) не пересматривается:
 * шайбы подобраны под прежние допуски, и другой диапазон не отменяет выполненную
 * работу. Незавершённый замер, где введены не все зазоры, тоже не оценивается —
 * судить по неполному набору нечего.
 *
 * @param readings сохранённые зазоры этой записи.
 * @param specification действующие допуски транспорта.
 * @return новые статус и этап либо `null`, если запись пересчитывать нечего
 * и она остаётся как есть.
 */
fun MeasurementSession.recalculatedSession(
    readings: List<ValveMeasurement>,
    specification: ValveSpecification,
): RecalculatedSession? {
    if (status == SessionStatus.COMPLETED) return null
    if (readings.isEmpty() || readings.any { it.clearance <= 0f }) return null

    val recalculated = if (readings.allWithinTolerance(specification)) {
        // Всё в норме: двигатель разбирать незачем, шайбы не понадобятся.
        RecalculatedSession(SessionStatus.NO_ADJUSTMENT, MeasurementStage.CLEARANCES)
    } else {
        // Замер снова вне диапазона — запись ждёт ввода шайб и инструкций.
        RecalculatedSession(SessionStatus.DRAFT, MeasurementStage.SHIMS)
    }

    return recalculated.takeIf { it.status != status || it.stage != stage }
}
