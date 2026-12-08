package by.jadjer.shimcalculator

import by.jadjer.shimcalculator.exceptions.ClearanceError
import by.jadjer.shimcalculator.exceptions.ClearanceException
import by.jadjer.shimcalculator.models.Shim
import by.jadjer.shimcalculator.models.ValveForAdjustment
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ClearanceCalculatorTest {

    private val calculator = ClearanceCalculator()

    private val specification = ValveSpecification(
        intakeMin = 0.16f - 0.03f,
        intakeMax = 0.16f + 0.03f,
        exhaustMin = 0.31f - 0.03f,
        exhaustMax = 0.31f + 0.03f,
    )

    private val measurements = listOf(
        ValveMeasurement(1, ValveType.INTAKE, 0.18f, Shim(1, 1.450f)),
        ValveMeasurement(2, ValveType.INTAKE, 0.13f, Shim(2, 1.500f)),
        ValveMeasurement(3, ValveType.EXHAUST, 0.29f, Shim(3, 2.025f)),
        ValveMeasurement(4, ValveType.EXHAUST, 0.33f, Shim(4, 1.825f)),
        ValveMeasurement(5, ValveType.INTAKE, 0.16f, Shim(5, 1.600f)),
        ValveMeasurement(6, ValveType.INTAKE, 0.14f, Shim(6, 1.450f)),
        ValveMeasurement(7, ValveType.EXHAUST, 0.27f, Shim(7, 1.425f)),
        ValveMeasurement(8, ValveType.EXHAUST, 0.28f, Shim(8, 1.425f)),
    )

    @Test
    fun `returns one instruction per valve`() {
        val instructions = calculator.calculateSolutions(measurements, specification)

        assertEquals(measurements.size, instructions.size)
        assertEquals(
            measurements.map { it.valveNumber },
            instructions.map { it.valve.measurement.valveNumber },
        )
    }

    @Test
    fun `every resulting clearance stays within the service tolerance`() {
        val instructions = calculator.calculateSolutions(measurements, specification)

        instructions.forEach { instruction ->
            val valve: ValveForAdjustment = instruction.valve
            assertTrue(
                "valve ${valve.measurement.valveNumber}: ${instruction.newClearance}",
                instruction.newClearance in valve.getMinClearance()..valve.getMaxClearance(),
            )
        }
    }

    @Test
    fun `valves already in tolerance are reported as keep`() {
        val instructions = calculator.calculateSolutions(measurements, specification)

        // Клапан 1: 0.18 при допуске 0.13–0.19 — уже в норме.
        assertEquals(
            by.jadjer.shimcalculator.models.ActionType.KEEP,
            instructions.first { it.valve.measurement.valveNumber == 1 }.action,
        )
    }

    @Test
    fun `empty measurements are rejected`() {
        val exception = assertThrows(ClearanceException::class.java) {
            calculator.calculateSolutions(emptyList(), specification)
        }

        assertEquals(ClearanceError.NO_MEASUREMENTS, exception.error)
    }

    @Test
    fun `valve without measured clearance is rejected`() {
        val broken = listOf(ValveMeasurement(1, ValveType.INTAKE, 0f, Shim(1, 1.500f)))

        val exception = assertThrows(ClearanceException::class.java) {
            calculator.calculateSolutions(broken, specification)
        }

        assertEquals(ClearanceError.INVALID_CLEARANCE, exception.error)
        assertEquals(1, exception.valveNumber)
    }

    @Test
    fun `valve without measured shim is rejected`() {
        val broken = listOf(ValveMeasurement(2, ValveType.EXHAUST, 0.25f, Shim(2, 0f)))

        val exception = assertThrows(ClearanceException::class.java) {
            calculator.calculateSolutions(broken, specification)
        }

        assertEquals(ClearanceError.INVALID_SHIM, exception.error)
        assertEquals(2, exception.valveNumber)
    }

    @Test
    fun `inverted intake tolerance is rejected`() {
        val brokenSpec = specification.copy(intakeMin = 0.30f, intakeMax = 0.10f)

        val exception = assertThrows(ClearanceException::class.java) {
            calculator.calculateSolutions(measurements, brokenSpec)
        }

        assertEquals(ClearanceError.INVALID_INTAKE_SPEC, exception.error)
    }

    @Test
    fun `inverted exhaust tolerance is rejected`() {
        val brokenSpec = specification.copy(exhaustMin = 0.40f, exhaustMax = 0.20f)

        val exception = assertThrows(ClearanceException::class.java) {
            calculator.calculateSolutions(measurements, brokenSpec)
        }

        assertEquals(ClearanceError.INVALID_EXHAUST_SPEC, exception.error)
    }
}
