package by.jadjer.shimcalculator

import by.jadjer.shimcalculator.exceptions.ClearanceError
import by.jadjer.shimcalculator.exceptions.ClearanceException
import by.jadjer.shimcalculator.models.ActionType
import by.jadjer.shimcalculator.models.Instruction
import by.jadjer.shimcalculator.models.Shim
import by.jadjer.shimcalculator.models.ValveForAdjustment
import by.jadjer.shimcalculator.models.ValveSpecification
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Подбирает, какую шайбу поставить на каждый клапан.
 *
 * Алгоритм двухпроходный и детерминированный:
 *
 * 1. Сначала все клапаны, чей зазор уже в допуске, получают [ActionType.KEEP].
 *    Их шайбы сразу резервируются и **не могут быть сняты** другими клапанами —
 *    иначе «перестановка» ломала бы уже отрегулированный клапан.
 * 2. Оставшиеся (вне допуска) клапаны по порядку пытаются взять подходящую шайбу
 *    из свободного пула ([ActionType.MOVE], ближайшая к целевому размеру),
 *    а если такой нет — получают новую шайбу идеального размера ([ActionType.REPLACE]).
 *    Ассортимент проверяется только на этом шаге: перестановка существующей шайбы
 *    допустима, даже если идеальный размер за пределы ассортимента выходит.
 *
 * Гарантия результата: зазор каждого клапана попадает в сервисный допуск.
 */
class ShimOptimizer {

    fun adjustValves(valves: List<ValveForAdjustment>): List<Instruction> {
        requireUniqueValveNumbers(valves)

        // Номер клапана → его шайба. Порядок вставки сохраняется, поэтому результат воспроизводим.
        val freeShims = valves
            .associateTo(LinkedHashMap()) { it.measurement.valveNumber to it.measurement.shim }

        // Проход 1: клапаны в допуске остаются как есть.
        val kept = valves.filter { isWithinTolerance(it) }
        kept.forEach { freeShims.remove(it.measurement.valveNumber) }

        // Проход 2: остальные клапаны регулируются.
        val adjusted = valves
            .filterNot { isWithinTolerance(it) }
            .map { valve -> adjustValve(valve, freeShims) }

        // Возвращаем инструкции в порядке клапанов, как их вводил пользователь.
        val byNumber: Map<Int, Instruction> = buildMap {
            kept.forEach { valve -> put(valve.measurement.valveNumber, keepInstruction(valve)) }
            adjusted.forEach { instruction -> put(instruction.valve.measurement.valveNumber, instruction) }
        }

        return valves
            .map { valve -> byNumber.getValue(valve.measurement.valveNumber) }
            .also { ensureAllWithinTolerance(it) }
    }

    private fun isWithinTolerance(valve: ValveForAdjustment): Boolean =
        valve.isWithinTolerance(valve.measurement.clearance)

    private fun keepInstruction(valve: ValveForAdjustment): Instruction {
        val measurement = valve.measurement
        return Instruction(
            valve = valve,
            action = ActionType.KEEP,
            newShim = measurement.shim,
            newClearance = measurement.clearance,
        )
    }

    /**
     * Регулирует один клапан: переставляет чужую шайбу или ставит новую.
     *
     * @param freeShims пул доступных шайб; выбранная шайба из него удаляется.
     */
    private fun adjustValve(
        valve: ValveForAdjustment,
        freeShims: MutableMap<Int, Shim>,
    ): Instruction {
        val measurement = valve.measurement
        val targetShimSize = valve.getTargetShimSize().roundToShimStep()

        // Своя шайба клапана тоже лежит в пуле, но она не меняет зазор,
        // поэтому проверка «попали в допуск» отсеивает её автоматически.
        //
        // Перестановка ищется раньше проверки ассортимента: идеальный размер
        // может выходить за пределы заказываемых, но свободная шайба из пула
        // способна дать зазор в допуске — терять такое решение нельзя.
        val bestMove = freeShims
            .filterValues { shim ->
                valve.isWithinTolerance(
                    calculateNewClearance(measurement.clearance, measurement.shim.size, shim.size),
                )
            }
            .minByOrNull { entry -> abs(entry.value.size - targetShimSize) }

        if (bestMove != null) {
            freeShims.remove(bestMove.key)
            return Instruction(
                valve = valve,
                action = ActionType.MOVE,
                newShim = Shim(valveNumber = measurement.valveNumber, size = bestMove.value.size),
                newClearance = calculateNewClearance(
                    measurement.clearance,
                    measurement.shim.size,
                    bestMove.value.size,
                ),
                sourceValveNumber = bestMove.key,
            )
        }

        // Подходящей шайбы нет — ставим новую. Старая остаётся в пуле как запасная.
        //
        // Расчётный размер может не существовать: тогда замер на этом клапане,
        // скорее всего, ошибочен. Но из-за одного сомнительного клапана нельзя
        // терять инструкции по остальным — отдаём ближайший размер и помечаем его.
        return Instruction(
            valve = valve,
            action = ActionType.REPLACE,
            newShim = Shim(valveNumber = measurement.valveNumber, size = targetShimSize),
            newClearance = calculateNewClearance(
                measurement.clearance,
                measurement.shim.size,
                targetShimSize,
            ),
            isShimAvailable = targetShimSize in valve.specification.shimRange,
        )
    }

    private fun requireUniqueValveNumbers(valves: List<ValveForAdjustment>) {
        val numbers = valves.map { it.measurement.valveNumber }
        if (numbers.size != numbers.toSet().size) {
            throw ClearanceException(ClearanceError.DUPLICATE_VALVE_NUMBERS)
        }
    }

    private fun ensureAllWithinTolerance(instructions: List<Instruction>) {
        // Инструкции с несуществующим размером шайбы не проверяются: такой шайбы
        // нет, и зазор для неё — справочная величина, а не обещание.
        instructions.firstOrNull {
            it.isShimAvailable && !it.valve.isWithinTolerance(it.newClearance)
        }?.let { broken ->
            throw IllegalStateException(
                "Adjustment for valve ${broken.valve.measurement.valveNumber} is out of tolerance: " +
                    "${broken.newClearance}",
            )
        }
    }

    /** Округляет размер шайбы до шага ассортимента. */
    private fun Float.roundToShimStep(): Float {
        val steps = (this / ValveSpecification.SHIM_STEP).roundToInt()
        return steps * ValveSpecification.SHIM_STEP
    }

    private fun calculateNewClearance(
        currentClearance: Float,
        currentShimSize: Float,
        newShimSize: Float,
    ): Float = currentClearance + (currentShimSize - newShimSize)
}
