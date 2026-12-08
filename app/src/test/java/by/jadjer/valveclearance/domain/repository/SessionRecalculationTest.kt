package by.jadjer.valveclearance.domain.repository

import by.jadjer.shimcalculator.models.Shim
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionRecalculationTest {

    private val specification = ValveSpecification(0.10f, 0.20f, 0.20f, 0.30f)

    private val readings = listOf(
        ValveMeasurement(1, ValveType.INTAKE, 0.15f, Shim(1, 0f)),
        ValveMeasurement(2, ValveType.EXHAUST, 0.25f, Shim(2, 0f)),
    )

    @Test
    fun `closed record stays closed while it fits the tolerance`() {
        val result = session(SessionStatus.NO_ADJUSTMENT, MeasurementStage.CLEARANCES)
            .recalculatedSession(readings, specification)

        assertNull(result)
    }

    @Test
    fun `closed record reopens when the tolerance no longer fits`() {
        // Диапазон сузили: прежние зазоры 0.15 и 0.25 в него уже не попадают.
        val narrower = ValveSpecification(0.16f, 0.18f, 0.26f, 0.28f)

        val result = session(SessionStatus.NO_ADJUSTMENT, MeasurementStage.CLEARANCES)
            .recalculatedSession(readings, narrower)

        assertEquals(RecalculatedSession(SessionStatus.DRAFT, MeasurementStage.SHIMS), result)
    }

    @Test
    fun `draft waiting for shims closes when the tolerance became wider`() {
        val wider = ValveSpecification(0.10f, 0.20f, 0.20f, 0.40f)

        val result = session(SessionStatus.DRAFT, MeasurementStage.SHIMS)
            .recalculatedSession(readings, wider)

        assertEquals(
            RecalculatedSession(SessionStatus.NO_ADJUSTMENT, MeasurementStage.CLEARANCES),
            result,
        )
    }

    @Test
    fun `draft waiting for shims keeps waiting while it is out of tolerance`() {
        // Зазоры шире диапазона: запись и под действующий допуск ждёт регулировки.
        val outOfTolerance = readings.map { it.copy(clearance = it.clearance + 0.10f) }

        val result = session(SessionStatus.DRAFT, MeasurementStage.SHIMS)
            .recalculatedSession(outOfTolerance, specification)

        assertNull(result)
    }

    @Test
    fun `partially measured record is not judged`() {
        val partial = readings.mapIndexed { index, reading ->
            if (index == 0) reading else reading.copy(clearance = 0f)
        }

        val result = session(SessionStatus.DRAFT, MeasurementStage.CLEARANCES)
            .recalculatedSession(partial, specification)

        assertNull(result)
    }

    @Test
    fun `adjusted session is left alone`() {
        // Шайбы уже подобраны: новый допуск не отменяет выполненную регулировку.
        val narrower = ValveSpecification(0.16f, 0.18f, 0.26f, 0.28f)

        val result = session(SessionStatus.COMPLETED, MeasurementStage.SHIMS)
            .recalculatedSession(readings, narrower)

        assertNull(result)
    }

    private fun session(status: SessionStatus, stage: MeasurementStage) = MeasurementSession(
        id = 1L,
        vehicleId = 1L,
        timestamp = 0L,
        status = status,
        stage = stage,
    )
}
