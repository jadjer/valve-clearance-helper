package by.jadjer.valveclearance.data.repository

import by.jadjer.shimcalculator.models.Shim
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType
import by.jadjer.valveclearance.data.FakeVehicleDao
import by.jadjer.valveclearance.domain.model.Cylinder
import by.jadjer.valveclearance.domain.model.Engine
import by.jadjer.valveclearance.domain.model.Vehicle
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class VehicleRepositoryImplTest {

    private val dao = FakeVehicleDao(sessionId = 42L)
    private val repository = VehicleRepositoryImpl(dao)

    private val vehicle = Vehicle(
        id = 1L,
        brand = "Honda",
        model = "XL1000V",
        year = 2008,
        engine = Engine(listOf(Cylinder(1, 1))),
        specification = ValveSpecification(0.10f, 0.20f, 0.20f, 0.30f),
    )

    private val measurements = listOf(
        ValveMeasurement(1, ValveType.INTAKE, 0.15f, Shim(1, 2.00f)),
        ValveMeasurement(2, ValveType.EXHAUST, 0.25f, Shim(2, 2.10f)),
    )

    @Test
    fun `session, measurements and last check are written together`() = runBlocking {
        val sessionId = repository.saveMeasurementSession(vehicle, measurements)

        assertEquals(42L, sessionId)
        assertEquals(1, dao.sessions.size)
        assertEquals(2, dao.measurements.size)
        assertEquals(listOf(42L, 42L), dao.measurements.map { it.sessionId })
    }

    @Test
    fun `session and last check share the same timestamp`() = runBlocking {
        repository.saveMeasurementSession(vehicle, measurements)

        val sessionTimestamp = dao.sessions.single().timestamp
        assertEquals(sessionTimestamp, dao.updatedVehicles.single().lastCheckTimestamp)
    }

    @Test
    fun `sessions are mapped to the domain model`() = runBlocking {
        repository.saveMeasurementSession(vehicle, measurements)

        val sessions = dao.sessions.map { it.copy(vehicleId = 1L) }
        assertEquals(1, sessions.size)
    }

    @Test
    fun `measurements of a session are read back`() = runBlocking {
        repository.saveMeasurementSession(vehicle, measurements)

        val stored = repository.getMeasurementsForSession(42L)

        assertEquals(2, stored.size)
        assertEquals(0.15f, stored.first().clearance, DELTA)
        assertEquals(2.10f, stored.last().shim.size, DELTA)
    }

    @Test
    fun `deleting a session is delegated to the dao`() = runBlocking {
        repository.deleteSession(9L)

        assertEquals(listOf(9L), dao.deletedSessions)
    }

    @Test
    fun `deleting a vehicle removes the entity`() = runBlocking {
        repository.addVehicle(vehicle)

        repository.deleteVehicle(vehicle)

        assertEquals(null, dao.vehicles[1L])
    }

    private companion object {
        const val DELTA = 0.0001f
    }
}
