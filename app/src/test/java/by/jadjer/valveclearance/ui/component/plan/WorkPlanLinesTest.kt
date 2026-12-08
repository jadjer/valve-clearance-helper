package by.jadjer.valveclearance.ui.component.plan

import by.jadjer.shimcalculator.WorkStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Правила плана работ: разбиение шагов по этапам и список покупок.
 *
 * Раньше эти правила жили внутри `@Composable`-функции и проверялись только глазами
 * на устройстве. Ошибка в них — не косметика: неверный список покупок отправляет
 * механика в магазин за шайбой, которой не бывает, а неверный порядок этапов ломает
 * саму работу (шайбу нельзя переставить, пока она не снята).
 */
class WorkPlanLinesTest {

    @Test
    fun `purchase list keeps only available new shims`() {
        val steps = listOf(
            WorkStep.InstallNew(valveNumber = 1, shimSize = 2.450f, newClearance = 0.15f),
            WorkStep.InstallNew(
                valveNumber = 2,
                shimSize = 2.525f,
                newClearance = 0.15f,
                isAvailable = false,
            ),
        )

        assertEquals(listOf(2.450f), purchaseShimSizes(steps))
    }

    @Test
    fun `purchase list drops duplicates and sorts sizes`() {
        val steps = listOf(
            WorkStep.InstallNew(valveNumber = 1, shimSize = 2.550f, newClearance = 0.15f),
            WorkStep.InstallNew(valveNumber = 2, shimSize = 2.450f, newClearance = 0.15f),
            WorkStep.InstallNew(valveNumber = 3, shimSize = 2.550f, newClearance = 0.20f),
            WorkStep.InstallNew(valveNumber = 4, shimSize = 2.500f, newClearance = 0.15f),
        )

        assertEquals(listOf(2.450f, 2.500f, 2.550f), purchaseShimSizes(steps))
    }

    @Test
    fun `moved and kept steps do not add anything to buy`() {
        val steps = listOf(
            WorkStep.Remove(valveNumber = 2, shimSize = 2.400f, targetValveNumber = 1),
            WorkStep.InstallMoved(
                valveNumber = 1,
                shimSize = 2.400f,
                sourceValveNumber = 2,
                newClearance = 0.15f,
            ),
            WorkStep.Keep(valveNumber = 3, shimSize = 2.300f, clearance = 0.25f),
        )

        assertTrue(purchaseShimSizes(steps).isEmpty())
    }

    @Test
    fun `empty plan buys nothing`() {
        assertTrue(purchaseShimSizes(emptyList()).isEmpty())
    }

    @Test
    fun `steps are split by stage and order is preserved`() {
        val steps = mixedSteps()

        assertEquals(
            listOf(3, 4),
            steps.removals().map { it.valveNumber },
        )
        assertEquals(
            listOf(4, 1, 5),
            steps.installations().map { it.valveNumber },
        )
        assertEquals(
            listOf(2),
            steps.kept().map { it.valveNumber },
        )
    }

    @Test
    fun `stages do not lose steps with mixed input`() {
        val steps = mixedSteps()

        assertEquals(
            steps.size,
            steps.removals().size + steps.installations().size + steps.kept().size,
        )
    }

    /** План вперемешку: шаги разных типов вперемешку, как их и подаёт вызывающий код. */
    private fun mixedSteps(): List<WorkStep> = listOf(
        WorkStep.Remove(valveNumber = 3, shimSize = 2.150f),
        WorkStep.Keep(valveNumber = 2, shimSize = 2.300f, clearance = 0.25f),
        WorkStep.InstallMoved(
            valveNumber = 4,
            shimSize = 2.150f,
            sourceValveNumber = 3,
            newClearance = 0.15f,
        ),
        WorkStep.Remove(valveNumber = 4, shimSize = 2.400f, targetValveNumber = 5),
        WorkStep.InstallNew(valveNumber = 1, shimSize = 2.525f, newClearance = 0.15f),
        WorkStep.InstallNew(valveNumber = 5, shimSize = 2.400f, newClearance = 0.20f),
    )
}
