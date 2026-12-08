package by.jadjer.valveclearance.ui.viewmodel

import by.jadjer.shimcalculator.WorkStep
import by.jadjer.shimcalculator.exceptions.ClearanceError
import by.jadjer.shimcalculator.models.ActionType
import by.jadjer.valveclearance.MainDispatcherRule
import by.jadjer.valveclearance.data.repository.ValveClearanceRepositoryImpl
import by.jadjer.valveclearance.domain.model.Cylinder
import by.jadjer.valveclearance.domain.model.Engine
import by.jadjer.valveclearance.domain.model.Vehicle
import by.jadjer.valveclearance.fake.FakeVehicleRepository
import by.jadjer.valveclearance.ui.navigation.NO_VEHICLE_ID
import by.jadjer.shimcalculator.models.ValveSpecification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ResultsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val vehicle = Vehicle(
        id = 42L,
        brand = "Honda",
        model = "XL1000V",
        year = 2008,
        engine = Engine(listOf(Cylinder(1, 1))),
        specification = ValveSpecification(0.10f, 0.20f, 0.20f, 0.30f),
    )

    @Test
    fun `missing measurements are reported with a typed reason`() {
        val viewModel = ResultsViewModel(ValveClearanceRepositoryImpl())

        viewModel.calculateAdjustments()

        assertEquals(
            ValveAdjustmentUiState.Error(reason = ClearanceError.NO_MEASUREMENTS),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `measured valves produce instructions`() {
        val repository = measuredRepository()
        val viewModel = ResultsViewModel(repository)

        viewModel.calculateAdjustments()

        val state = viewModel.uiState.value
        assertTrue(state is ValveAdjustmentUiState.Success)
        val instructions = (state as ValveAdjustmentUiState.Success).instructions
        assertEquals(2, instructions.size)
        assertEquals(ActionType.REPLACE, instructions.first { it.valve.measurement.valveNumber == 1 }.action)
    }

    @Test
    fun `work plan is built from the calculated instructions`() {
        val viewModel = ResultsViewModel(measuredRepository())

        viewModel.calculateAdjustments()

        val state = viewModel.uiState.value as ValveAdjustmentUiState.Success
        // Сначала снимаем шайбы, только потом ставим.
        assertTrue(state.workPlan.first() is WorkStep.Remove)
        assertEquals(
            state.instructions.size,
            state.workPlan.map { it.valveNumber }.distinct().size,
        )
    }

    @Test
    fun `quick calculation without a vehicle finishes right away`() {
        val viewModel = ResultsViewModel(measuredRepository(), vehicleRepository = null)
        var finishedWith: Long? = null

        viewModel.saveSession { finishedWith = it }

        assertEquals(NO_VEHICLE_ID, finishedWith)
        assertEquals(SaveState.Skipped, viewModel.saveState.value)
    }

    @Test
    fun `vanished vehicle is reported instead of silently doing nothing`() {
        val vehicleRepository = FakeVehicleRepository(vehicle = null)
        val viewModel = ResultsViewModel(measuredRepository(), vehicleRepository, vehicleId = 42L)
        var finished = false

        viewModel.saveSession { finished = true }

        assertFalse(finished)
        val state = viewModel.saveState.value
        assertTrue(state is SaveState.Error)
        assertEquals(SaveError.VEHICLE_NOT_FOUND, (state as SaveState.Error).reason)
    }

    @Test
    fun `session is saved exactly once even if the button is tapped twice`() {
        val vehicleRepository = FakeVehicleRepository(vehicle = vehicle)
        val viewModel = ResultsViewModel(measuredRepository(), vehicleRepository, vehicleId = 42L)
        var finishedWith: Long? = null

        viewModel.saveSession { finishedWith = it }
        viewModel.saveSession { finishedWith = it }

        assertEquals(1, vehicleRepository.savedSessions)
        assertEquals(7L, finishedWith)
        assertTrue(viewModel.saveState.value is SaveState.Saved)
    }

    @Test
    fun `existing draft is completed instead of creating a duplicate`() {
        val vehicleRepository = FakeVehicleRepository(vehicle = vehicle)
        val viewModel = ResultsViewModel(
            repository = measuredRepository(),
            vehicleRepository = vehicleRepository,
            vehicleId = 42L,
            sessionId = 99L,
        )
        var finishedWith: Long? = null

        viewModel.saveSession { finishedWith = it }

        assertEquals(1, vehicleRepository.completedSessions)
        assertEquals(0, vehicleRepository.savedSessions)
        assertEquals(99L, vehicleRepository.lastCompletedSessionId)
        assertEquals(99L, finishedWith)
    }

    private fun measuredRepository(): ValveClearanceRepositoryImpl =
        ValveClearanceRepositoryImpl().apply {
            setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
            setClearanceLimit(0.10f, 0.20f, 0.20f, 0.30f)
            updateMeasuredValue(valveNumber = 1, clearance = 0.32f, shim = 1.90f)
            updateMeasuredValue(valveNumber = 2, clearance = 0.25f, shim = 2.00f)
        }
}
