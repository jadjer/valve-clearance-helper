package by.jadjer.valveclearance.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.valveclearance.domain.model.ClearanceLimits
import by.jadjer.valveclearance.domain.model.ClearanceLimitsError
import by.jadjer.valveclearance.domain.model.Cylinder
import by.jadjer.valveclearance.domain.model.Engine
import by.jadjer.valveclearance.domain.model.Vehicle
import by.jadjer.valveclearance.domain.repository.VehicleRepository
import by.jadjer.valveclearance.ui.common.toMillimetersOrNull
import by.jadjer.valveclearance.ui.navigation.NO_VEHICLE_ID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Что именно не так с полем формы транспорта. */
enum class VehicleFormError {
    REQUIRED,
    INVALID_YEAR,
    INVALID_NUMBER,
    LIMITS_NOT_POSITIVE,
    LIMITS_MIN_ABOVE_MAX,
    LIMITS_OUT_OF_RANGE,
}

/**
 * Состояние формы транспорта.
 *
 * Ошибки вычисляются на лету из тех же строк, что видит пользователь,
 * поэтому форма не может сохранить пустое имя или нулевые допуски.
 *
 * @param showErrors показывать ли ошибки — включается после попытки сохранения.
 */
data class VehicleFormUiState(
    val brand: String = "",
    val model: String = "",
    val year: String = "",
    val cylinders: Int = 1,
    val intakeValves: Int = 1,
    val exhaustValves: Int = 1,
    val intakeMin: String = DEFAULT_INTAKE_MIN,
    val intakeMax: String = DEFAULT_INTAKE_MAX,
    val exhaustMin: String = DEFAULT_EXHAUST_MIN,
    val exhaustMax: String = DEFAULT_EXHAUST_MAX,
    val showErrors: Boolean = false,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
) {
    val brandError: VehicleFormError? get() = if (brand.isBlank()) VehicleFormError.REQUIRED else null

    val modelError: VehicleFormError? get() = if (model.isBlank()) VehicleFormError.REQUIRED else null

    val yearError: VehicleFormError?
        get() {
            if (year.isBlank()) return VehicleFormError.REQUIRED
            val value = year.trim().toIntOrNull() ?: return VehicleFormError.INVALID_YEAR
            return if (value in MIN_YEAR..MAX_YEAR) null else VehicleFormError.INVALID_YEAR
        }

    val intakeLimitsError: VehicleFormError? get() = limitsError(intakeMin, intakeMax)

    val exhaustLimitsError: VehicleFormError? get() = limitsError(exhaustMin, exhaustMax)

    val isValid: Boolean
        get() = brandError == null &&
            modelError == null &&
            yearError == null &&
            intakeLimitsError == null &&
            exhaustLimitsError == null

    private fun limitsError(min: String, max: String): VehicleFormError? {
        if (min.isBlank() || max.isBlank()) return VehicleFormError.REQUIRED
        val minValue = min.toMillimetersOrNull() ?: return VehicleFormError.INVALID_NUMBER
        val maxValue = max.toMillimetersOrNull() ?: return VehicleFormError.INVALID_NUMBER

        return when (ClearanceLimits(minValue, maxValue).error) {
            null -> null
            ClearanceLimitsError.NOT_POSITIVE -> VehicleFormError.LIMITS_NOT_POSITIVE
            ClearanceLimitsError.MIN_ABOVE_MAX -> VehicleFormError.LIMITS_MIN_ABOVE_MAX
            ClearanceLimitsError.OUT_OF_RANGE -> VehicleFormError.LIMITS_OUT_OF_RANGE
        }
    }

    companion object {
        const val MIN_YEAR = 1900
        const val MAX_YEAR = 2100

        const val DEFAULT_INTAKE_MIN = "0.10"
        const val DEFAULT_INTAKE_MAX = "0.20"
        const val DEFAULT_EXHAUST_MIN = "0.20"
        const val DEFAULT_EXHAUST_MAX = "0.30"
    }
}

