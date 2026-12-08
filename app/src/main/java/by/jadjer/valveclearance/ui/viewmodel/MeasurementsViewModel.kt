package by.jadjer.valveclearance.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.valveclearance.domain.model.allWithinTolerance
import by.jadjer.valveclearance.domain.repository.ClearanceSession
import by.jadjer.valveclearance.domain.repository.MeasurementStage
import by.jadjer.valveclearance.domain.repository.SessionDraft
import by.jadjer.valveclearance.domain.repository.ValveClearanceRepository
import by.jadjer.valveclearance.domain.repository.VehicleRepository
import by.jadjer.valveclearance.ui.navigation.NO_SESSION_ID
import by.jadjer.valveclearance.ui.navigation.NO_VEHICLE_ID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Введён ли замер для этого этапа: на первом нужен зазор щупом, на втором — толщина шайбы.
 */
internal fun MeasurementStage.isFilled(measurement: ValveMeasurement): Boolean = when (this) {
    MeasurementStage.CLEARANCES -> measurement.clearance > 0f
    MeasurementStage.SHIMS -> measurement.shim.size > 0f
}

/**
 * Закончен ли этап: введены все замеры этого этапа.
 */
internal fun MeasurementStage.isComplete(measurements: List<ValveMeasurement>): Boolean =
    measurements.isNotEmpty() && measurements.all { isFilled(it) }

/**
 * Лежат ли уже эти замеры в рабочей сессии.
 *
 * Переход между этапами передаёт дальше идентификатор черновика, но сами
 * замеры уже живут в памяти: читать их заново из базы незачем, а сброс
 * сессии на полпути пользователь увидел бы как потерю введённых значений.
 */
private fun ValveClearanceRepository.holds(draft: SessionDraft): Boolean {
    val current = measurements.value
    if (current.size != draft.readings.size) return false
    if (cylinders.value != draft.cylinders) return false

    val saved = draft.readings.associateBy { it.valveNumber }
    return current.all { measurement ->
        val reading = saved[measurement.valveNumber] ?: return false
        measurement.clearance == reading.clearance && measurement.shim.size == reading.shim.size
    }
}

/**
 * На каком этапе окажется пользователь, открыв черновик снова.
 *
 * Если зазоры введены не полностью, черновик остаётся на первом этапе.
 */
private fun ClearanceSession.nextStage(): MeasurementStage =
    if (measurements.isNotEmpty() && measurements.all { it.clearance > 0f }) {
        MeasurementStage.SHIMS
    } else {
        MeasurementStage.CLEARANCES
    }

/**
 * Ввод замеров одного этапа.
 *
 * Экран один и тот же, но этап определяет, что именно вводится: зазор щупом
 * на собранном двигателе или толщина шайбы после разборки.
 *
 * Черновик сохраняется двумя способами: в [SavedStateHandle] — чтобы пережить
 * смерть процесса прямо на экране, и в базу — по кнопке «Сохранить», чтобы
 * вернуться к измерению на следующем этапе через день.
 */
