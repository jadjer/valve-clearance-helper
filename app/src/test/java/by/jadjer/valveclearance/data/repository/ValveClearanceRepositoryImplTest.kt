package by.jadjer.valveclearance.data.repository

import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType
import by.jadjer.valveclearance.domain.model.Cylinder
import by.jadjer.valveclearance.domain.model.Engine
import by.jadjer.valveclearance.domain.model.Vehicle
import by.jadjer.valveclearance.domain.repository.startSessionFor
import org.junit.Assert.assertEquals
import org.junit.Test

class ValveClearanceRepositoryImplTest {

    private val repository = ValveClearanceRepositoryImpl()

    @Test
    fun `engine data lays valves out intake first`() {
        repository.setEngineData(cylinders = 2, intakeValves = 2, exhaustValves = 1)

        val measurements = repository.measurements.value
        assertEquals(6, measurements.size)
        assertEquals(
            listOf(
                ValveType.INTAKE,
                ValveType.INTAKE,
                ValveType.INTAKE,
                ValveType.INTAKE,
                ValveType.EXHAUST,
                ValveType.EXHAUST,
            ),
            measurements.map { it.valveType },
        )
        assertEquals((1..6).toList(), measurements.map { it.valveNumber })
    }

    @Test
    fun `repeating the same engine data keeps the entered measurements`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        repository.updateMeasuredValue(valveNumber = 1, clearance = 0.15f, shim = 2.00f)

        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)

        assertEquals(0.15f, repository.measurements.value.first().clearance, DELTA)
    }

    @Test
    fun `changing the engine data resets the measurements`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        repository.updateMeasuredValue(valveNumber = 1, clearance = 0.15f, shim = 2.00f)

        repository.setEngineData(cylinders = 2, intakeValves = 1, exhaustValves = 1)

        assertEquals(4, repository.measurements.value.size)
        assertEquals(0f, repository.measurements.value.first().clearance, DELTA)
    }

    @Test
    fun `updating a measurement touches only the target valve`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)

        repository.updateMeasuredValue(valveNumber = 2, clearance = 0.25f, shim = 2.10f)

        val measurements = repository.measurements.value
        assertEquals(0f, measurements.first { it.valveNumber == 1 }.clearance, DELTA)
        assertEquals(0.25f, measurements.first { it.valveNumber == 2 }.clearance, DELTA)
        assertEquals(2.10f, measurements.first { it.valveNumber == 2 }.shim.size, DELTA)
    }

    @Test
    fun `new session takes engine data and limits from the vehicle`() {
        repository.setEngineData(cylinders = 1, intakeValves = 1, exhaustValves = 1)
        repository.updateMeasuredValue(valveNumber = 1, clearance = 0.15f, shim = 2.00f)

        repository.startSessionFor(
            Vehicle(
                brand = "Honda",
                model = "XL1000V Varadero",
                year = 2008,
                engine = Engine(listOf(Cylinder(2, 1), Cylinder(2, 1))),
                specification = ValveSpecification(0.15f, 0.20f, 0.20f, 0.25f),
            ),
        )

        // 2 цилиндра × (2 впускных + 1 выпускной) — замеры прежней сессии сброшены.
        assertEquals(6, repository.measurements.value.size)
        assertEquals(0f, repository.measurements.value.first().clearance, DELTA)
        assertEquals(2, repository.cylinders.value)
        assertEquals(0.15f, repository.specification.value.intakeMin, DELTA)
        assertEquals(0.25f, repository.specification.value.exhaustMax, DELTA)
    }

    @Test
    fun `reset clears the whole session`() {
        repository.setEngineData(cylinders = 2, intakeValves = 2, exhaustValves = 2)
        repository.setClearanceLimit(0.10f, 0.20f, 0.20f, 0.30f)

        repository.reset()

        assertEquals(emptyList<Any>(), repository.measurements.value)
        assertEquals(1, repository.cylinders.value)
        assertEquals(0f, repository.specification.value.intakeMin, DELTA)
    }

    private companion object {
        const val DELTA = 0.0001f
    }
}
