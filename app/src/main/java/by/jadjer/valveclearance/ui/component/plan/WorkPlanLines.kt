package by.jadjer.valveclearance.ui.component.plan

import by.jadjer.shimcalculator.WorkStep

/**
 * Список покупок по плану работ: размеры новых шайб, которые нужно взять со склада.
 *
 * В список попадают только шаги [WorkStep.InstallNew] с `isAvailable == true`: шайба
 * размера, которого нет в ассортименте, физически не существует, и покупка такого
 * размера отправила бы механика за деталью, которой не бывает. Размеры
 * перекладываемые ([WorkStep.InstallMoved]) уже лежат в лотке после снятия, поэтому
 * тоже не покупаются, а [WorkStep.Keep] вообще не трогает клапан.
 *
 * Дубли убираются, а размеры сортируются: список покупок читают как перечень позиций,
 * и «2,525, 2,525, 2,45» — это один заказ, а не два.
 */
internal fun purchaseShimSizes(steps: List<WorkStep>): List<Float> = steps
    .filterIsInstance<WorkStep.InstallNew>()
    .filter { it.isAvailable }
    .map { it.shimSize }
    .distinct()
    .sorted()

/**
 * Шаги снятия в порядке плана.
 *
 * Снятия всегда идут раньше установок — это не оформление, а порядок работы:
 * переставить шайбу между клапанами можно, только когда обе шайбы уже сняты
 * и подписаны в лотке. Поэтому фильтр снятий отдельный от фильтра установок,
 * и объединить их в один проход нельзя.
 */
internal fun List<WorkStep>.removals(): List<WorkStep.Remove> =
    filterIsInstance<WorkStep.Remove>()

/**
 * Шаги установки — и переставленные, и новые, в порядке плана.
 *
 * Перестановка и замена разделены в [WorkStep] только потому, что по-разному
 * печатаются; для порядка работ это одна операция «поставить шайбу», и нумерация
 * списка должна быть сквозной. Поэтому оба типа в одном фильтре.
 */
internal fun List<WorkStep>.installations(): List<WorkStep> =
    filter { it is WorkStep.InstallMoved || it is WorkStep.InstallNew }

/**
 * Клапаны, которые остаются нетронутыми.
 *
 * Показываются отдельной секцией: по ним видно, что зазор уже в допуске и шайбу
 * менять не нужно, а не просто «клапан пропал из плана».
 */
internal fun List<WorkStep>.kept(): List<WorkStep.Keep> =
    filterIsInstance<WorkStep.Keep>()
