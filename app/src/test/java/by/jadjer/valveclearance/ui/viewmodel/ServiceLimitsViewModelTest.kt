package by.jadjer.valveclearance.ui.viewmodel

import by.jadjer.valveclearance.data.repository.ValveClearanceRepositoryImpl
import by.jadjer.valveclearance.domain.model.ClearanceLimitsError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceLimitsViewModelTest {

    private val repository = ValveClearanceRepositoryImpl()
    private val viewModel = ServiceLimitsViewModel(repository)

    @Test
    fun `initial state follows the repository`() {
        repository.setClearanceLimit(0.10f, 0.20f, 0.20f, 0.30f)

        val state = ServiceLimitsViewModel(repository).state.value

        assertEquals(0.10f, state.intake.min, DELTA)
        assertEquals(0.30f, state.exhaust.max, DELTA)
        assertTrue(state.isValid)
    }

    @Test
    fun `valid limits are written to the repository`() {
        viewModel.setIntakeLimits(0.10f, 0.20f)
        viewModel.setExhaustLimits(0.20f, 0.30f)

        assertTrue(viewModel.state.value.isValid)
        assertTrue(viewModel.save())

        val specification = repository.specification.value
        assertEquals(0.10f, specification.intakeMin, DELTA)
        assertEquals(0.20f, specification.intakeMax, DELTA)
        assertEquals(0.20f, specification.exhaustMin, DELTA)
        assertEquals(0.30f, specification.exhaustMax, DELTA)
    }

    @Test
    fun `inverted intake range is reported and not saved`() {
        viewModel.setIntakeLimits(0.30f, 0.10f)
        viewModel.setExhaustLimits(0.20f, 0.30f)

        val state = viewModel.state.value
        assertEquals(ClearanceLimitsError.MIN_ABOVE_MAX, state.intake.error)
        assertFalse(state.isValid)
        assertFalse(viewModel.save())
        assertEquals(0f, repository.specification.value.intakeMin, DELTA)
    }

    @Test
    fun `implausible clearance is not saved`() {
        viewModel.setIntakeLimits(0.10f, 1.50f)
        viewModel.setExhaustLimits(0.20f, 0.30f)

        assertEquals(ClearanceLimitsError.OUT_OF_RANGE, viewModel.state.value.intake.error)
        assertFalse(viewModel.save())
    }

    @Test
    fun `empty form is not valid`() {
        assertFalse(viewModel.state.value.isValid)
        assertFalse(viewModel.save())
    }

    private companion object {
        const val DELTA = 0.0001f
    }
}
