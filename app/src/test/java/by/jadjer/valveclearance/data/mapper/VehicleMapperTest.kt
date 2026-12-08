package by.jadjer.valveclearance.data.mapper

import by.jadjer.shimcalculator.models.Shim
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType
import by.jadjer.valveclearance.domain.model.Cylinder
import by.jadjer.valveclearance.domain.model.Engine
import by.jadjer.valveclearance.domain.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Test

class VehicleMapperTest {

    private val vehicle = Vehicle(
        id = 3L,
        brand = "Honda",
        model = "XL1000V",
        year = 2008,
        engine = Engine(listOf(Cylinder(2, 1), Cylinder(2, 1))),
        specification = ValveSpecification(0.10f, 0.20f, 0.20f, 0.30f),
        lastCheckTimestamp = 1234L,
    )

    @Test
    fun `vehicle survives a round trip through the entity`() {
        val restored = vehicle.toEntity().toDomainModel()

        assertEquals(vehicle.id, restored.id)
        assertEquals(vehicle.brand, restored.brand)
        assertEquals(vehicle.model, restored.model)
        assertEquals(vehicle.year, restored.year)
        assertEquals(2, restored.engine.cylinders.size)
        assertEquals(2, restored.engine.cylinders.first().intakePerCylinder)
        assertEquals(1, restored.engine.cylinders.first().exhaustPerCylinder)
        assertEquals(vehicle.lastCheckTimestamp, restored.lastCheckTimestamp)
        assertEquals(0.30f, restored.specification.exhaustMax, DELTA)
    }

    @Test
    fun `measurement survives a round trip through the entity`() {
        val measurement = ValveMeasurement(4, ValveType.EXHAUST, 0.27f, Shim(4, 2.025f))

        val restored = measurement.toEntity(sessionId = 11L).toDomainModel()

        assertEquals(4, restored.valveNumber)
        assertEquals(ValveType.EXHAUST, restored.valveType)
        assertEquals(0.27f, restored.clearance, DELTA)
        assertEquals(2.025f, restored.shim.size, DELTA)
    }

    private companion object {
        const val DELTA = 0.0001f
    }
}
