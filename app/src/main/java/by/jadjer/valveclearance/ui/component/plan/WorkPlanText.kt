package by.jadjer.valveclearance.ui.component.plan

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import by.jadjer.shimcalculator.WorkStep
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.ui.common.millimetersText

/**
 * Строка шага снятия: с какого клапана снять шайбу и куда её отложить.
 *
 * Шайба без адресата ([WorkStep.Remove.targetValveNumber] == `null`) уходит в запас,
 * и подпись меняется — механик должен знать, что деталь не ждут на другом клапане.
 *
 * @param step шаг снятия из плана работ.
 */
@Composable
internal fun removeText(step: WorkStep.Remove): String {
    val size = millimetersText(step.shimSize)
    val target = step.targetValveNumber
    return if (target == null) {
        stringResource(R.string.work_step_remove_spare, step.valveNumber, size)
    } else {
        stringResource(R.string.work_step_remove_for, step.valveNumber, size, target)
    }
}

/**
 * Строка шага установки: откуда шайба, какая толщина и какой зазор получится.
 *
 * Недоступный размер ([WorkStep.InstallNew.isAvailable] == `false`) печатается
 * с подсказкой о границах ассортимента: такого размера не купить, поэтому план
 * честно отсылает к ближайшему доступному диапазону вместо несуществующей детали.
 *
 * @param step шаг установки, перестановки или «не трогаем».
 */
@Composable
internal fun installText(step: WorkStep): String = when (step) {
    is WorkStep.InstallMoved -> stringResource(
        R.string.work_step_install_moved,
        step.valveNumber,
        millimetersText(step.shimSize),
        step.sourceValveNumber,
        step.newClearance,
    )

    is WorkStep.InstallNew -> if (step.isAvailable) {
        stringResource(
            R.string.work_step_install_new,
            step.valveNumber,
            millimetersText(step.shimSize),
            step.newClearance,
        )
    } else {
        stringResource(
            R.string.work_step_install_unavailable,
            step.valveNumber,
            millimetersText(step.shimSize),
            millimetersText(ValveSpecification.DEFAULT_SHIM_MIN),
            millimetersText(ValveSpecification.DEFAULT_SHIM_MAX),
        )
    }

    is WorkStep.Keep -> stringResource(
        R.string.work_step_keep,
        step.valveNumber,
        millimetersText(step.shimSize),
        step.clearance,
    )

    is WorkStep.Remove -> stringResource(
        R.string.work_step_remove_spare,
        step.valveNumber,
        millimetersText(step.shimSize),
    )
}
