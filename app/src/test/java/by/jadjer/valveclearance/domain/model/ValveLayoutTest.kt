package by.jadjer.valveclearance.domain.model

import by.jadjer.shimcalculator.models.ValveType
import org.junit.Assert.assertEquals
import org.junit.Test

class ValveLayoutTest {

    @Test
    fun `layout maps valves of a single cylinder`() {
        val layout = buildValveLayout(cylinders = 1, intakePerCylinder = 2, exhaustPerCylinder = 2)

        assertEquals(4, layout.size)
        assertEquals(
            listOf(ValveType.INTAKE, ValveType.INTAKE, ValveType.EXHAUST, ValveType.EXHAUST),
            layout.map { it.valveType },
        )
        assertEquals(listOf(1, 2, 3, 4), layout.map { it.valveNumber })
        assertEquals(listOf(1, 1, 1, 1), layout.map { it.cylinderNumber })
        assertEquals(listOf(0, 1, 0, 1), layout.map { it.indexInCylinder })
    }

    @Test
    fun `layout distributes valves between cylinders intake first`() {
        val layout = buildValveLayout(cylinders = 2, intakePerCylinder = 1, exhaustPerCylinder = 1)

        assertEquals(
            listOf(
                ValveSlot(1, ValveType.INTAKE, cylinderNumber = 1, indexInCylinder = 0),
                ValveSlot(2, ValveType.INTAKE, cylinderNumber = 2, indexInCylinder = 0),
                ValveSlot(3, ValveType.EXHAUST, cylinderNumber = 1, indexInCylinder = 0),
                ValveSlot(4, ValveType.EXHAUST, cylinderNumber = 2, indexInCylinder = 0),
            ),
            layout,
        )
    }

    @Test
    fun `layout keeps valve numbers sequential for a 4 cylinder engine`() {
        val layout = buildValveLayout(cylinders = 4, intakePerCylinder = 2, exhaustPerCylinder = 2)

        assertEquals(16, layout.size)
        assertEquals((1..16).toList(), layout.map { it.valveNumber })
        assertEquals(
            listOf(1, 1, 2, 2, 3, 3, 4, 4, 1, 1, 2, 2, 3, 3, 4, 4),
            layout.map { it.cylinderNumber },
        )
    }

    @Test
    fun `layout is empty without cylinders`() {
        assertEquals(emptyList<ValveSlot>(), buildValveLayout(0, 2, 2))
    }
}
