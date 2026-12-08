package by.jadjer.valveclearance.data.repository

import by.jadjer.shimcalculator.models.Shim
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType
import by.jadjer.valveclearance.data.FakeVehicleDao
import by.jadjer.valveclearance.domain.model.Cylinder
import by.jadjer.valveclearance.domain.model.Engine
import by.jadjer.valveclearance.domain.model.Vehicle
import by.jadjer.valveclearance.domain.repository.MeasurementStage
import by.jadjer.valveclearance.domain.repository.SessionStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Правка допусков в карточке транспорта меняет вердикты уже сохранённых замеров.
 */
class VehicleToleranceRecalculationTest {

    private val dao = FakeVehicleDao(sessionId = 10L)
    private val repository = VehicleRepositoryImpl(dao)

    private val vehicle = Vehicle(
        id = 1L,
        brand = "Honda",
        model = "XL1000V",
        year = 2008,
        engine = Engine(listOf(Cylinder(1, 1))),
        specification = ValveSpecification(0.10f, 0.20f, 0.20f, 0.30f),
    )

    private val readings = listOf(
        ValveMeasurement(1, ValveType.INTAKE, 0.15f, Shim(1, 0f)),
        ValveMeasurement(2, ValveType.EXHAUST, 0.25f, Shim(2, 0f)),
    )

    private val narrower = vehicle.copy(
        specification = ValveSpecification(0.16f, 0.18f, 0.26f, 0.28f),
    )

    @Before
    fun setUp() = runBlocking {
        repository.addVehicle(vehicle)
    }

    @Test
    fun `narrower tolerance reopens a closed measurement`() = runBlocking {
        repository.saveWithoutAdjustment(vehicle, sessionId = null, readings)

        repository.updateVehicle(narrower)

        val session = repository.getSessionsForVehicle(vehicle.id).first().single()
        assertEquals(SessionStatus.DRAFT, session.status)
        assertEquals(MeasurementStage.SHIMS, session.stage)
    }

    @Test
    fun `wider tolerance closes a measurement waiting for shims`() = runBlocking {
        repository.saveDraft(vehicle, sessionId = null, MeasurementStage.SHIMS, readings)

        repository.updateVehicle(vehicle.copy(specification = ValveSpecification(0.10f, 0.20f, 0.20f, 0.40f)))

        val session = repository.getSessionsForVehicle(vehicle.id).first().single()
        assertEquals(SessionStatus.NO_ADJUSTMENT, session.status)
        assertEquals(MeasurementStage.CLEARANCES, session.stage)
    }

    @Test
    fun `recalculation keeps the measurement date and readings`() = runBlocking {
        repository.saveWithoutAdjustment(vehicle, sessionId = null, readings)
        val timestamp = dao.sessions.single().timestamp

        repository.updateVehicle(narrower)

        val session = dao.sessions.single()
        assertEquals(timestamp, session.timestamp)
        assertEquals(readings.size, repository.getMeasurementsForSession(session.id).size)
    }

    @Test
    fun `adjusted measurements are not recalculated`() = runBlocking {
        val withShims = readings.map { it.copy(shim = it.shim.copy(size = 2.00f)) }
        repository.saveMeasurementSession(vehicle, withShims)

        repository.updateVehicle(narrower)

        val session = repository.getSessionsForVehicle(vehicle.id).first().single()
        assertEquals(SessionStatus.COMPLETED, session.status)
        assertEquals(MeasurementStage.SHIMS, session.stage)
    }

    @Test
    fun `saving the vehicle itself still writes the edited fields`() = runBlocking {
        val renamed = narrower.copy(model = "Varadero")

        repository.updateVehicle(renamed)

        val stored = repository.getVehicleById(vehicle.id)
        assertEquals("Varadero", stored?.model)
        assertEquals(0.18f, stored?.specification?.intakeMax ?: 0f, DELTA)
    }

    private companion object {
        const val DELTA = 0.0001f
    }
}
