package by.jadjer.valveclearance.domain.repository

import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.valveclearance.domain.model.Vehicle
import kotlinx.coroutines.flow.Flow

/** Статус записи в истории измерений. */
enum class SessionStatus {
    /** Измерение начато, но не доведено до инструкций. */
    DRAFT,

    /** Измерение завершено, инструкции построены и сохранены. */
    COMPLETED,

    /**
     * Зазоры уложились в заводской диапазон: регулировка не требуется.
     *
     * Шайбы не вводились, поэтому запись дальше не продолжается — она закрыта.
     */
    NO_ADJUSTMENT,
}

/**
 * Этап измерения.
 *
 * Реальный порядок работ: сначала щупом меряют зазоры на собранном двигателе,
 * потом разбирают и микрометром меряют толщину шайб. Между этапами проходят часы
 * или дни, поэтому незавершённое измерение живёт в базе как черновик.
 */
enum class MeasurementStage {
    /** Этап 1: зазоры щупом. */
    CLEARANCES,

    /** Этап 2: толщина шайб после разборки. */
    SHIMS,
}

/**
 * Запись в истории измерений транспорта.
 *
 * @property id идентификатор сессии.
 * @property vehicleId транспорт, к которому относится сессия.
 * @property timestamp время последнего сохранения в миллисекундах.
 * @property status черновик или завершённое измерение.
 * @property stage этап, на котором остановилось измерение.
 */
data class MeasurementSession(
    val id: Long,
    val vehicleId: Long,
    val timestamp: Long,
    val status: SessionStatus = SessionStatus.COMPLETED,
    val stage: MeasurementStage = MeasurementStage.SHIMS,
)

/** Что запись истории говорит механику: нужна регулировка или нет. */
enum class SessionVerdict {
    /** Замерены не все зазоры — измерение можно продолжить с того же места. */
    IN_PROGRESS,

    /** Есть зазоры вне допуска: замер ждёт ввода шайб и инструкций. */
    NEEDS_ADJUSTMENT,

    /** Все зазоры в норме — регулировка не требуется. */
    WITHIN_TOLERANCE,

    /** Отрегулировано: шайбы подобраны, инструкции по перестановке сохранены. */
    ADJUSTED,
}

/**
 * Вердикт записи истории.
 *
 * Черновик сам по себе не говорит, закончен ли замер: этап показывает, все ли
 * зазоры введены. `CLEARANCES` — измерение идёт, `SHIMS` — зазоры собраны
 * и запись ждёт регулировки.
 */
val MeasurementSession.verdict: SessionVerdict
    get() = when {
        status == SessionStatus.NO_ADJUSTMENT -> SessionVerdict.WITHIN_TOLERANCE
        status == SessionStatus.COMPLETED -> SessionVerdict.ADJUSTED
        stage == MeasurementStage.CLEARANCES -> SessionVerdict.IN_PROGRESS
        else -> SessionVerdict.NEEDS_ADJUSTMENT
    }

/**
 * Черновик измерения, поднятый из базы вместе с параметрами двигателя.
 *
 * Параметры двигателя и допуски берутся из транспорта на момент продолжения,
 * поэтому меняются вместе с ним, а не замирают в снимке.
 */
data class SessionDraft(
    val cylinders: Int,
    val intakePerCylinder: Int,
    val exhaustPerCylinder: Int,
    val specification: ValveSpecification,
    val readings: List<ValveMeasurement>,
)

interface VehicleRepository {
    fun getAllVehicles(): Flow<List<Vehicle>>
    suspend fun getVehicleById(id: Long): Vehicle?
    suspend fun addVehicle(vehicle: Vehicle)
    suspend fun updateVehicle(vehicle: Vehicle)
    suspend fun deleteVehicle(vehicle: Vehicle)

    /**
     * Сохраняет завершённое измерение как новую сессию.
     *
     * @return идентификатор созданной сессии.
     */
    suspend fun saveMeasurementSession(
        vehicle: Vehicle,
        measurements: List<ValveMeasurement>,
    ): Long

    fun getSessionsForVehicle(vehicleId: Long): Flow<List<MeasurementSession>>
    suspend fun getMeasurementsForSession(sessionId: Long): List<ValveMeasurement>
    suspend fun deleteSession(sessionId: Long)

    /**
     * Сохраняет измерение, которое ещё не закрыто.
     *
     * Правка переписывает свою запись: зазоры, этап и время обновляются на месте,
     * копия в истории не появляется. Замер, начатый с нуля, приходит сюда
     * с `sessionId = null` и получает собственную карточку.
     *
     * @param sessionId запись, которую продолжают или правят, либо `null` — новая.
     * @return идентификатор записи.
     */
    suspend fun saveDraft(
        vehicle: Vehicle,
        sessionId: Long?,
        stage: MeasurementStage,
        readings: List<ValveMeasurement>,
    ): Long

    /** Поднимает черновик вместе с параметрами двигателя; `null`, если его нет. */
    suspend fun loadDraft(sessionId: Long): SessionDraft?

    /** Дописывает замеры в черновик и помечает измерение завершённым. */
    suspend fun completeSession(
        sessionId: Long,
        vehicle: Vehicle,
        measurements: List<ValveMeasurement>,
    )

    /**
     * Закрывает измерение, уложившееся в заводской диапазон.
     *
     * Регулировка не требуется, поэтому запись сохраняется с вердиктом
     * [SessionStatus.NO_ADJUSTMENT] и больше не продолжается. Дата проверки
     * транспорта сдвигается: двигатель осмотрен, вмешательство не нужно.
     *
     * @param sessionId запись, из которой вырос замер либо которую правят,
     * или `null` — новая запись.
     */
    suspend fun saveWithoutAdjustment(
        vehicle: Vehicle,
        sessionId: Long?,
        readings: List<ValveMeasurement>,
    ): Long
}
