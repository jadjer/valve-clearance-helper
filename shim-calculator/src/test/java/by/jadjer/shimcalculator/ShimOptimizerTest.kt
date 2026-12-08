package by.jadjer.shimcalculator

import by.jadjer.shimcalculator.exceptions.ClearanceError
import by.jadjer.shimcalculator.exceptions.ClearanceException
import by.jadjer.shimcalculator.models.ActionType
import by.jadjer.shimcalculator.models.Shim
import by.jadjer.shimcalculator.models.ValveForAdjustment
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ShimOptimizerTest {

    private val specification = ValveSpecification(
        intakeMin = 0.10f,
        intakeMax = 0.20f,
        exhaustMin = 0.20f,
        exhaustMax = 0.30f,
    )

    private val optimizer = ShimOptimizer()

    @Test
    fun `valve already in tolerance is kept unchanged`() {
        val instructions = optimizer.adjustValves(
            listOf(valve(1, ValveType.INTAKE, clearance = 0.15f, shim = 2.000f)),
        )

        val instruction = instructions.single()
        assertEquals(ActionType.KEEP, instruction.action)
        assertEquals(2.000f, instruction.newShim.size, DELTA)
        assertEquals(0.15f, instruction.newClearance, DELTA)
        assertNull(instruction.sourceValveNumber)
    }

    @Test
    fun `shim of an in-tolerance valve is never stolen by a neighbour`() {
        // Клапану 2 нужен размер 2.000 — ровно та шайба, что стоит на клапане 1.
        // Клапан 1 уже в норме и не должен пострадать, даже если оптимизатор
        // обходит его последним.
        val inTolerance = valve(1, ValveType.INTAKE, clearance = 0.15f, shim = 2.000f)
        val outOfTolerance = valve(2, ValveType.INTAKE, clearance = 0.30f, shim = 1.850f)

        val instructions = optimizer.adjustValves(listOf(outOfTolerance, inTolerance))

        assertEquals(ActionType.KEEP, instructions.first { it.valve.measurement.valveNumber == 1 }.action)
        val fixed = instructions.first { it.valve.measurement.valveNumber == 2 }
        assertEquals(ActionType.REPLACE, fixed.action)
        assertNull(fixed.sourceValveNumber)
        assertEquals(2.000f, fixed.newShim.size, DELTA)
    }

    @Test
    fun `shim is moved between two out-of-tolerance valves`() {
        // Клапан 1 нужен размер 1.950, и он есть у клапана 2.
        // Клапан 2 нуждается в размер 1.850, и он освобождается у клапана 1.
        val first = valve(1, ValveType.INTAKE, clearance = 0.30f, shim = 1.800f)
        val second = valve(2, ValveType.INTAKE, clearance = 0.05f, shim = 1.950f)

        val instructions = optimizer.adjustValves(listOf(first, second))

        val firstInstruction = instructions.first { it.valve.measurement.valveNumber == 1 }
        assertEquals(ActionType.MOVE, firstInstruction.action)
        assertEquals(2, firstInstruction.sourceValveNumber)
        assertEquals(1.950f, firstInstruction.newShim.size, DELTA)
        assertEquals(0.15f, firstInstruction.newClearance, DELTA)

        val secondInstruction = instructions.first { it.valve.measurement.valveNumber == 2 }
        assertEquals(ActionType.MOVE, secondInstruction.action)
        assertEquals(1, secondInstruction.sourceValveNumber)
        assertEquals(0.20f, secondInstruction.newClearance, DELTA)
    }

    @Test
    fun `valve is replaced when no available shim fits`() {
        val instructions = optimizer.adjustValves(
            listOf(valve(1, ValveType.INTAKE, clearance = 0.40f, shim = 1.600f)),
        )

        val instruction = instructions.single()
        assertEquals(ActionType.REPLACE, instruction.action)
        assertEquals(1.850f, instruction.newShim.size, DELTA)
        assertEquals(0.15f, instruction.newClearance, DELTA)
    }

    @Test
    fun `target shim is rounded to the 0_025 step`() {
        // 1.600 + (0.333 - 0.150) = 1.783 -> 1.775
        val instructions = optimizer.adjustValves(
            listOf(valve(1, ValveType.INTAKE, clearance = 0.333f, shim = 1.600f)),
        )

        val newShimSize = instructions.single().newShim.size
        assertEquals(1.775f, newShimSize, DELTA)
        assertEquals(0f, abs(newShimSize * 40f - Math.round(newShimSize * 40f)), DELTA)
    }

    @Test
    fun `move is preferred over a new shim even when the ideal size is out of stock`() {
        // Клапану 1 идеально нужен размер 3.450 — такого в ассортименте нет (1.200..3.300),
        // но ровно эта шайба стоит на клапане 2 и даёт зазор в допуске.
        val first = valve(1, ValveType.INTAKE, clearance = 0.35f, shim = 3.250f)
        val second = valve(2, ValveType.EXHAUST, clearance = 0.10f, shim = 3.450f)

        val instructions = optimizer.adjustValves(listOf(first, second))

        val firstInstruction = instructions.first { it.valve.measurement.valveNumber == 1 }
        assertEquals(ActionType.MOVE, firstInstruction.action)
        assertEquals(2, firstInstruction.sourceValveNumber)
        assertEquals(3.450f, firstInstruction.newShim.size, DELTA)
        assertEquals(0.15f, firstInstruction.newClearance, DELTA)

        val secondInstruction = instructions.first { it.valve.measurement.valveNumber == 2 }
        assertEquals(ActionType.MOVE, secondInstruction.action)
        assertEquals(1, secondInstruction.sourceValveNumber)
        assertEquals(0.30f, secondInstruction.newClearance, DELTA)
    }

    @Test
    fun `shim outside the assortment is still suggested but marked unavailable`() {
        // 2.000 + (2.000 - 0.150) = 3.850 мм — таких шайб не существует,
        // но расчет всё равно отдаёт инструкцию: остальные клапаны не должны пострадать.
        val instruction = optimizer.adjustValves(
            listOf(valve(3, ValveType.INTAKE, clearance = 2.000f, shim = 2.000f)),
        ).single()

        assertEquals(ActionType.REPLACE, instruction.action)
        assertEquals(3.850f, instruction.newShim.size, DELTA)
        assertEquals(0.15f, instruction.newClearance, DELTA)
        assertFalse(instruction.isShimAvailable)
    }

    @Test
    fun `shim inside the assortment is marked available`() {
        val instruction = optimizer.adjustValves(
            listOf(valve(1, ValveType.INTAKE, clearance = 0.40f, shim = 1.600f)),
        ).single()

        assertEquals(ActionType.REPLACE, instruction.action)
        assertTrue(instruction.isShimAvailable)
    }

    @Test
    fun `one doubtful valve does not hide instructions for the others`() {
        val instructions = optimizer.adjustValves(
            listOf(
                valve(1, ValveType.INTAKE, clearance = 0.21f, shim = 0.250f),
                valve(2, ValveType.EXHAUST, clearance = 0.42f, shim = 2.300f),
            ),
        )

        assertEquals(2, instructions.size)
        assertFalse(instructions.first { it.valve.measurement.valveNumber == 1 }.isShimAvailable)
        assertTrue(instructions.first { it.valve.measurement.valveNumber == 2 }.isShimAvailable)
    }

    @Test
    fun `thin measured shims do not break the whole calculation`() {
        // Реальный замер Honda XL1000V: допуски 0.13..0.19 и 0.28..0.34,
        // а измеренные шайбы — 0.20..0.55 мм. Двум клапанам нужны размеры
        // 0.300 и 0.425 мм, которых не существует, но остальные шесть
        // должны получить инструкции, а не сообщение об ошибке.
        val realSpec = ValveSpecification(0.13f, 0.19f, 0.28f, 0.34f)
        val measurements = listOf(
            ValveMeasurement(1, ValveType.INTAKE, 0.20f, Shim(1, 0.250f)),
            ValveMeasurement(2, ValveType.INTAKE, 0.21f, Shim(2, 0.200f)),
            ValveMeasurement(3, ValveType.INTAKE, 0.24f, Shim(3, 0.300f)),
            ValveMeasurement(4, ValveType.INTAKE, 0.11f, Shim(4, 0.350f)),
            ValveMeasurement(5, ValveType.EXHAUST, 0.26f, Shim(5, 0.550f)),
            ValveMeasurement(6, ValveType.EXHAUST, 0.26f, Shim(6, 0.480f)),
            ValveMeasurement(7, ValveType.EXHAUST, 0.29f, Shim(7, 0.400f)),
            ValveMeasurement(8, ValveType.EXHAUST, 0.31f, Shim(8, 0.230f)),
        )
        val valves = measurements.map { measure ->
            ValveForAdjustment(
                measurement = measure,
                specification = realSpec,
                targetClearance = if (measure.valveType == ValveType.INTAKE) 0.16f else 0.31f,
            )
        }

        val instructions = optimizer.adjustValves(valves)

        assertEquals(measurements.size, instructions.size)
        assertEquals(2, instructions.count { !it.isShimAvailable })
        instructions.forEach { instruction ->
            assertEquals(
                "valve ${instruction.valve.measurement.valveNumber}",
                true,
                instruction.valve.isWithinTolerance(instruction.newClearance),
            )
        }
    }

    @Test
    fun `duplicate valve numbers are rejected`() {
        val exception = assertThrows(ClearanceException::class.java) {
            optimizer.adjustValves(
                listOf(
                    valve(1, ValveType.INTAKE, clearance = 0.15f, shim = 2.000f),
                    valve(1, ValveType.EXHAUST, clearance = 0.25f, shim = 2.000f),
                ),
            )
        }

        assertEquals(ClearanceError.DUPLICATE_VALVE_NUMBERS, exception.error)
    }

    @Test
    fun `instructions follow the order of the input valves`() {
        val valves = listOf(
            valve(5, ValveType.EXHAUST, clearance = 0.25f, shim = 2.000f),
            valve(1, ValveType.INTAKE, clearance = 0.15f, shim = 2.000f),
            valve(3, ValveType.INTAKE, clearance = 0.12f, shim = 1.900f),
        )

        val numbers = optimizer.adjustValves(valves).map { it.valve.measurement.valveNumber }

        assertEquals(listOf(5, 1, 3), numbers)
    }

    @Test
    fun `every valve of a full engine ends up within tolerance`() {
        val valves = listOf(
            valve(1, ValveType.INTAKE, clearance = 0.04f, shim = 2.450f),
            valve(2, ValveType.INTAKE, clearance = 0.31f, shim = 1.500f),
            valve(3, ValveType.INTAKE, clearance = 0.15f, shim = 2.000f),
            valve(4, ValveType.INTAKE, clearance = 0.09f, shim = 1.850f),
            valve(5, ValveType.EXHAUST, clearance = 0.11f, shim = 2.250f),
            valve(6, ValveType.EXHAUST, clearance = 0.44f, shim = 1.600f),
            valve(7, ValveType.EXHAUST, clearance = 0.25f, shim = 2.100f),
            valve(8, ValveType.EXHAUST, clearance = 0.38f, shim = 2.300f),
        )

        val instructions = optimizer.adjustValves(valves)

        assertEquals(valves.size, instructions.size)
        instructions.forEach { instruction ->
            val valve = instruction.valve
            assertTrue(
                "valve ${valve.measurement.valveNumber}: ${instruction.newClearance}",
                instruction.newClearance in valve.getMinClearance()..valve.getMaxClearance(),
            )
        }
    }

    private fun valve(
        number: Int,
        type: ValveType,
        clearance: Float,
        shim: Float,
    ): ValveForAdjustment {
        val target = when (type) {
            ValveType.INTAKE -> (specification.intakeMin + specification.intakeMax) / 2f
            ValveType.EXHAUST -> (specification.exhaustMin + specification.exhaustMax) / 2f
        }
        return ValveForAdjustment(
            measurement = ValveMeasurement(
                valveNumber = number,
                valveType = type,
                clearance = clearance,
                shim = Shim(valveNumber = number, size = shim),
            ),
            specification = specification,
            targetClearance = target,
        )
    }

    private companion object {
        const val DELTA = 0.0001f
    }
}