/**
 * Форма добавления и редактирования транспорта.
 *
 * При редактировании дата последней проверки переносится из исходной записи,
 * чтобы сохранение формы не сбрасывало историю.
 */
class VehicleFormViewModel(
    private val repository: VehicleRepository,
    private val vehicleId: Long = NO_VEHICLE_ID,
) : ViewModel() {

    private val _state = MutableStateFlow(VehicleFormUiState())
    val state: StateFlow<VehicleFormUiState> = _state.asStateFlow()

    private var loadedVehicle: Vehicle? = null

    init {
        if (vehicleId != NO_VEHICLE_ID) {
            viewModelScope.launch {
                repository.getVehicleById(vehicleId)?.let { vehicle ->
                    loadedVehicle = vehicle
                    _state.value = vehicle.toFormState()
                }
            }
        }
    }

    fun setBrand(value: String) = _state.update { it.copy(brand = value) }

    fun setModel(value: String) = _state.update { it.copy(model = value) }

    fun setYear(value: String) = _state.update { it.copy(year = value) }

    fun setCylinders(value: Int) = _state.update { it.copy(cylinders = value) }

    fun setIntakeValves(value: Int) = _state.update { it.copy(intakeValves = value) }

    fun setExhaustValves(value: Int) = _state.update { it.copy(exhaustValves = value) }

    fun setIntakeMin(value: String) = _state.update { it.copy(intakeMin = value) }

    fun setIntakeMax(value: String) = _state.update { it.copy(intakeMax = value) }

    fun setExhaustMin(value: String) = _state.update { it.copy(exhaustMin = value) }

    fun setExhaustMax(value: String) = _state.update { it.copy(exhaustMax = value) }

    /**
     * Сохраняет транспорт.
     *
     * Если данные некорректны, ошибки становятся видимыми, а [onSaved] не вызывается:
     * пользователь остаётся на форме и видит, что исправить.
     */
    fun saveVehicle(onSaved: () -> Unit) {
        val current = _state.value
        if (current.isSaving) return

        if (!current.isValid) {
            _state.update { it.copy(showErrors = true) }
            return
        }

        _state.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                val vehicle = current.toVehicle(
                    id = if (vehicleId == NO_VEHICLE_ID) 0L else vehicleId,
                    lastCheckTimestamp = loadedVehicle?.lastCheckTimestamp ?: 0L,
                )
                if (vehicleId == NO_VEHICLE_ID) {
                    repository.addVehicle(vehicle)
                } else {
                    repository.updateVehicle(vehicle)
                }
                _state.update { it.copy(isSaving = false) }
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    private fun Vehicle.toFormState(): VehicleFormUiState {
        val cylinder = engine.cylinders.firstOrNull()
        return VehicleFormUiState(
            brand = brand,
            model = model,
            year = year.toString(),
            cylinders = engine.cylinders.size,
            intakeValves = cylinder?.intakePerCylinder ?: 1,
            exhaustValves = cylinder?.exhaustPerCylinder ?: 1,
            intakeMin = specification.intakeMin.toString(),
            intakeMax = specification.intakeMax.toString(),
            exhaustMin = specification.exhaustMin.toString(),
            exhaustMax = specification.exhaustMax.toString(),
        )
    }

    private fun VehicleFormUiState.toVehicle(id: Long, lastCheckTimestamp: Long): Vehicle {
        // Значения гарантированно валидны: проверено в isValid перед вызовом.
        return Vehicle(
            id = id,
            brand = brand.trim(),
            model = model.trim(),
            year = year.trim().toInt(),
            engine = Engine(List(cylinders) { Cylinder(intakeValves, exhaustValves) }),
            specification = ValveSpecification(
                intakeMin = intakeMin.toMillimetersOrNull() ?: 0f,
                intakeMax = intakeMax.toMillimetersOrNull() ?: 0f,
                exhaustMin = exhaustMin.toMillimetersOrNull() ?: 0f,
                exhaustMax = exhaustMax.toMillimetersOrNull() ?: 0f,
            ),
            lastCheckTimestamp = lastCheckTimestamp,
        )
    }
}
