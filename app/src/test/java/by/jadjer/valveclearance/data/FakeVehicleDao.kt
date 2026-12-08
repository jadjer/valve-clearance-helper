package by.jadjer.valveclearance.data

import by.jadjer.valveclearance.data.local.dao.VehicleDAO
import by.jadjer.valveclearance.data.local.entity.MeasurementSessionEntity
import by.jadjer.valveclearance.data.local.entity.ValveMeasurementEntity
import by.jadjer.valveclearance.data.local.entity.VehicleEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * DAO в памяти для проверки репозитория без Room и Robolectric.
 *
 * Методы с `@Transaction` не переопределяются: тест проверяет именно их
 * поведение по умолчанию.
 */
class FakeVehicleDao(
    private val sessionId: Long = 42L,
) : VehicleDAO {

    val vehicles = mutableMapOf<Long, VehicleEntity>()
    val sessions = mutableListOf<MeasurementSessionEntity>()
    val measurements = mutableListOf<ValveMeasurementEntity>()
    val updatedVehicles = mutableListOf<VehicleEntity>()
    val deletedSessions = mutableListOf<Long>()

    private var generatedOnce = false

    override fun getAllVehicles(): Flow<List<VehicleEntity>> = flowOf(vehicles.values.toList())

    override suspend fun getVehicleById(id: Long): VehicleEntity? = vehicles[id]

    override suspend fun insertVehicle(vehicle: VehicleEntity): Long {
        vehicles[vehicle.id] = vehicle
        return vehicle.id
    }

    override suspend fun deleteVehicle(vehicle: VehicleEntity) {
        vehicles.remove(vehicle.id)
    }

    override suspend fun updateVehicle(vehicle: VehicleEntity) {
        updatedVehicles += vehicle
        vehicles[vehicle.id] = vehicle
    }

    override suspend fun insertSession(session: MeasurementSessionEntity): Long {
        // Как и настоящий autoGenerate: первый id задаётся тестом, дальше — по порядку.
        val id = if (session.id == 0L) {
            if (generatedOnce) sessionId + sessions.size else sessionId.also { generatedOnce = true }
        } else {
            session.id
        }
        sessions += session.copy(id = id)
        return id
    }

    override suspend fun insertMeasurements(measurements: List<ValveMeasurementEntity>) {
        this.measurements += measurements
    }

    override fun getSessionsForVehicle(vehicleId: Long): Flow<List<MeasurementSessionEntity>> =
        flowOf(sessions.filter { it.vehicleId == vehicleId })

    override suspend fun getSessionsForVehicleOnce(vehicleId: Long): List<MeasurementSessionEntity> =
        sessions.filter { it.vehicleId == vehicleId }

    override suspend fun getMeasurementsForVehicle(vehicleId: Long): List<ValveMeasurementEntity> {
        val ids = sessions.filter { it.vehicleId == vehicleId }.map { it.id }.toSet()
        return measurements.filter { it.sessionId in ids }
    }

    override suspend fun getSession(id: Long): MeasurementSessionEntity? =
        sessions.firstOrNull { it.id == id }

    override suspend fun getMeasurementsForSession(sessionId: Long): List<ValveMeasurementEntity> =
        measurements.filter { it.sessionId == sessionId }

    override suspend fun deleteMeasurementsForSession(sessionId: Long) {
        measurements.removeAll { it.sessionId == sessionId }
    }

    override suspend fun deleteSession(sessionId: Long) {
        deletedSessions += sessionId
        sessions.removeAll { it.id == sessionId }
    }

    override suspend fun updateSessionState(
        sessionId: Long,
        status: String,
        stage: String,
        timestamp: Long,
    ) {
        sessions.replaceAll {
            if (it.id == sessionId) {
                it.copy(status = status, stage = stage, timestamp = timestamp)
            } else {
                it
            }
        }
    }

    override suspend fun updateSession(session: MeasurementSessionEntity) {
        sessions.replaceAll { if (it.id == session.id) session else it }
    }
}
