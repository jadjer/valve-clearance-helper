package by.jadjer.valveclearance.domain.model

import by.jadjer.valveclearance.ui.viewmodel.ClearanceLimitsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClearanceLimitsTest {

    @Test
    fun `valid limits have no error`() {
        val limits = ClearanceLimits(min = 0.10f, max = 0.20f)

        assertNull(limits.error)
        assertTrue(limits.isValid)
    }

    @Test
    fun `zero or negative values are rejected`() {
        assertEquals(ClearanceLimitsError.NOT_POSITIVE, ClearanceLimits(0f, 0.20f).error)
        assertEquals(ClearanceLimitsError.NOT_POSITIVE, ClearanceLimits(0.10f, 0f).error)
        assertEquals(ClearanceLimitsError.NOT_POSITIVE, ClearanceLimits(-0.10f, 0.20f).error)
    }

    @Test
    fun `inverted range is rejected`() {
        assertEquals(ClearanceLimitsError.MIN_ABOVE_MAX, ClearanceLimits(0.30f, 0.20f).error)
    }

    @Test
    fun `implausibly large clearance is rejected`() {
        val limits = ClearanceLimits(0.10f, ClearanceLimits.MAX_CLEARANCE_MM + 0.01f)

        assertEquals(ClearanceLimitsError.OUT_OF_RANGE, limits.error)
        assertFalse(limits.isValid)
    }

    @Test
    fun `ui state requires both ranges to be valid`() {
        val valid = ClearanceLimitsUiState(
            intake = ClearanceLimits(0.10f, 0.20f),
            exhaust = ClearanceLimits(0.20f, 0.30f),
        )
        val invalid = valid.copy(exhaust = ClearanceLimits(0.40f, 0.30f))

        assertTrue(valid.isValid)
        assertFalse(invalid.isValid)
    }
}
