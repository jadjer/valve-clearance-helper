package by.jadjer.valveclearance.domain.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionVerdictTest {

    @Test
    fun `partially measured draft is still in progress`() {
        assertEquals(
            SessionVerdict.IN_PROGRESS,
            session(SessionStatus.DRAFT, MeasurementStage.CLEARANCES).verdict,
        )
    }

    @Test
    fun `draft with all clearances waits for adjustment`() {
        assertEquals(
            SessionVerdict.NEEDS_ADJUSTMENT,
            session(SessionStatus.DRAFT, MeasurementStage.SHIMS).verdict,
        )
    }

    @Test
    fun `closed within tolerance needs no adjustment`() {
        assertEquals(
            SessionVerdict.WITHIN_TOLERANCE,
            session(SessionStatus.NO_ADJUSTMENT, MeasurementStage.CLEARANCES).verdict,
        )
    }

    @Test
    fun `completed session is adjusted`() {
        assertEquals(
            SessionVerdict.ADJUSTED,
            session(SessionStatus.COMPLETED, MeasurementStage.SHIMS).verdict,
        )
    }

    private fun session(status: SessionStatus, stage: MeasurementStage) = MeasurementSession(
        id = 1L,
        vehicleId = 1L,
        timestamp = 0L,
        status = status,
        stage = stage,
    )
}
