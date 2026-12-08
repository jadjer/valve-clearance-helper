package by.jadjer.shimcalculator

import by.jadjer.shimcalculator.models.ActionType
import by.jadjer.shimcalculator.models.Instruction

/**
 * Шаг работ в мастерской: что снять и что поставить.
 *
 * [Instruction] отвечает на вопрос «какая шайба нужна клапану», а [WorkStep] — «что
 * делать руками». Порядок шагов повторяет реальную работу: сначала снимаются все шайбы
 * (они попадают в промаркированный лоток), и только потом ставятся нужные — иначе
 * переставить шайбу между клапанами не получится.
 */
sealed interface WorkStep {

    /** Номер клапана, на котором выполняется шаг. */
    val valveNumber: Int

    /**
     * Снять шайбу с клапана.
     *
     * @property shimSize снятая толщина, мм.
     * @property targetValveNumber клапан, на который пойдёт эта шайба; `null` — остаётся запасной.
     */
    data class Remove(
        override val valveNumber: Int,
        val shimSize: Float,
        val targetValveNumber: Int? = null,
    ) : WorkStep

    /**
     * Поставить шайбу, снятую с другого клапана.
     *
     * @property newClearance зазор, который получится после установки, мм.
     */
    data class InstallMoved(
        override val valveNumber: Int,
        val shimSize: Float,
        val sourceValveNumber: Int,
        val newClearance: Float,
    ) : WorkStep

    /**
     * Поставить новую шайбу из набора.
     *
     * @property newClearance зазор, который получится после установки, мм.
     * @property isAvailable есть ли такой размер в ассортименте; `false` — замер под сомнением.
     */
    data class InstallNew(
        override val valveNumber: Int,
        val shimSize: Float,
        val newClearance: Float,
        val isAvailable: Boolean = true,
    ) : WorkStep

    /**
     * Клапан не трогаем: зазор уже в допуске.
     *
     * @property clearance измеренный зазор, мм.
     */
    data class Keep(
        override val valveNumber: Int,
        val shimSize: Float,
        val clearance: Float,
    ) : WorkStep
}

/**
 * Строит пошаговый план работ из рассчитанных инструкций.
 *
 * Шаги снятия идут первыми и упорядочены по номеру клапана, шаги установки — в порядке
 * ввода клапанов (как в [Instruction]). Размеры новых шайб попадают в план только там,
 * где они действительно нужны, поэтому по плану же удобно составить список покупок.
 */
class WorkPlanBuilder {

    fun build(instructions: List<Instruction>): List<WorkStep> {
        // Донор отдаёт шайбу ровно одному клапану, поэтому карта «кто → кому» однозначна.
        val targetByDonor: Map<Int, Int> = instructions
            .mapNotNull { instruction ->
                instruction.sourceValveNumber?.let { donor ->
                    donor to instruction.valve.measurement.valveNumber
                }
            }
            .toMap()

        val removals = instructions
            .filter { it.action != ActionType.KEEP }
            .sortedBy { it.valve.measurement.valveNumber }
            .map { instruction ->
                val measurement = instruction.valve.measurement
                WorkStep.Remove(
                    valveNumber = measurement.valveNumber,
                    shimSize = measurement.shim.size,
                    targetValveNumber = targetByDonor[measurement.valveNumber],
                )
            }

        val installations = instructions.map { instruction ->
            val measurement = instruction.valve.measurement
            when (instruction.action) {
                ActionType.KEEP -> WorkStep.Keep(
                    valveNumber = measurement.valveNumber,
                    shimSize = instruction.newShim.size,
                    clearance = instruction.newClearance,
                )

                ActionType.MOVE -> WorkStep.InstallMoved(
                    valveNumber = measurement.valveNumber,
                    shimSize = instruction.newShim.size,
                    sourceValveNumber = instruction.sourceValveNumber ?: measurement.valveNumber,
                    newClearance = instruction.newClearance,
                )

                ActionType.REPLACE -> WorkStep.InstallNew(
                    valveNumber = measurement.valveNumber,
                    shimSize = instruction.newShim.size,
                    newClearance = instruction.newClearance,
                    isAvailable = instruction.isShimAvailable,
                )
            }
        }

        return removals + installations
    }
}