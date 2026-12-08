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
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Жизненный цикл черновика: сохранили зазоры → подняли через день → дописали шайбы.
 */
class VehicleDraftRepositoryTest {

    private val dao = FakeVehicleDao(sessionId = 10L)
    private val repository = VehicleRepositoryImpl(dao)

    private val vehicle = Vehicle(
        id = 1L,
        brand = "Honda",
        model = "XL1000V",
        year = 2008,
        engine = Engine(listOf(Cylinder(2, 1), Cylinder(2, 1))),
        specification = ValveSpecification(0.10f, 0.20f, 0.20f, 0.30f),
    )

    private val clearances = listOf(
        ValveMeasurement(1, ValveType.INTAKE, 0.15f, Shim(1, 0f)),
        ValveMeasurement(2, ValveType.INTAKE, 0.18f, Shim(2, 0f)),
        ValveMeasurement(3, ValveType.INTAKE, 0.20f, Shim(3, 0f)),
        ValveMeasurement(4, ValveType.INTAKE, 0.12f, Shim(4, 0f)),
        ValveMeasurement(5, ValveType.EXHAUST, 0.25f, Shim(5, 0f)),
        ValveMeasurement(6, ValveType.EXHAUST, 0.28f, Shim(6, 0f)),
        ValveMeasurement(7, ValveType.EXHAUST, 0.22f, Shim(7, 0f)),
        ValveMeasurement(8, ValveType.EXHAUST, 0.30f, Shim(8, 0f)),
    )

    @Before
    fun setUp() = runBlocking {
        // Транспорт должен существовать: черновик поднимается вместе с его параметрами.
        repository.addVehicle(vehicle)
    }

    @Test
    fun `draft is saved with the requested stage`() = runBlocking {
        val sessionId = repository.saveDraft(vehicle, sessionId = null, MeasurementStage.SHIMS, clearances)

        assertEquals(10L, sessionId)
        val session = repository.getSessionsForVehicle(vehicle.id).first().single()
        assertEquals(SessionStatus.DRAFT, session.status)
        assertEquals(MeasurementStage.SHIMS, session.stage)
    }

    @Test
    fun `second save updates the same draft instead of creating a copy`() = runBlocking {
        val draftId = repository.saveDraft(vehicle, sessionId = null, MeasurementStage.CLEARANCES, clearances)
        repository.saveDraft(vehicle, sessionId = draftId, MeasurementStage.SHIMS, clearances)

        assertEquals(1, dao.sessions.size)
        assertEquals(8, dao.measurements.size)
        assertEquals("SHIMS", dao.sessions.single().stage)
    }

    @Test
    fun `new measurement keeps the previous draft untouched`() = runBlocking {
        val firstDraft = repository.saveDraft(vehicle, sessionId = null, MeasurementStage.CLEARANCES, clearances)
        val secondDraft = repository.saveDraft(
            vehicle,
            sessionId = null,
            MeasurementStage.CLEARANCES,
            clearances.map { it.copy(clearance = 0f) },
        )

        assertNotEquals(firstDraft, secondDraft)
        assertEquals(2, dao.sessions.size)
        // Замеры первого измерения остались на месте, второе пишет в свою запись.
        assertEquals(8, repository.getMeasurementsForSession(firstDraft).count { it.clearance > 0f })
        assertEquals(0, repository.getMeasurementsForSession(secondDraft).count { it.clearance > 0f })
    }

    @Test
    fun `editing a completed session rewrites it in place`() = runBlocking {
        val completedId = repository.saveDraft(vehicle, sessionId = null, MeasurementStage.SHIMS, clearances)
        repository.completeSession(completedId, vehicle, clearances)

        val editedId = repository.saveDraft(
            vehicle,
            sessionId = completedId,
            MeasurementStage.CLEARANCES,
            clearances,
        )

        // Правка не заводит копию: та же карточка снова ждёт регулировки.
        assertEquals(completedId, editedId)
        assertEquals(1, dao.sessions.size)
        val edited = dao.sessions.single()
        assertEquals(SessionStatus.DRAFT.name, edited.status)
        assertEquals(MeasurementStage.CLEARANCES.name, edited.stage)
        assertEquals(clearances.size, repository.getMeasurementsForSession(completedId).size)
    }

