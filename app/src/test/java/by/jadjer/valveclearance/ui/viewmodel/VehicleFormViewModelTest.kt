package by.jadjer.valveclearance.ui.viewmodel

import by.jadjer.valveclearance.MainDispatcherRule
import by.jadjer.valveclearance.domain.model.Cylinder
import by.jadjer.valveclearance.domain.model.Engine
import by.jadjer.valveclearance.domain.model.Vehicle
import by.jadjer.valveclearance.fake.FakeVehicleRepository
import by.jadjer.shimcalculator.models.ValveSpecification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VehicleFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeVehicleRepository()

    @Test
    fun `empty form is invalid and points at required fields`() {
        val viewModel = VehicleFormViewModel(repository)

        assertFalse(viewModel.state.value.isValid)
        assertEquals(VehicleFormError.REQUIRED, viewModel.state.value.brandError)
        assertEquals(VehicleFormError.REQUIRED, viewModel.state.value.modelError)
        assertEquals(VehicleFormError.REQUIRED, viewModel.state.value.yearError)
    }

    @Test
    fun `filled form becomes valid`() {
        val viewModel = filledViewModel()

        assertTrue(viewModel.state.value.isValid)
    }

    @Test
    fun `year outside the plausible range is rejected`() {
        val viewModel = filledViewModel()
        viewModel.setYear("22")

        assertEquals(VehicleFormError.INVALID_YEAR, viewModel.state.value.yearError)
        assertFalse(viewModel.state.value.isValid)
    }

    @Test
    fun `inverted limits block saving`() {
        val viewModel = filledViewModel()
        viewModel.setIntakeMin("0.30")
        viewModel.setIntakeMax("0.10")

        assertEquals(VehicleFormError.LIMITS_MIN_ABOVE_MAX, viewModel.state.value.intakeLimitsError)
        assertFalse(viewModel.state.value.isValid)
    }

    @Test
    fun `nothing is saved while the form is invalid`() {
        val viewModel = VehicleFormViewModel(repository)
        var saved = false

        viewModel.saveVehicle { saved = true }

        assertFalse(saved)
        assertTrue(repository.added.isEmpty())
        // После попытки сохранения ошибки становятся видимыми.
        assertTrue(viewModel.state.value.showErrors)
    }

    @Test
    fun `valid form is written to the repository`() {
        val viewModel = filledViewModel()
        var saved = false

        viewModel.saveVehicle { saved = true }

        assertTrue(saved)
        val vehicle = repository.added.single()
        assertEquals("Honda", vehicle.brand)
        assertEquals("XL1000V", vehicle.model)
        assertEquals(2008, vehicle.year)
        assertEquals(4, vehicle.engine.cylinders.size)
        assertEquals(0.10f, vehicle.specification.intakeMin, DELTA)
        assertEquals(0.30f, vehicle.specification.exhaustMax, DELTA)
    }

    @Test
    fun `editing keeps the date of the last check`() {
        val existing = Vehicle(
            id = 5L,
            brand = "Honda",
            model = "XL1000V",
            year = 2008,
            engine = Engine(listOf(Cylinder(1, 1))),
            specification = ValveSpecification(0.10f, 0.20f, 0.20f, 0.30f),
            lastCheckTimestamp = 1234L,
        )
        val vehicleRepository = FakeVehicleRepository(vehicle = existing)
        val viewModel = VehicleFormViewModel(vehicleRepository, vehicleId = 5L)

        viewModel.setModel("Varadero")
        viewModel.saveVehicle {}

        assertEquals(1234L, vehicleRepository.updated.single().lastCheckTimestamp)
        assertEquals("Varadero", vehicleRepository.updated.single().model)
        assertEquals(5L, vehicleRepository.updated.single().id)
    }

    private fun filledViewModel(): VehicleFormViewModel = VehicleFormViewModel(repository).apply {
        setBrand("Honda")
        setModel("XL1000V")
        setYear("2008")
        setCylinders(4)
    }

    private companion object {
        const val DELTA = 0.0001f
    }
}
