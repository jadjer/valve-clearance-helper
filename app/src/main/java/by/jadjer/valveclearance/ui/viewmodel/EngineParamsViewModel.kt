package by.jadjer.valveclearance.ui.viewmodel

import androidx.lifecycle.ViewModel
import by.jadjer.valveclearance.domain.repository.ValveClearanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Состояние формы параметров двигателя.
 *
 * Три числа описывают одну конфигурацию, поэтому и лежат вместе: экран читает
 * согласованный снимок формы, а не три независимых потока. Начальные значения
 * берутся из репозитория — умолчаний в конструкторе нет намеренно, чтобы не
 * держать второй набор «правильных» чисел рядом с сохранёнными.
 *
 * @param cylinders число цилиндров.
 * @param intakeValves впускных клапанов на цилиндр.
 * @param exhaustValves выпускных клапанов на цилиндр.
 */
data class EngineParamsUiState(
    val cylinders: Int,
    val intakeValves: Int,
    val exhaustValves: Int,
)

/**
 * Форма параметров двигателя.
 *
 * Один `StateFlow` вместо трёх, как и в [ServiceLimitsViewModel]: форма
 * заполняется целиком, и сохранение всех трёх значений — одна запись. Пока потоков было
 * три, экран собирал состояние из трёх подписок и мог получить снимок из разных
 * кадров, а [saveData] читал три значения по отдельности.
 */
class EngineParamsViewModel(private val repository: ValveClearanceRepository) : ViewModel() {

    private val _state = MutableStateFlow(
        EngineParamsUiState(
            cylinders = repository.cylinders.value,
            intakeValves = repository.intakeValves.value,
            exhaustValves = repository.exhaustValves.value,
        ),
    )
    val state: StateFlow<EngineParamsUiState> = _state.asStateFlow()

    fun setCylinders(value: Int) {
        _state.update { it.copy(cylinders = value) }
    }

    fun setIntakeValves(value: Int) {
        _state.update { it.copy(intakeValves = value) }
    }

    fun setExhaustValves(value: Int) {
        _state.update { it.copy(exhaustValves = value) }
    }

    /** Переносит параметры формы в репозиторий: все три числа одной записью. */
    fun saveData() {
        val current = _state.value
        repository.setEngineData(
            cylinders = current.cylinders,
            intakeValves = current.intakeValves,
            exhaustValves = current.exhaustValves,
        )
    }
}