    @Test
    fun `closing an already closed session rewrites it in place`() = runBlocking {
        val completedId = repository.saveDraft(vehicle, sessionId = null, MeasurementStage.SHIMS, clearances)
        repository.completeSession(completedId, vehicle, clearances)

        val closedId = repository.saveWithoutAdjustment(vehicle, completedId, clearances)

        assertEquals(completedId, closedId)
        assertEquals(1, dao.sessions.size)
        assertEquals(SessionStatus.NO_ADJUSTMENT.name, dao.sessions.single().status)
    }

    @Test
    fun `saving the same draft refreshes its save time`() = runBlocking {
        val draftId = repository.saveDraft(vehicle, sessionId = null, MeasurementStage.CLEARANCES, clearances)
        val firstTimestamp = dao.sessions.single().timestamp

        Thread.sleep(5)
        repository.saveDraft(vehicle, sessionId = draftId, MeasurementStage.SHIMS, clearances)

        assertTrue(dao.sessions.single().timestamp > firstTimestamp)
    }

    @Test
    fun `draft is loaded with the vehicle parameters`() = runBlocking {
        val sessionId = repository.saveDraft(vehicle, sessionId = null, MeasurementStage.SHIMS, clearances)

        val draft = repository.loadDraft(sessionId)

        assertNotNull(draft)
        requireNotNull(draft)
        assertEquals(2, draft.cylinders)
        assertEquals(2, draft.intakePerCylinder)
        assertEquals(1, draft.exhaustPerCylinder)
        assertEquals(0.30f, draft.specification.exhaustMax, DELTA)
        assertEquals(8, draft.readings.size)
        assertEquals(0.15f, draft.readings.first().clearance, DELTA)
    }

    @Test
    fun `unknown session has no draft`() = runBlocking {
        assertNull(repository.loadDraft(404L))
    }

    @Test
    fun `measurement within tolerance is closed with its own verdict`() = runBlocking {
        val sessionId = repository.saveDraft(vehicle, sessionId = null, MeasurementStage.SHIMS, clearances)

        repository.saveWithoutAdjustment(vehicle, sessionId, clearances)

        val session = repository.getSessionsForVehicle(vehicle.id).first().single()
        assertEquals(SessionStatus.NO_ADJUSTMENT, session.status)
        assertEquals(MeasurementStage.CLEARANCES, session.stage)
        assertEquals(clearances.size, repository.getMeasurementsForSession(sessionId).size)
        // Двигатель осмотрен — дата проверки транспорта сдвигается.
        assertEquals(session.timestamp, dao.updatedVehicles.single().lastCheckTimestamp)
    }

    @Test
    fun `measurement within tolerance without a draft starts a new record`() = runBlocking {
        repository.saveWithoutAdjustment(vehicle, sessionId = null, clearances)

        val session = repository.getSessionsForVehicle(vehicle.id).first().single()
        assertEquals(SessionStatus.NO_ADJUSTMENT, session.status)
    }

    @Test
    fun `completed session stops being a draft`() = runBlocking {
        val sessionId = repository.saveDraft(vehicle, sessionId = null, MeasurementStage.SHIMS, clearances)

        val withShims = clearances.map { it.copy(shim = it.shim.copy(size = 2.00f)) }
        repository.completeSession(sessionId, vehicle, withShims)

        val session = repository.getSessionsForVehicle(vehicle.id).first().single()
        assertEquals(SessionStatus.COMPLETED, session.status)
        assertEquals(MeasurementStage.SHIMS, session.stage)
        assertEquals(withShims.size, repository.getMeasurementsForSession(sessionId).size)
    }

    @Test
    fun `completing a draft updates the last check timestamp`() = runBlocking {
        val sessionId = repository.saveDraft(vehicle, sessionId = null, MeasurementStage.SHIMS, clearances)

        repository.completeSession(sessionId, vehicle, clearances)

        val session = dao.sessions.single()
        assertEquals(session.timestamp, dao.updatedVehicles.single().lastCheckTimestamp)
    }

    private companion object {
        const val DELTA = 0.0001f
    }
}
