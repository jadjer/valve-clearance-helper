package by.jadjer.valveclearance.domain.repository

import by.jadjer.shimcalculator.models.Instruction
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.valveclearance.domain.model.Vehicle
import kotlinx.coroutines.flow.StateFlow

/** Снимок текущей сессии — то, что сохраняется в черновик. */
data class ClearanceSession(
    val cylinders: Int,
    val intakeValves: Int,
    val exhaustValves: Int,
    val specification: ValveSpecification,
    val measurements: List<ValveMeasurement>,
)

/**
 * Рабочее состояние измерения в памяти.
 *
 * Зазоры и шайбы обновляются раздельно: их вводят на разных этапах,
 * между которыми приложение может быть закрыто.
 */
interface ValveClearanceRepository {
    val cylinders: StateFlow<Int>
    val intakeValves: StateFlow<Int>
    val exhaustValves: StateFlow<Int>
    val measurements: StateFlow<List<ValveMeasurement>>
    val specification: StateFlow<ValveSpecification>

    fun setEngineData(cylinders: Int, intakeValves: Int, exhaustValves: Int)
    fun setClearanceLimit(intakeMin: Float, intakeMax: Float, exhaustMin: Float, exhaustMax: Float)

    /** Этап 1: зазор конкретного клапана. */
    fun updateClearance(valveNumber: Int, clearance: Float)

    /** Этап 2: толщина шайбы конкретного клапана. */
    fun updateShim(valveNumber: Int, shim: Float)

    /** Разом обновляет зазор и шайбу — используется при восстановлении черновика. */
    fun updateMeasuredValue(valveNumber: Int, clearance: Float, shim: Float)

    /** Загружает черновик в рабочее состояние, заменяя текущую сессию. */
    fun restore(draft: SessionDraft)

    /** Снимок текущей сессии для сохранения. */
    fun snapshot(): ClearanceSession

    fun getAdjustedValves(): List<Instruction>
    fun reset()
}

/**
 * Готовит пустую сессию под конкретный транспорт.
 *
 * Параметры двигателя и допуски берутся из карточки транспорта, а прежние замеры
 * сбрасываются: новый замер не должен начинаться с чужих значений. Так один
 * и тот же порядок подготовки работает и на экране истории, и при восстановлении
 * черновика — расходиться им негде.
 */
fun ValveClearanceRepository.startSessionFor(vehicle: Vehicle) {
    reset()

    val cylinder = vehicle.engine.cylinders.firstOrNull()
    setEngineData(
        cylinders = vehicle.engine.cylinders.size,
        intakeValves = cylinder?.intakePerCylinder ?: 1,
        exhaustValves = cylinder?.exhaustPerCylinder ?: 1,
    )
    setClearanceLimit(
        intakeMin = vehicle.specification.intakeMin,
        intakeMax = vehicle.specification.intakeMax,
        exhaustMin = vehicle.specification.exhaustMin,
        exhaustMax = vehicle.specification.exhaustMax,
    )
}
