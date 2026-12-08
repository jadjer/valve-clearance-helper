package by.jadjer.valveclearance.ui.viewmodel

import androidx.lifecycle.ViewModel
import by.jadjer.valveclearance.domain.model.ClearanceLimits
import by.jadjer.valveclearance.domain.repository.ValveClearanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Состояние экрана сервисных допусков.
 *
 * Один `StateFlow` вместо четырёх: правка пары «минимум/максимум» — это одна
 * эмиссия, а валидность вычисляется синхронно из тех же значений. Поэтому
 * [save] не может увидеть устаревший результат, как это было с асинхронным `combine`.
 */
class ServiceLimitsViewModel(private val repository: ValveClearanceRepository) : ViewModel() {

    private val _state = MutableStateFlow(repository.specification.value.toLimitsUiState())
    val state: StateFlow<ClearanceLimitsUiState> = _state.asStateFlow()

    fun setIntakeLimits(min: Float, max: Float) {
        _state.update { it.copy(intake = ClearanceLimits(min, max)) }
    }

    fun setExhaustLimits(min: Float, max: Float) {
        _state.update { it.copy(exhaust = ClearanceLimits(min, max)) }
    }

    /**
     * Сохраняет допуски в репозиторий.
     *
     * @return `true`, если данные корректны и записаны. При `false` экран
     * не должен уходить дальше: в репозитории остались бы прежние значения.
     */
    fun save(): Boolean {
        val current = _state.value
        if (!current.isValid) return false

        repository.setClearanceLimit(
            intakeMin = current.intake.min,
            intakeMax = current.intake.max,
            exhaustMin = current.exhaust.min,
            exhaustMax = current.exhaust.max,
        )
        return true
    }
}
