package by.jadjer.shimcalculator.models

/**
 * Готовая инструкция по одному клапану.
 *
 * @property valve клапан и его допуски, для которого построена инструкция.
 * @property action что делать с шайбой.
 * @property newShim шайба, которая должна стоять на клапане после регулировки.
 * @property newClearance зазор, который получится после регулировки.
 * @property sourceValveNumber номер клапана, с которого нужно снять шайбу.
 * Заполнен только для [ActionType.MOVE]: без него механик не знает, откуда брать деталь.
 * @property isShimAvailable существует ли такой размер шайбы в ассортименте.
 * `false` означает, что размер `newShim` не заказывается, а замер, скорее всего,
 * ошибочен: расчёт отдаёт ближайший расчётный размер и предупреждает об этом.
 */
data class Instruction(
    val valve: ValveForAdjustment,
    val action: ActionType,
    val newShim: Shim,
    val newClearance: Float,
    val sourceValveNumber: Int? = null,
    val isShimAvailable: Boolean = true,
)
