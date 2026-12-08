package by.jadjer.valveclearance.domain.model

import by.jadjer.shimcalculator.models.Shim
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClearanceToleranceTest {

    private val specification = ValveSpecification(
        intakeMin = 0.10f,
        intakeMax = 0.20f,
        exhaustMin = 0.20f,
        exhaustMax = 0.30f,
    )

    @Test
    fun `tolerance is resolved per valve type`() {
        assertEquals(0.10f..0.20f, specification.toleranceFor(ValveType.INTAKE))
        assertEquals(0.20f..0.30f, specification.toleranceFor(ValveType.EXHAUST))
    }

    @Test
    fun `tolerance is absent when limits are not configured`() {
        val empty = ValveSpecification(0f, 0f, 0f, 0f)

        assertNull(empty.toleranceFor(ValveType.INTAKE))
        assertNull(empty.toleranceFor(ValveType.EXHAUST))
    }

    @Test
    fun `clearance inside limits is within tolerance`() {
        assertEquals(
            ClearanceStatus.WITHIN_TOLERANCE,
            clearanceStatus(ValveType.INTAKE, 0.15f, specification),
        )
        assertEquals(
            ClearanceStatus.WITHIN_TOLERANCE,
            clearanceStatus(ValveType.EXHAUST, 0.20f, specification),
        )
    }

    @Test
    fun `clearance outside limits is out of tolerance`() {
        assertEquals(
            ClearanceStatus.OUT_OF_TOLERANCE,
            clearanceStatus(ValveType.INTAKE, 0.28f, specification),
        )
        assertEquals(
            ClearanceStatus.OUT_OF_TOLERANCE,
            clearanceStatus(ValveType.EXHAUST, 0.05f, specification),
        )
    }

    @Test
    fun `empty clearance is not measured`() {
        assertEquals(
            ClearanceStatus.NOT_MEASURED,
            clearanceStatus(ValveType.INTAKE, 0f, specification),
        )
    }

    @Test
    fun `measured clearance without limits has no status`() {
        val empty = ValveSpecification(0f, 0f, 0f, 0f)

        assertEquals(
            ClearanceStatus.NO_LIMIT,
            clearanceStatus(ValveType.EXHAUST, 0.15f, empty),
        )
    }

    @Test
    fun `readings within tolerance mean no adjustment is required`() {
        val readings = listOf(
            reading(1, ValveType.INTAKE, 0.15f),
            reading(2, ValveType.EXHAUST, 0.20f),
        )

        assertTrue(readings.allWithinTolerance(specification))
    }

    @Test
    fun `a single reading out of tolerance requires adjustment`() {
        val readings = listOf(
            reading(1, ValveType.INTAKE, 0.15f),
            reading(2, ValveType.EXHAUST, 0.35f),
        )

        assertFalse(readings.allWithinTolerance(specification))
    }

    @Test
    fun `empty readings are not a hit into the range`() {
        assertFalse(emptyList<ValveMeasurement>().allWithinTolerance(specification))
    }

    @Test
    fun `readings without limits do not skip the adjustment`() {
        val readings = listOf(reading(1, ValveType.INTAKE, 0.15f))
        val empty = ValveSpecification(0f, 0f, 0f, 0f)

        assertFalse(readings.allWithinTolerance(empty))
    }

    private fun reading(valveNumber: Int, valveType: ValveType, clearance: Float) =
        ValveMeasurement(valveNumber, valveType, clearance, Shim(valveNumber, 0f))
}
