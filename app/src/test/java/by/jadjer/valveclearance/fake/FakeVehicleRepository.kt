package by.jadjer.valveclearance.fake

import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.valveclearance.domain.model.Vehicle
import by.jadjer.valveclearance.domain.repository.MeasurementSession
import by.jadjer.valveclearance.domain.repository.MeasurementStage
import by.jadjer.valveclearance.domain.repository.SessionDraft
import by.jadjer.valveclearance.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Репозиторий транспорта для тестов ViewModel.
 *
 * @param vehicle транспорт, который вернёт [getVehicleById]; `null` — «не найден».
 */
class FakeVehicleRepository(
    var vehicle: Vehicle? = null,
    private val sessionId: Long = 7L,
    var draft: SessionDraft? = null,
) : VehicleRepository {

    val added = mutableListOf<Vehicle>()
    val updated = mutableListOf<Vehicle>()
    val deleted = mutableListOf<Vehicle>()

    /** Идентификаторы записей истории, которые удаляли через [deleteSession]. */
    val deletedSessions = mutableListOf<Long>()

    /** Заставляет [deleteSession] падать: путь ошибки удаления. */
    var failSessionDeletion = false

    var savedSessions = 0
        private set
    var savedDrafts = 0
        private set
    var completedSessions = 0
        private set

    /** Сколько раз измерение закрывали вердиктом «регулировка не требуется». */
    var savedWithoutAdjustment = 0
        private set
    var lastWithoutAdjustmentSessionId: Long? = null
        private set

    var lastDraftStage: MeasurementStage? = null
        private set
    var lastDraftReadings: List<ValveMeasurement> = emptyList()
        private set

    /** Идентификаторы, с которыми вызывали [saveDraft]: `null` — новое измерение. */
    val requestedDraftSessionIds = mutableListOf<Long?>()
    var lastDraftSessionId: Long? = null
        private set
    var lastCompletedSessionId: Long? = null
        private set

    override fun getAllVehicles(): Flow<List<Vehicle>> = flowOf(emptyList())

    override suspend fun getVehicleById(id: Long): Vehicle? = vehicle

    override suspend fun addVehicle(vehicle: Vehicle) {
        added += vehicle
    }

    override suspend fun updateVehicle(vehicle: Vehicle) {
        updated += vehicle
    }

    override suspend fun deleteVehicle(vehicle: Vehicle) {
        deleted += vehicle
    }

    override suspend fun saveMeasurementSession(
        vehicle: Vehicle,
        measurements: List<ValveMeasurement>,
    ): Long {
        savedSessions++
        return sessionId
    }

    override fun getSessionsForVehicle(vehicleId: Long): Flow<List<MeasurementSession>> =
        flowOf(emptyList())

    override suspend fun getMeasurementsForSession(sessionId: Long): List<ValveMeasurement> =
        emptyList()

    override suspend fun deleteSession(sessionId: Long) {
        if (failSessionDeletion) throw IllegalStateException("delete failed")
        deletedSessions += sessionId
    }

    override suspend fun saveDraft(
        vehicle: Vehicle,
        sessionId: Long?,
        stage: MeasurementStage,
        readings: List<ValveMeasurement>,
    ): Long {
        savedDrafts++
        requestedDraftSessionIds += sessionId
        lastDraftStage = stage
        lastDraftReadings = readings

        val savedId = sessionId ?: this.sessionId
        lastDraftSessionId = savedId
        return savedId
    }

    override suspend fun loadDraft(sessionId: Long): SessionDraft? = draft

    override suspend fun completeSession(
        sessionId: Long,
        vehicle: Vehicle,
        measurements: List<ValveMeasurement>,
    ) {
        completedSessions++
        lastCompletedSessionId = sessionId
    }

    override suspend fun saveWithoutAdjustment(
        vehicle: Vehicle,
        sessionId: Long?,
        readings: List<ValveMeasurement>,
    ): Long {
        savedWithoutAdjustment++
        lastWithoutAdjustmentSessionId = sessionId
        return sessionId ?: this.sessionId
    }
}
