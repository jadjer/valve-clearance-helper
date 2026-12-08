package by.jadjer.valveclearance.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.jadjer.shimcalculator.WorkPlanBuilder
import by.jadjer.shimcalculator.WorkStep
import by.jadjer.shimcalculator.exceptions.ClearanceError
import by.jadjer.shimcalculator.exceptions.ClearanceException
import by.jadjer.shimcalculator.models.Instruction
import by.jadjer.valveclearance.domain.repository.ValveClearanceRepository
import by.jadjer.valveclearance.domain.repository.VehicleRepository
import by.jadjer.valveclearance.ui.navigation.NO_SESSION_ID
import by.jadjer.valveclearance.ui.navigation.NO_VEHICLE_ID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Расчёт инструкций и сохранение сессии замеров.
 *
 * Ошибки расчёта приходят типизированными ([ClearanceError]), чтобы экран
 * показал локализованный текст вместо английского сообщения исключения.
 */
class ResultsViewModel(
    private val repository: ValveClearanceRepository,
    private val vehicleRepository: VehicleRepository? = null,
    private val vehicleId: Long = NO_VEHICLE_ID,
    private val sessionId: Long = NO_SESSION_ID,
) : ViewModel() {

    private val workPlanBuilder = WorkPlanBuilder()

    private val _uiState = MutableStateFlow<ValveAdjustmentUiState>(ValveAdjustmentUiState.Loading)
    val uiState: StateFlow<ValveAdjustmentUiState> = _uiState.asStateFlow()

    private val _saveState = MutableStateFlow<SaveState>(SaveState.Idle)
    val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    fun calculateAdjustments() {
        _uiState.value = ValveAdjustmentUiState.Loading
        _uiState.value = try {
            val instructions = repository.getAdjustedValves()
            ValveAdjustmentUiState.Success(
                instructions = instructions,
                workPlan = workPlanBuilder.build(instructions),
            )
        } catch (e: ClearanceException) {
            ValveAdjustmentUiState.Error(
                reason = e.error,
                valveNumber = e.valveNumber,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ValveAdjustmentUiState.Error(reason = null, details = e.message)
        }
    }

    /**
     * Сохраняет сессию и вызывает [onSaved] только после успешной записи.
     *
     * Повторный вызов во время сохранения игнорируется — двойной тап по кнопке
     * не создаёт две сессии. Если сохранять некуда (быстрый расчёт без транспорта),
     * [onSaved] вызывается сразу с [NO_VEHICLE_ID].
     */
    fun saveSession(onSaved: (Long) -> Unit) {
        // Saving — защита от двойного тапа, Saved — от повторного создания сессии.
        val state = _saveState.value
        if (state is SaveState.Saving || state is SaveState.Saved) return

        if (vehicleId == NO_VEHICLE_ID || vehicleRepository == null) {
            _saveState.value = SaveState.Skipped
            onSaved(NO_VEHICLE_ID)
            return
        }

        _saveState.value = SaveState.Saving
        viewModelScope.launch {
            try {
                val savedId = vehicleRepository.saveCompletedSession(
                    vehicleId = vehicleId,
                    sessionId = sessionId,
                    measurements = repository.measurements.value,
                )

                _saveState.value = SaveState.Saved(savedId)
                onSaved(savedId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: VehicleMissingException) {
                _saveState.value = SaveState.Error(SaveError.VEHICLE_NOT_FOUND, details = null)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(SaveError.DATABASE, details = e.message)
            }
        }
    }

    /** Сбрасывает ошибку сохранения, чтобы показать её один раз. */
    fun consumeSaveError() {
        if (_saveState.value is SaveState.Error) {
            _saveState.value = SaveState.Idle
        }
    }
}

/** Состояние экрана инструкций. */
sealed interface ValveAdjustmentUiState {
    data object Loading : ValveAdjustmentUiState

    /**
     * @param instructions что делать с каждым клапаном.
     * @param workPlan тот же расчёт, разложенный в пошаговый порядок работ.
     */
    data class Success(
        val instructions: List<Instruction>,
        val workPlan: List<WorkStep> = emptyList(),
    ) : ValveAdjustmentUiState

    /**
     * @param reason причина, если расчёт отклонил входные данные; `null` — непредвиденная ошибка.
     * @param valveNumber клапан, к которому относится причина.
     * @param details технический текст для непредвиденных ошибок.
     */
    data class Error(
        val reason: ClearanceError?,
        val valveNumber: Int? = null,
        val details: String? = null,
    ) : ValveAdjustmentUiState
}

/** Состояние сохранения сессии. */
sealed interface SaveState {
    data object Idle : SaveState

    data object Saving : SaveState

    data class Saved(val sessionId: Long) : SaveState

    /** Сохранять некуда — сессия быстрого расчёта. */
    data object Skipped : SaveState

    data class Error(val reason: SaveError, val details: String?) : SaveState
}

/** Причина, по которой сессию не удалось сохранить. */
enum class SaveError {
    VEHICLE_NOT_FOUND,
    DATABASE,
}
