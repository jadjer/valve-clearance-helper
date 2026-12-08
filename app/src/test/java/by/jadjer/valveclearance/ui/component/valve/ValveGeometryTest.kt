package by.jadjer.valveclearance.ui.component.valve

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import by.jadjer.shimcalculator.models.ValveType
import by.jadjer.valveclearance.domain.model.buildValveLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Раскладка клапанов на схеме цилиндра.
 *
 * Геометрия вынесена из Composable отдельными функциями именно ради этого теста:
 * до сих пор её нельзя было проверить, не запуская устройство. Тест держит три
 * вещи, которые легко сломать при правке отрисовки: колонки впускных и выпускных,
 * попадание нажатия в клапан и пустые входные данные.
 */
class ValveGeometryTest {

    private val canvasSize = Size(400f, 200f)

    // Один цилиндр, два впускных и два выпускных клапана: номера 1, 2 — впускные,
    // 3, 4 — выпускные (порядок тот же, что даёт репозиторий).
    private val layout = buildValveLayout(cylinders = 1, intakePerCylinder = 2, exhaustPerCylinder = 2)

    @Test
    fun `intake valves stay in the left column`() {
        val intake = valveNodes(canvasSize, layout).filter { it.slot.valveType == ValveType.INTAKE }

        assertEquals(2, intake.size)
        intake.forEach { node ->
            assertTrue(
                "впускной клапан должен быть слева от центра",
                node.center.x < canvasSize.width / 2f,
            )
        }
        // Одна колонка — одна вертикаль: подписи со значениями выстраиваются ровно.
        assertEquals(intake[0].center.x, intake[1].center.x, 0f)
    }

    @Test
    fun `exhaust valves stay in the right column`() {
        val exhaust = valveNodes(canvasSize, layout).filter { it.slot.valveType == ValveType.EXHAUST }

        assertEquals(2, exhaust.size)
        exhaust.forEach { node ->
            assertTrue(
                "выпускной клапан должен быть справа от центра",
                node.center.x > canvasSize.width / 2f,
            )
        }
        assertEquals(exhaust[0].center.x, exhaust[1].center.x, 0f)
    }

    @Test
    fun `columns are mirrored around the center`() {
        val nodes = valveNodes(canvasSize, layout)
        val intakeX = nodes.first { it.slot.valveType == ValveType.INTAKE }.center.x
        val exhaustX = nodes.first { it.slot.valveType == ValveType.EXHAUST }.center.x
        val center = canvasSize.width / 2f

        // Симметрия важна: между колонками умещаются подписи со значениями замеров.
        assertEquals(center - intakeX, exhaustX - center, 0.001f)
    }

    @Test
    fun `valves stay inside the canvas vertically`() {
        valveNodes(canvasSize, layout).forEach { node ->
            assertTrue("клапан не должен вылезать за верх", node.center.y - node.radius >= 0f)
            assertTrue(
                "клапан не должен вылезать за низ",
                node.center.y + node.radius <= canvasSize.height,
            )
        }
    }

    @Test
    fun `nodeAt finds the valve under the pointer`() {
        val nodes = valveNodes(canvasSize, layout)
        val target = nodes.first { it.slot.valveNumber == 2 }

        assertEquals(target, nodes.nodeAt(target.center))
    }

    @Test
    fun `nodeAt prefers the nearest valve inside the touch radius`() {
        val nodes = valveNodes(canvasSize, layout)
        val first = nodes.first { it.slot.valveNumber == 1 }
        val second = nodes.first { it.slot.valveNumber == 2 }

        // Точка в 1,5 радиуса от первого клапана: она попадает в зону нажатия обоих,
        // и выбрать нужно ближний, иначе палец будет «перескакивать» через клапан.
        val position = first.center + Offset(0f, first.radius * 1.5f)

        assertEquals(first, nodes.nodeAt(position))
        assertEquals(second, nodes.nodeAt(second.center))
    }

    @Test
    fun `nodeAt returns null outside every valve`() {
        val nodes = valveNodes(canvasSize, layout)

        // Угол канваса и центр гильзы: между колонками клапанов нет.
        assertNull(nodes.nodeAt(Offset(4f, 4f)))
        assertNull(nodes.nodeAt(Offset(canvasSize.width / 2f, canvasSize.height / 2f)))
        assertNull(emptyList<ValveNode>().nodeAt(Offset(100f, 100f)))
    }

    @Test
    fun `no slots means no nodes`() {
        assertEquals(emptyList<ValveNode>(), valveNodes(canvasSize, emptyList()))
    }

    @Test
    fun `zero size means no nodes`() {
        // Канвас до первой раскладки приходит нулевым: делить на его размеры нельзя.
        assertEquals(emptyList<ValveNode>(), valveNodes(Size.Zero, layout))
        assertEquals(emptyList<ValveNode>(), valveNodes(Size(0f, canvasSize.height), layout))
        assertEquals(emptyList<ValveNode>(), valveNodes(Size(canvasSize.width, 0f), layout))
    }
}
