package by.jadjer.valveclearance.data.repository

import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.valveclearance.data.local.dao.VehicleDAO
import by.jadjer.valveclearance.data.local.entity.MeasurementSessionEntity
import by.jadjer.valveclearance.data.mapper.toDomainModel
import by.jadjer.valveclearance.data.mapper.toEntity
import by.jadjer.valveclearance.domain.model.Vehicle
import by.jadjer.valveclearance.domain.repository.MeasurementSession
import by.jadjer.valveclearance.domain.repository.MeasurementStage
import by.jadjer.valveclearance.domain.repository.SessionDraft
import by.jadjer.valveclearance.domain.repository.SessionStatus
import by.jadjer.valveclearance.domain.repository.VehicleRepository
import by.jadjer.valveclearance.domain.repository.recalculatedSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class VehicleRepositoryImpl(private val vehicleDao: VehicleDAO) : VehicleRepository {

    override fun getAllVehicles(): Flow<List<Vehicle>> {
        return vehicleDao.getAllVehicles().map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun getVehicleById(id: Long): Vehicle? {
        return vehicleDao.getVehicleById(id)?.toDomainModel()
    }

    override suspend fun addVehicle(vehicle: Vehicle) {
        vehicleDao.insertVehicle(vehicle.toEntity())
    }

    override suspend fun updateVehicle(vehicle: Vehicle) {
        // Правка допусков меняет и вердикты уже сохранённых замеров: историю
        // пересчитываем по новым границам, иначе карточки показывали бы старые оценки.
        val readingsBySession = vehicleDao.getMeasurementsForVehicle(vehicle.id)
            .groupBy { it.sessionId }
            .mapValues { entry -> entry.value.map { it.toDomainModel() } }

        val recalculated = vehicleDao.getSessionsForVehicleOnce(vehicle.id).mapNotNull { session ->
            val verdict = session.toDomainModel().recalculatedSession(
                readings = readingsBySession[session.id].orEmpty(),
                specification = vehicle.specification,
            ) ?: return@mapNotNull null

            session.copy(status = verdict.status.name, stage = verdict.stage.name)
        }

        vehicleDao.updateVehicleWithSessions(vehicle.toEntity(), recalculated)
    }

    override suspend fun deleteVehicle(vehicle: Vehicle) {
        vehicleDao.deleteVehicle(vehicle.toEntity())
    }

    override suspend fun saveMeasurementSession(
        vehicle: Vehicle,
        measurements: List<ValveMeasurement>,
    ): Long {
        // Одна метка времени на всю операцию: сессия и lastCheckTimestamp совпадают.
        val timestamp = System.currentTimeMillis()

        return vehicleDao.insertSessionWithMeasurements(
            session = MeasurementSessionEntity(
                vehicleId = vehicle.id,
                timestamp = timestamp,
                status = SessionStatus.COMPLETED.name,
                stage = MeasurementStage.SHIMS.name,
            ),
            measurements = measurements.map { it.toEntity(sessionId = 0L) },
            vehicle = vehicle.toEntity().copy(lastCheckTimestamp = timestamp),
        )
    }

    override fun getSessionsForVehicle(vehicleId: Long): Flow<List<MeasurementSession>> {
        return vehicleDao.getSessionsForVehicle(vehicleId).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun getMeasurementsForSession(sessionId: Long): List<ValveMeasurement> {
        return vehicleDao.getMeasurementsForSession(sessionId).map { it.toDomainModel() }
    }

    override suspend fun deleteSession(sessionId: Long) {
        vehicleDao.deleteSession(sessionId)
    }

    override suspend fun saveDraft(
        vehicle: Vehicle,
        sessionId: Long?,
        stage: MeasurementStage,
        readings: List<ValveMeasurement>,
    ): Long {
        val timestamp = System.currentTimeMillis()
        val entities = readings.map { it.toEntity(sessionId = 0L) }

        // Правка переписывает свою запись, а не заводит рядом вторую: замер с нуля
        // приходит сюда с `sessionId = null` и получает отдельную карточку истории.
        // Закрытая запись после правки снова становится черновиком: зазоры изменились.
        val existing = sessionId
            ?.let { vehicleDao.getSession(it) }
            ?.takeIf { it.vehicleId == vehicle.id }
        return if (existing == null) {
            vehicleDao.insertDraft(
                session = MeasurementSessionEntity(
                    vehicleId = vehicle.id,
                    timestamp = timestamp,
                    status = SessionStatus.DRAFT.name,
                    stage = stage.name,
                ),
                measurements = entities,
            )
        } else {
            vehicleDao.replaceSessionReadings(
                sessionId = existing.id,
                status = SessionStatus.DRAFT.name,
                stage = stage.name,
                timestamp = timestamp,
                measurements = entities,
            )
            existing.id
        }
    }

    override suspend fun loadDraft(sessionId: Long): SessionDraft? {
        val session = vehicleDao.getSession(sessionId) ?: return null
        val vehicle = vehicleDao.getVehicleById(session.vehicleId)?.toDomainModel() ?: return null

        val cylinder = vehicle.engine.cylinders.firstOrNull()
        return SessionDraft(
            cylinders = vehicle.engine.cylinders.size,
            intakePerCylinder = cylinder?.intakePerCylinder ?: 1,
            exhaustPerCylinder = cylinder?.exhaustPerCylinder ?: 1,
            specification = vehicle.specification,
            readings = vehicleDao.getMeasurementsForSession(sessionId).map { it.toDomainModel() },
        )
    }

    override suspend fun completeSession(
        sessionId: Long,
        vehicle: Vehicle,
        measurements: List<ValveMeasurement>,
    ) {
        val timestamp = System.currentTimeMillis()
        vehicleDao.closeDraft(
            sessionId = sessionId,
            status = SessionStatus.COMPLETED.name,
            stage = MeasurementStage.SHIMS.name,
            measurements = measurements.map { it.toEntity(sessionId = 0L) },
            vehicle = vehicle.toEntity().copy(lastCheckTimestamp = timestamp),
            timestamp = timestamp,
        )
    }

    override suspend fun saveWithoutAdjustment(
        vehicle: Vehicle,
        sessionId: Long?,
        readings: List<ValveMeasurement>,
    ): Long {
        val timestamp = System.currentTimeMillis()
        val entities = readings.map { it.toEntity(sessionId = 0L) }
        val checkedVehicle = vehicle.toEntity().copy(lastCheckTimestamp = timestamp)

        // Правка закрывает ту же запись: свой черновик и уже закрытое измерение
        // переписываются на месте, копия в истории не появляется.
        val existing = sessionId
            ?.let { vehicleDao.getSession(it) }
            ?.takeIf { it.vehicleId == vehicle.id }

        return if (existing == null) {
            vehicleDao.insertSessionWithMeasurements(
                session = MeasurementSessionEntity(
                    vehicleId = vehicle.id,
                    timestamp = timestamp,
                    status = SessionStatus.NO_ADJUSTMENT.name,
                    stage = MeasurementStage.CLEARANCES.name,
                ),
                measurements = entities,
                vehicle = checkedVehicle,
            )
        } else {
            vehicleDao.closeDraft(
                sessionId = existing.id,
                status = SessionStatus.NO_ADJUSTMENT.name,
                stage = MeasurementStage.CLEARANCES.name,
                measurements = entities,
                vehicle = checkedVehicle,
                timestamp = timestamp,
            )
            existing.id
        }
    }
}
