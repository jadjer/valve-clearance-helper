package by.jadjer.valveclearance.ui.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.domain.model.ClearanceStatus
import by.jadjer.valveclearance.domain.model.ValveSlot
import by.jadjer.valveclearance.domain.model.statusIn
import by.jadjer.valveclearance.domain.model.toleranceFor
import by.jadjer.valveclearance.domain.repository.MeasurementStage
import by.jadjer.valveclearance.ui.viewmodel.isFilled

/**
 * Клапан, выбранный на схеме, вместе с цилиндром, на котором он находится.
 *
 * Два числа описывают одну позицию, поэтому и лежат вместе: выбор клапана задаёт
 * оба поля, а чип цилиндра меняет только [cylinderNumber] — клапан при этом
 * остаётся прежним. Пара в [MeasurementsScreen] хранится как одно состояние,
 * иначе они могли разъехаться.
 *
 * @property valveNumber сквозной номер выбранного клапана; `0` — клапанов нет.
 * @property cylinderNumber номер цилиндра, который показывает схема.
 */
internal data class SelectedValve(
    val valveNumber: Int,
    val cylinderNumber: Int,
)

/**
 * Чем один этап замера отличается от другого — в терминах экрана.
 *
 * Этап задаёт сразу шесть вещей: заголовок, подпись главной кнопки, что именно
 * правит панель ввода, как оценивается замер, есть ли шкала допуска и нужна ли
 * справочная строка про зазор. Пока эти проверки стояли в теле экрана по
 * отдельности, добавить третий этап можно было только правкой всех шести мест
 * и легко было забыть одно. Теперь экран не сравнивает [MeasurementStage]
 * с константой ни разу: он спрашивает объект, а все решения об этапе собраны
 * здесь.
 *
 * @param stage этап, для которого считаются признаки.
 */
internal class StageUi(private val stage: MeasurementStage) {

    /** Заголовок верхней панели: замеры зазоров или замеры шайб. */
    val titleRes: Int = if (stage == MeasurementStage.CLEARANCES) {
        R.string.stage_clearances_title
    } else {
        R.string.stage_shims_title
    }

    /**
     * Подпись главной кнопки, когда экран ведёт историю.
     *
     * На этапе зазоров кнопка ведёт к вводу шайб («Регулировать»), на этапе
     * шайб — к расчёту плана работ.
     */
    val actionRes: Int = if (stage == MeasurementStage.CLEARANCES) {
        R.string.action_adjust
    } else {
        R.string.calculate
    }

    /**
     * Подпись главной кнопки без истории.
     *
     * Черновик сохранять некуда, этапы идут подряд, поэтому первый этап просто
     * зовёт дальше («Далее»), а не предлагает регулировку.
     */
    val directActionRes: Int = if (stage == MeasurementStage.CLEARANCES) {
        R.string.next
    } else {
        R.string.calculate
    }

    /**
     * Правит ли панель ввода сам зазор; иначе она правит толщину шайбы.
     *
     * На этапе шайб зазор только справочный: подсвечивать поле шайбы по чужому
     * допуску нельзя, поэтому ни статуса, ни шкалы у него нет.
     */
    val editsClearance: Boolean = stage == MeasurementStage.CLEARANCES

    /** Показывать ли зазор справочной строкой — так он есть под рукой на этапе шайб. */
    val showsClearanceReference: Boolean = stage == MeasurementStage.SHIMS

    /** Введён ли замер этого этапа: на первом нужен зазор щупом, на втором — шайба. */
    fun isFilled(measurement: ValveMeasurement): Boolean = stage.isFilled(measurement)

    /** Значение для панели ввода: зазор на первом этапе, толщина шайбы на втором. */
    fun valueOf(measurement: ValveMeasurement): Float =
        if (editsClearance) measurement.clearance else measurement.shim.size

    /**
     * Оценка замера относительно сервисного допуска.
     *
     * На этапе шайб оценивать нечего — там правится толщина, а не зазор, поэтому
     * замер считается неизмеренным и подсветки нет.
     */
    fun statusOf(
        measurement: ValveMeasurement,
        specification: ValveSpecification,
    ): ClearanceStatus = if (editsClearance) {
        measurement.statusIn(specification)
    } else {
        ClearanceStatus.NOT_MEASURED
    }

    /**
     * Заводской диапазон для шкалы допуска.
     *
     * `null` — шкалы нет: на этапе шайб она показывала бы чужой допуск.
     */
    fun toleranceOf(
        slot: ValveSlot,
        specification: ValveSpecification,
    ): ClosedFloatingPointRange<Float>? = if (editsClearance) {
        specification.toleranceFor(slot.valveType)
    } else {
        null
    }

    /**
     * Справочная строка под значением.
     *
     * Возвращает `null`, если на этом этапе справочной строки нет. Если зазор
     * ещё не измерен, вместо числа показывается пояснение — пустая строка
     * выглядела бы как сломанный экран.
     */
    @Composable
    fun referenceText(measurement: ValveMeasurement): String? = when {
        !showsClearanceReference -> null
        measurement.clearance > 0f -> stringResource(
            R.string.measured_clearance_value,
            measurement.clearance,
        )

        else -> stringResource(R.string.clearance_not_measured)
    }
}
