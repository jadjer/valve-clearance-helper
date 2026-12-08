package by.jadjer.valveclearance.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.jadjer.valveclearance.domain.model.Vehicle
import by.jadjer.valveclearance.domain.repository.MeasurementSession
import by.jadjer.valveclearance.domain.repository.VehicleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class VehicleHistoryViewModel(
    private val repository: VehicleRepository,
    private val vehicleId: Long,
) : ViewModel() {

    val sessions: StateFlow<List<MeasurementSession>> = repository.getSessionsForVehicle(vehicleId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val _vehicle = MutableStateFlow<Vehicle?>(null)
    val vehicle: StateFlow<Vehicle?> = _vehicle.asStateFlow()

    private val _deleteFailed = MutableStateFlow(false)
    val deleteFailed: StateFlow<Boolean> = _deleteFailed.asStateFlow()

    /**
     * Открыт ли режим выбора записей истории.
     *
     * Отдельный флаг, а не «выбор не пуст»: режим входит кнопкой на верхней панели
     * и живёт, пока пользователь не закроет его сам, — снятая последняя галочка
     * не должна выкидывать из выбора.
     */
    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    /** Идентификаторы отмеченных записей; пустой набор — удалять нечего. */
    private val _selection = MutableStateFlow<Set<Long>>(emptySet())
    val selection: StateFlow<Set<Long>> = _selection.asStateFlow()

    init {
        viewModelScope.launch {
            _vehicle.value = repository.getVehicleById(vehicleId)
        }
    }

    /**
     * Входит в режим выбора и сразу отмечает запись, по которой долго нажали.
     *
     * Чекбоксы в обычном списке не показываются: единственная видимая подсказка
     * о выборе — подсветка карточки после жеста.
     */
    fun startSelection(sessionId: Long) {
        _isSelectionMode.value = true
        _selection.update { selected -> selected + sessionId }
    }

    /** Закрывает режим выбора и снимает все отметки. */
    fun exitSelection() {
        _isSelectionMode.value = false
        _selection.value = emptySet()
    }

    /** Отмечает запись или снимает с неё отметку. */
    fun toggleSelection(sessionId: Long) {
        _selection.update { selected ->
            if (sessionId in selected) selected - sessionId else selected + sessionId
        }
    }

    /**
     * Удаляет отмеченные записи истории.
     *
     * Замеры уходят каскадом на уровне БД, поэтому достаточно удалить сами сессии.
     * Режим выбора закрывается только после успеха: при ошибке отметки остаются
     * на месте, и попытку можно повторить.
     */
    fun deleteSelected() {
        val sessionIds = _selection.value
        if (sessionIds.isEmpty()) return

        viewModelScope.launch {
            try {
                sessionIds.forEach { repository.deleteSession(it) }
                exitSelection()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _deleteFailed.value = true
            }
        }
    }

    /**
     * Удаляет транспорт вместе со всей историей измерений (каскадом на уровне БД).
     *
     * @param onDeleted вызывается только после успешного удаления.
     */
    fun deleteVehicle(onDeleted: () -> Unit) {
        val vehicle = _vehicle.value ?: return
        viewModelScope.launch {
            try {
                repository.deleteVehicle(vehicle)
                onDeleted()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _deleteFailed.value = true
            }
        }
    }
}
