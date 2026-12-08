package by.jadjer.valveclearance.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import by.jadjer.shimcalculator.models.Shim
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType
import by.jadjer.valveclearance.MainDispatcherRule
import by.jadjer.valveclearance.data.repository.ValveClearanceRepositoryImpl
import by.jadjer.valveclearance.domain.model.Cylinder
import by.jadjer.valveclearance.domain.model.Engine
import by.jadjer.valveclearance.domain.model.Vehicle
import by.jadjer.valveclearance.domain.repository.MeasurementStage
import by.jadjer.valveclearance.domain.repository.SessionDraft
import by.jadjer.valveclearance.fake.FakeVehicleRepository
import by.jadjer.valveclearance.ui.navigation.NO_SESSION_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MeasurementsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = ValveClearanceRepositoryImpl()

    private val vehicle = Vehicle(
        id = 42L,
        brand = "Honda",
        model = "XL1000V",
        year = 2008,
        engine = Engine(listOf(Cylinder(1, 1))),
        specification = ValveSpecification(0.10f, 0.20f, 0.20f, 0.30f),
    )

    @Test
    fun `clearance stage needs both valves measured`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        val viewModel = viewModel(MeasurementStage.CLEARANCES)

        assertFalse(viewModel.isValid.value)

        viewModel.updateValue(valveNumber = 1, value = 0.15f)
        assertFalse(viewModel.isValid.value)

        viewModel.updateValue(valveNumber = 2, value = 0.25f)
        assertTrue(viewModel.isValid.value)
    }

    @Test
    fun `shim stage ignores empty clearances but needs shim sizes`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        val viewModel = viewModel(MeasurementStage.SHIMS)

        assertFalse(viewModel.isValid.value)

        viewModel.updateValue(valveNumber = 1, value = 2.00f)
        assertFalse(viewModel.isValid.value)

        viewModel.updateValue(valveNumber = 2, value = 2.10f)
        assertTrue(viewModel.isValid.value)
        // Зазоры на этом этапе не трогаются.
        assertEquals(0f, repository.measurements.value.first().clearance, DELTA)
    }

    @Test
    fun `clearance and shim are written to different fields`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)

        viewModel(MeasurementStage.CLEARANCES).updateValue(valveNumber = 1, value = 0.32f)
        viewModel(MeasurementStage.SHIMS).updateValue(valveNumber = 1, value = 1.90f)

        val measurement = repository.measurements.value.first { it.valveNumber == 1 }
        assertEquals(0.32f, measurement.clearance, DELTA)
        assertEquals(1.90f, measurement.shim.size, DELTA)
    }

    @Test
    fun `saving writes the shims stage when clearances are complete`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        val vehicleRepository = FakeVehicleRepository(vehicle = vehicle)
        val viewModel = viewModel(MeasurementStage.CLEARANCES, vehicleRepository)
        viewModel.updateValue(valveNumber = 1, value = 0.15f)
        viewModel.updateValue(valveNumber = 2, value = 0.25f)

        var saved = false
        viewModel.save { saved = true }

        assertTrue(saved)
        assertEquals(1, vehicleRepository.savedDrafts)
        assertEquals(MeasurementStage.SHIMS, vehicleRepository.lastDraftStage)
        assertEquals(2, vehicleRepository.lastDraftReadings.size)
    }

    @Test
    fun `partial clearances keep the draft on the first stage`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        val vehicleRepository = FakeVehicleRepository(vehicle = vehicle)
        val viewModel = viewModel(MeasurementStage.CLEARANCES, vehicleRepository)

        viewModel.updateValue(valveNumber = 1, value = 0.15f)
        viewModel.save {}

        assertEquals(MeasurementStage.CLEARANCES, vehicleRepository.lastDraftStage)
    }

    @Test
    fun `quick calculation has nothing to save and proceeds right away`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        val viewModel = viewModel(MeasurementStage.CLEARANCES, vehicleRepository = null)

        var proceeded = false
        viewModel.proceed { proceeded = true }

        assertTrue(proceeded)
        assertFalse(viewModel.canSaveDraft)
    }

    @Test
    fun `each save leaves its own record in history`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        val vehicleRepository = FakeVehicleRepository(vehicle = vehicle)
        val viewModel = viewModel(MeasurementStage.CLEARANCES, vehicleRepository)
        viewModel.updateValue(valveNumber = 1, value = 0.15f)

        viewModel.save {}
        viewModel.save {}
        // Переход к шайбам — продолжение последней записи, а не новый снимок.
        viewModel.proceed {}

        assertEquals(listOf(null, null, 7L), vehicleRepository.requestedDraftSessionIds)
        assertEquals(3, vehicleRepository.savedDrafts)
    }

    @Test
    fun `proceed passes the draft id to the next stage`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        val vehicleRepository = FakeVehicleRepository(vehicle = vehicle)
        val viewModel = viewModel(MeasurementStage.CLEARANCES, vehicleRepository)
        viewModel.updateValue(valveNumber = 1, value = 0.15f)
        viewModel.updateValue(valveNumber = 2, value = 0.25f)

        var nextDraftId: Long? = null
        viewModel.proceed { nextDraftId = it }

        assertEquals(7L, nextDraftId)
    }

    @Test
    fun `clearances within the factory range skip the shims stage`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        repository.setClearanceLimit(0.10f, 0.20f, 0.20f, 0.30f)
        val viewModel = viewModel(MeasurementStage.CLEARANCES, FakeVehicleRepository(vehicle))

        viewModel.updateValue(valveNumber = 1, value = 0.15f)
        assertFalse(viewModel.noAdjustmentRequired.value)

        viewModel.updateValue(valveNumber = 2, value = 0.25f)
        assertTrue(viewModel.noAdjustmentRequired.value)
    }

    @Test
    fun `out of tolerance clearance still needs the shims stage`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        repository.setClearanceLimit(0.10f, 0.20f, 0.20f, 0.30f)
        val viewModel = viewModel(MeasurementStage.CLEARANCES, FakeVehicleRepository(vehicle))

        viewModel.updateValue(valveNumber = 1, value = 0.28f)
        viewModel.updateValue(valveNumber = 2, value = 0.25f)

        assertTrue(viewModel.isValid.value)
        assertFalse(viewModel.noAdjustmentRequired.value)
    }

    @Test
    fun `shim stage never skips itself`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        repository.setClearanceLimit(0.10f, 0.20f, 0.20f, 0.30f)
        val viewModel = viewModel(MeasurementStage.SHIMS, FakeVehicleRepository(vehicle))

        viewModel.updateValue(valveNumber = 1, value = 0.15f)
        viewModel.updateValue(valveNumber = 2, value = 0.25f)

        assertFalse(viewModel.noAdjustmentRequired.value)
    }

    @Test
    fun `quick calculation keeps the two stage flow`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        repository.setClearanceLimit(0.10f, 0.20f, 0.20f, 0.30f)
        val viewModel = viewModel(MeasurementStage.CLEARANCES, vehicleRepository = null)

        viewModel.updateValue(valveNumber = 1, value = 0.15f)
        viewModel.updateValue(valveNumber = 2, value = 0.25f)

        // Сохранять некуда, поэтому шайбы всё равно придётся померить.
        assertFalse(viewModel.noAdjustmentRequired.value)
    }

    @Test
    fun `finishing within tolerance closes the measurement without adjustment`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        repository.setClearanceLimit(0.10f, 0.20f, 0.20f, 0.30f)
        val vehicleRepository = FakeVehicleRepository(vehicle = vehicle)
        val viewModel = viewModel(MeasurementStage.CLEARANCES, vehicleRepository)
        viewModel.updateValue(valveNumber = 1, value = 0.15f)
        viewModel.updateValue(valveNumber = 2, value = 0.25f)

        var finished = false
        viewModel.save { finished = true }

        assertTrue(finished)
        assertEquals(1, vehicleRepository.savedWithoutAdjustment)
        assertEquals(0, vehicleRepository.savedSessions)
        assertEquals(0, vehicleRepository.savedDrafts)
        assertFalse(viewModel.saveFailed.value)
    }

    @Test
    fun `finishing out of tolerance leaves a record waiting for adjustment`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        repository.setClearanceLimit(0.10f, 0.20f, 0.20f, 0.30f)
        val vehicleRepository = FakeVehicleRepository(vehicle = vehicle)
        val viewModel = viewModel(MeasurementStage.CLEARANCES, vehicleRepository)
        viewModel.updateValue(valveNumber = 1, value = 0.28f)
        viewModel.updateValue(valveNumber = 2, value = 0.25f)

        var finished = false
        viewModel.save { finished = true }

        assertTrue(finished)
        // Запись остаётся черновиком с заполненными зазорами: историю ждёт кнопка «Регулировать».
        assertEquals(MeasurementStage.SHIMS, vehicleRepository.lastDraftStage)
        assertEquals(0, vehicleRepository.savedWithoutAdjustment)
    }

    @Test
    fun `saving an edited record closes the same one instead of adding a copy`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        repository.setClearanceLimit(0.10f, 0.20f, 0.20f, 0.30f)
        val draft = SessionDraft(
            cylinders = 1,
            intakePerCylinder = 1,
            exhaustPerCylinder = 1,
            specification = vehicle.specification,
            readings = emptyList(),
        )
        val vehicleRepository = FakeVehicleRepository(vehicle = vehicle, draft = draft)
        val viewModel = viewModel(MeasurementStage.CLEARANCES, vehicleRepository, sessionId = 5L)
        viewModel.updateValue(valveNumber = 1, value = 0.15f)
        viewModel.updateValue(valveNumber = 2, value = 0.25f)

        viewModel.save {}

        // Правка закрывает ту же карточку: копии в истории не появляется.
        assertEquals(5L, vehicleRepository.lastWithoutAdjustmentSessionId)
        assertEquals(1, vehicleRepository.savedWithoutAdjustment)
        assertEquals(0, vehicleRepository.savedSessions)
    }

    @Test
    fun `saving an out of tolerance edit writes into the same record`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        repository.setClearanceLimit(0.10f, 0.20f, 0.20f, 0.30f)
        val draft = SessionDraft(
            cylinders = 1,
            intakePerCylinder = 1,
            exhaustPerCylinder = 1,
            specification = vehicle.specification,
            readings = emptyList(),
        )
        val vehicleRepository = FakeVehicleRepository(vehicle = vehicle, draft = draft)
        val viewModel = viewModel(MeasurementStage.CLEARANCES, vehicleRepository, sessionId = 5L)
        viewModel.updateValue(valveNumber = 1, value = 0.28f)
        viewModel.updateValue(valveNumber = 2, value = 0.25f)

        viewModel.save {}

        // Зазор вне допуска: та же карточка снова ждёт регулировки.
        assertEquals(1, vehicleRepository.requestedDraftSessionIds.size)
        assertEquals(5L, vehicleRepository.requestedDraftSessionIds.single())
        assertEquals(MeasurementStage.SHIMS, vehicleRepository.lastDraftStage)
        assertEquals(0, vehicleRepository.savedWithoutAdjustment)
    }

    @Test
    fun `existing draft is restored into the working session`() {
        val draft = SessionDraft(
            cylinders = 2,
            intakePerCylinder = 1,
            exhaustPerCylinder = 1,
            specification = ValveSpecification(0.10f, 0.20f, 0.20f, 0.30f),
            readings = listOf(
                ValveMeasurement(1, ValveType.INTAKE, 0.15f, Shim(1, 2.00f)),
                ValveMeasurement(2, ValveType.INTAKE, 0.18f, Shim(2, 0f)),
                ValveMeasurement(3, ValveType.EXHAUST, 0.25f, Shim(3, 0f)),
                ValveMeasurement(4, ValveType.EXHAUST, 0.28f, Shim(4, 0f)),
            ),
        )
        val vehicleRepository = FakeVehicleRepository(vehicle = vehicle, draft = draft)

        viewModel(MeasurementStage.SHIMS, vehicleRepository, sessionId = 5L)

        assertEquals(4, repository.measurements.value.size)
        assertEquals(0.15f, repository.measurements.value.first().clearance, DELTA)
        assertEquals(2.00f, repository.measurements.value.first().shim.size, DELTA)
        assertEquals(0.30f, repository.specification.value.exhaustMax, DELTA)
    }

    @Test
    fun `draft is restored after process death`() {
        repository.setEngineData(cylinders = 2, intakeValves = 1, exhaustValves = 1)
        repository.setClearanceLimit(0.10f, 0.20f, 0.20f, 0.30f)
        val savedStateHandle = SavedStateHandle()

        val first = MeasurementsViewModel(
            repository = repository,
            savedStateHandle = savedStateHandle,
            stage = MeasurementStage.CLEARANCES,
        )
        first.updateValue(valveNumber = 1, value = 0.15f)

        // Смерть процесса: репозиторий создаётся заново, handle восстанавливается системой.
        val freshRepository = ValveClearanceRepositoryImpl()
        MeasurementsViewModel(
            repository = freshRepository,
            savedStateHandle = savedStateHandle,
            stage = MeasurementStage.CLEARANCES,
        )

        assertEquals(4, freshRepository.measurements.value.size)
        assertEquals(2, freshRepository.cylinders.value)

        val restored = freshRepository.measurements.value.first { it.valveNumber == 1 }
        assertEquals(0.15f, restored.clearance, DELTA)
        assertEquals(0.20f, freshRepository.specification.value.intakeMax, DELTA)
    }

    @Test
    fun `live session wins over the saved state draft`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        val savedStateHandle = SavedStateHandle()

        val first = MeasurementsViewModel(
            repository = repository,
            savedStateHandle = savedStateHandle,
            stage = MeasurementStage.CLEARANCES,
        )
        first.updateValue(valveNumber = 1, value = 0.15f)

        MeasurementsViewModel(
            repository = repository,
            savedStateHandle = savedStateHandle,
            stage = MeasurementStage.CLEARANCES,
        )

        assertEquals(
            0.15f,
            repository.measurements.value.first { it.valveNumber == 1 }.clearance,
            DELTA,
        )
    }

    private fun viewModel(
        stage: MeasurementStage,
        vehicleRepository: FakeVehicleRepository? = null,
        sessionId: Long = NO_SESSION_ID,
    ) = MeasurementsViewModel(
        repository = repository,
        savedStateHandle = SavedStateHandle(),
        stage = stage,
        vehicleRepository = vehicleRepository,
        vehicleId = if (vehicleRepository == null) -1L else vehicle.id,
        sessionId = sessionId,
    )

    private companion object {
        const val DELTA = 0.0001f
    }
}