class MeasurementsViewModel(
    private val repository: ValveClearanceRepository,
    private val savedStateHandle: SavedStateHandle,
    val stage: MeasurementStage,
    private val vehicleRepository: VehicleRepository? = null,
    private val vehicleId: Long = NO_VEHICLE_ID,
    private val sessionId: Long = NO_SESSION_ID,
) : ViewModel() {

    val measurements: StateFlow<List<ValveMeasurement>> = repository.measurements
    val cylinders: StateFlow<Int> = repository.cylinders
    val intakeValves: StateFlow<Int> = repository.intakeValves
    val exhaustValves: StateFlow<Int> = repository.exhaustValves
    val specification: StateFlow<ValveSpecification> = repository.specification

    /** Этап заполнен целиком — можно идти дальше. */
    val isValid: StateFlow<Boolean> = repository.measurements
        .map { list -> stage.isComplete(list) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = stage.isComplete(repository.measurements.value),
        )

    /**
     * Этап зазоров заполнен и все замеры в заводском диапазоне.
     *
     * В этом случае регулировка не требуется, разбирать двигатель ради замера шайб
     * незачем, поэтому второй этап не предлагается, а измерение сразу завершается.
     */
    val noAdjustmentRequired: StateFlow<Boolean> = combine(
        repository.measurements,
        repository.specification,
        ::skipShimStage,
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = skipShimStage(
            repository.measurements.value,
            repository.specification.value,
        ),
    )

    private val _saveFailed = MutableStateFlow(false)
    val saveFailed: StateFlow<Boolean> = _saveFailed.asStateFlow()

    /** Черновик имеет смысл только для измерения, привязанного к транспорту. */
    val canSaveDraft: Boolean
        get() = vehicleRepository != null && vehicleId != NO_VEHICLE_ID

    /**
     * Черновик, в который пишется текущее измерение; `null` — ещё не сохранялось.
     *
     * Идентификатор переживает смерть процесса в [SavedStateHandle], иначе
     * продолжение замера заводило бы вторую запись вместо обновления своей.
     */
    private var draftSessionId: Long? = null

    /**
     * Запись истории, которую открыли на правку; `null` — замер начинается с нуля.
     *
     * Именно в неё пишутся все сохранения с этого экрана: правка не заводит копию.
     */
    private val editedSessionId: Long? = sessionId.takeIf { it != NO_SESSION_ID }

    /** Загрузка черновика в рабочую сессию: запись в базу ждёт её окончания. */
    private var restoreJob: Job? = null

    init {
        draftSessionId = sessionId.takeIf { it != NO_SESSION_ID }
            ?: savedStateHandle.get<Long>(KEY_DRAFT_SESSION_ID)

        if (sessionId != NO_SESSION_ID) {
            restoreJob = restoreFromDraft()
        } else {
            restoreFromSavedState()
        }
    }

    fun updateValue(valveNumber: Int, value: Float) {
        when (stage) {
            MeasurementStage.CLEARANCES -> repository.updateClearance(valveNumber, value)
            MeasurementStage.SHIMS -> repository.updateShim(valveNumber, value)
        }
        persistLocalDraft()
    }

    /**
     * «Сохранить»: пишет замер в историю и уводит из экрана к списку.
     *
     * Открытая на правку запись переписывается та же самая: копия в истории
     * не появляется. Замер с нуля получает свою карточку. Если на этапе зазоров
     * всё уложилось в заводской диапазон, запись закрывается вердиктом
     * «регулировка не требуется».
     */
    fun save(onDone: () -> Unit) {
        if (stage == MeasurementStage.CLEARANCES && noAdjustmentRequired.value) {
            finishWithoutAdjustment(onDone)
        } else {
            persistDraft(targetSessionId = editedSessionId, onSuccess = { onDone() })
        }
    }

    /**
     * «Регулировать»: перед переходом к шайбам фиксирует замер, если есть куда,
     * и передаёт идентификатор записи следующему этапу — тот продолжит её же.
     *
     * В отличие от [save], это не снимок истории, а продолжение текущего измерения.
     */
    fun proceed(onProceed: (draftSessionId: Long) -> Unit) {
        persistDraft(targetSessionId = draftSessionId, onSuccess = onProceed)
    }

    /**
     * Закрывает измерение, уложившееся в заводской диапазон.
     *
     * Второй этап не нужен, поэтому запись сразу получает вердикт «регулировка
     * не требуется». Правка закрывает ту же карточку, замер с нуля заводит новую.
     */
    private fun finishWithoutAdjustment(onFinished: () -> Unit) {
        val vehicleRepository = vehicleRepository
        if (!canSaveDraft || vehicleRepository == null) {
            onFinished()
            return
        }

        viewModelScope.launch {
            try {
                // Снимок замеров берётся после загрузки своего черновика — см. [persistDraft].
                restoreJob?.join()

                vehicleRepository.saveWithinTolerance(
                    vehicleId = vehicleId,
                    sessionId = editedSessionId ?: NO_SESSION_ID,
                    measurements = repository.snapshot().measurements,
                )
                onFinished()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _saveFailed.value = true
            }
        }
    }

    fun consumeSaveFailed() {
        _saveFailed.value = false
    }

    /** Пропускаем ли второй этап: шайбы не мерить, если все зазоры в норме. */
    private fun skipShimStage(
        measurements: List<ValveMeasurement>,
        specification: ValveSpecification,
    ): Boolean = stage == MeasurementStage.CLEARANCES &&
        // Быстрый расчёт без транспорта сохранять некуда, поэтому этап остаётся двухшаговым.
        canSaveDraft &&
        measurements.allWithinTolerance(specification)

    /**
     * Пишет замеры в историю.
     *
     * @param targetSessionId запись, которую переписываем, или `null` — новая.
     */
    private fun persistDraft(
        targetSessionId: Long?,
        onSuccess: (draftSessionId: Long) -> Unit,
    ) {
        val vehicleRepository = vehicleRepository
        if (!canSaveDraft || vehicleRepository == null) {
            onSuccess(draftSessionId ?: NO_SESSION_ID)
            return
        }

        viewModelScope.launch {
            try {
                // Замеры снимаются только после загрузки своего черновика: снимок
                // до неё принадлежал бы другому измерению и затёр бы старый замер.
                restoreJob?.join()

                val vehicle = vehicleRepository.getVehicleById(vehicleId)
                    ?: throw IllegalStateException("Vehicle $vehicleId not found")
                val snapshot = repository.snapshot()

                val savedId = vehicleRepository.saveDraft(
                    vehicle = vehicle,
                    sessionId = targetSessionId,
                    stage = snapshot.nextStage(),
                    readings = snapshot.measurements,
                )
                draftSessionId = savedId
                savedStateHandle[KEY_DRAFT_SESSION_ID] = savedId
                onSuccess(savedId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _saveFailed.value = true
            }
        }
    }

    private fun restoreFromDraft(): Job? {
        val vehicleRepository = vehicleRepository ?: return null
        return viewModelScope.launch {
            val draft = vehicleRepository.loadDraft(sessionId) ?: return@launch
            if (repository.holds(draft)) return@launch
            repository.restore(draft)
        }
    }

    /**
     * Восстанавливает черновик после смерти процесса.
     *
     * Живая сессия в репозитории всегда приоритетнее, поэтому восстановление
     * идёт только когда репозиторий пуст.
     */
    private fun restoreFromSavedState() {
        if (repository.measurements.value.isNotEmpty()) return

        val clearances = savedStateHandle.get<FloatArray>(KEY_CLEARANCES) ?: return
        val shims = savedStateHandle.get<FloatArray>(KEY_SHIMS) ?: return
        if (clearances.size != shims.size || clearances.isEmpty()) return

        val cylinders = savedStateHandle.get<Int>(KEY_CYLINDERS) ?: return
        val intakePerCylinder = savedStateHandle.get<Int>(KEY_INTAKE_PER_CYLINDER) ?: return
        val exhaustPerCylinder = savedStateHandle.get<Int>(KEY_EXHAUST_PER_CYLINDER) ?: return
        val spec = savedStateHandle.get<FloatArray>(KEY_SPEC) ?: return
        if (spec.size < SPEC_FIELDS) return

        repository.setEngineData(cylinders, intakePerCylinder, exhaustPerCylinder)
        repository.setClearanceLimit(spec[0], spec[1], spec[2], spec[3])

        clearances.forEachIndexed { index, clearance ->
            repository.updateMeasuredValue(
                valveNumber = index + 1,
                clearance = clearance,
                shim = shims[index],
            )
        }
    }

    private fun persistLocalDraft() {
        val measurements = repository.measurements.value
        if (measurements.isEmpty()) return

        val spec = repository.specification.value
        savedStateHandle[KEY_CYLINDERS] = repository.cylinders.value
        savedStateHandle[KEY_INTAKE_PER_CYLINDER] = repository.intakeValves.value
        savedStateHandle[KEY_EXHAUST_PER_CYLINDER] = repository.exhaustValves.value
        savedStateHandle[KEY_SPEC] = floatArrayOf(
            spec.intakeMin,
            spec.intakeMax,
            spec.exhaustMin,
            spec.exhaustMax,
        )
        savedStateHandle[KEY_CLEARANCES] = FloatArray(measurements.size) { measurements[it].clearance }
        savedStateHandle[KEY_SHIMS] = FloatArray(measurements.size) { measurements[it].shim.size }
    }

    private companion object {
        const val SPEC_FIELDS = 4

        const val KEY_CYLINDERS = "draft_cylinders"
        const val KEY_INTAKE_PER_CYLINDER = "draft_intake_per_cylinder"
        const val KEY_EXHAUST_PER_CYLINDER = "draft_exhaust_per_cylinder"
        const val KEY_SPEC = "draft_spec"
        const val KEY_CLEARANCES = "draft_clearances"
        const val KEY_SHIMS = "draft_shims"
        const val KEY_DRAFT_SESSION_ID = "draft_session_id"
    }
}
