package by.jadjer.shimcalculator

import by.jadjer.shimcalculator.models.Shim
import by.jadjer.shimcalculator.models.ValveForAdjustment
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkPlanBuilderTest {

    private val specification = ValveSpecification(
        intakeMin = 0.10f,
        intakeMax = 0.20f,
        exhaustMin = 0.20f,
        exhaustMax = 0.30f,
    )

    private val optimizer = ShimOptimizer()
    private val builder = WorkPlanBuilder()

    @Test
    fun `removals come first so that a swap has something to install`() {
        // Клапаны обмениваются шайбами: снять обе нужно до того, как что-то ставить.
        val instructions = optimizer.adjustValves(
            listOf(
                valve(1, ValveType.INTAKE, clearance = 0.30f, shim = 1.800f),
                valve(2, ValveType.INTAKE, clearance = 0.05f, shim = 1.950f),
            ),
        )

        val plan = builder.build(instructions)

        assertEquals(4, plan.size)
        assertTrue(plan[0] is WorkStep.Remove)
        assertTrue(plan[1] is WorkStep.Remove)
        assertTrue(plan[2] is WorkStep.InstallMoved)
        assertTrue(plan[3] is WorkStep.InstallMoved)

        val firstRemoval = plan[0] as WorkStep.Remove
        assertEquals(1, firstRemoval.valveNumber)
        assertEquals(1.800f, firstRemoval.shimSize, DELTA)
        assertEquals(2, firstRemoval.targetValveNumber)

        val firstInstall = plan[2] as WorkStep.InstallMoved
        assertEquals(1, firstInstall.valveNumber)
        assertEquals(2, firstInstall.sourceValveNumber)
        assertEquals(1.950f, firstInstall.shimSize, DELTA)
        assertEquals(0.15f, firstInstall.newClearance, DELTA)
    }

    @Test
    fun `removals are ordered by valve number`() {
        val instructions = optimizer.adjustValves(
            listOf(
                valve(5, ValveType.EXHAUST, clearance = 0.45f, shim = 1.900f),
                valve(1, ValveType.INTAKE, clearance = 0.40f, shim = 1.600f),
            ),
        )

        val removals = builder.build(instructions).filterIsInstance<WorkStep.Remove>()

        assertEquals(listOf(1, 5), removals.map { it.valveNumber })
    }

    @Test
    fun `old shim of a replaced valve is left as a spare`() {
        val instructions = optimizer.adjustValves(
            listOf(valve(1, ValveType.INTAKE, clearance = 0.40f, shim = 1.600f)),
        )

        val plan = builder.build(instructions)

        val removal = plan.filterIsInstance<WorkStep.Remove>().single()
        assertEquals(1, removal.valveNumber)
        assertNull(removal.targetValveNumber)

        val install = plan.filterIsInstance<WorkStep.InstallNew>().single()
        assertEquals(1, install.valveNumber)
        assertEquals(1.850f, install.shimSize, DELTA)
        assertEquals(0.15f, install.newClearance, DELTA)
    }

    @Test
    fun `unavailable size is carried into the plan`() {
        // 2.000 + (2.000 - 0.150) = 3.850 мм — размера нет в ассортименте.
        val instructions = optimizer.adjustValves(
            listOf(valve(1, ValveType.INTAKE, clearance = 2.000f, shim = 2.000f)),
        )

        val install = builder.build(instructions).filterIsInstance<WorkStep.InstallNew>().single()

        assertFalse(install.isAvailable)
        assertEquals(3.850f, install.shimSize, DELTA)
    }

    @Test
    fun `valve within tolerance is not touched`() {
        val instructions = optimizer.adjustValves(
            listOf(
                valve(1, ValveType.INTAKE, clearance = 0.15f, shim = 2.000f),
                valve(2, ValveType.INTAKE, clearance = 0.40f, shim = 1.600f),
            ),
        )

        val plan = builder.build(instructions)

        assertTrue(plan.filterIsInstance<WorkStep.Remove>().none { it.valveNumber == 1 })
        val kept = plan.filterIsInstance<WorkStep.Keep>().single()
        assertEquals(1, kept.valveNumber)
        assertEquals(2.000f, kept.shimSize, DELTA)
        assertEquals(0.15f, kept.clearance, DELTA)

        // Установки идут в порядке клапанов: сначала «не трогаем» для 1, потом новая шайба для 2.
        val installations = plan.filterNot { it is WorkStep.Remove }
        assertTrue(installations.first() is WorkStep.Keep)
        assertTrue(installations.last() is WorkStep.InstallNew)
    }

    @Test
    fun `plan keeps every valve of the engine`() {
        val valves = listOf(
            valve(1, ValveType.INTAKE, clearance = 0.04f, shim = 2.450f),
            valve(2, ValveType.INTAKE, clearance = 0.15f, shim = 2.000f),
            valve(3, ValveType.EXHAUST, clearance = 0.44f, shim = 1.600f),
            valve(4, ValveType.EXHAUST, clearance = 0.25f, shim = 2.100f),
        )

        val plan = builder.build(optimizer.adjustValves(valves))

        assertEquals(
            valves.map { it.measurement.valveNumber }.sorted(),
            plan.map { it.valveNumber }.distinct().sorted(),
        )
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