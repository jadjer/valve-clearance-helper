package by.jadjer.valveclearance.ui.component.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.shimcalculator.WorkStep
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.ui.common.SectionLabel
import by.jadjer.valveclearance.ui.common.millimetersText
import by.jadjer.valveclearance.ui.theme.ValveClearanceTheme

/**
 * Пошаговый порядок работ: подготовка, снятие шайб, установка шайб, сборка и проверка.
 *
 * Список нумеруется сквозняком — по нему работают сверху вниз, не возвращаясь назад.
 * Снятия всегда идут раньше установок: переставить шайбу между клапанами можно,
 * только когда обе шайбы уже сняты и подписаны.
 *
 * Состав строк считают чистые функции из WorkPlanLines.kt, здесь только раскладка
 * и подстановка готовых текстов — так правила плана можно проверить тестом.
 *
 * @param steps план из [by.jadjer.shimcalculator.WorkPlanBuilder].
 */
@Composable
fun WorkPlanSection(steps: List<WorkStep>, modifier: Modifier = Modifier) {
    val lines = planLines(steps)

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.work_plan_title),
                style = MaterialTheme.typography.titleMedium,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            var number = 0
            lines.forEach { line ->
                when (line) {
                    is PlanLine.Header -> SectionLabel(line.text)
                    is PlanLine.Step -> {
                        number += 1
                        StepLine(number = number, text = line.text)
                    }
                }
            }
        }
    }
}

/** Заголовок этапа или сам шаг работ — нумеруются только шаги. */
private sealed interface PlanLine {
    data class Header(val text: String) : PlanLine
    data class Step(val text: String) : PlanLine
}

/**
 * Собирает строки плана: заголовки этапов и шаги, которые нумеруются сквозняком.
 *
 * Функция остаётся `@Composable` только из-за [stringResource]; сами правила —
 * фильтрация по типам шагов и список покупок — вынесены в чистые функции
 * из WorkPlanLines.kt и проверяются тестом без устройства.
 */
@Composable
private fun planLines(steps: List<WorkStep>): List<PlanLine> {
    val removals = steps.removals()
    val installs = steps.installations()
    val kept = steps.kept()
    val newShims = purchaseShimSizes(steps)

    return buildList {
        add(PlanLine.Header(stringResource(R.string.work_plan_preparation)))
        add(PlanLine.Step(stringResource(R.string.work_step_cold_engine)))
        add(PlanLine.Step(stringResource(R.string.work_step_battery)))
        add(PlanLine.Step(stringResource(R.string.work_step_cover)))
        add(PlanLine.Step(stringResource(R.string.work_step_timing)))
        add(PlanLine.Step(stringResource(R.string.work_step_tray)))
        if (newShims.isNotEmpty()) {
            val sizes = newShims.map { size -> millimetersText(size) }.joinToString(separator = ", ")
            add(PlanLine.Step(stringResource(R.string.work_step_buy, sizes)))
        }

        if (removals.isNotEmpty()) {
            add(PlanLine.Header(stringResource(R.string.work_plan_removal)))
            removals.forEach { add(PlanLine.Step(removeText(it))) }
        }

        if (installs.isNotEmpty()) {
            add(PlanLine.Header(stringResource(R.string.work_plan_installation)))
            installs.forEach { add(PlanLine.Step(installText(it))) }
        }

        if (kept.isNotEmpty()) {
            add(PlanLine.Header(stringResource(R.string.work_plan_kept)))
            kept.forEach { add(PlanLine.Step(installText(it))) }
        }

        add(PlanLine.Header(stringResource(R.string.work_plan_finishing)))
        add(PlanLine.Step(stringResource(R.string.work_step_cam)))
        add(PlanLine.Step(stringResource(R.string.work_step_rotate)))
        add(PlanLine.Step(stringResource(R.string.work_step_finish)))
    }
}

@Composable
private fun StepLine(number: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.step_number, number),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.widthIn(min = 20.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview
@Composable
private fun WorkPlanSectionPreview() {
    ValveClearanceTheme(dynamicColor = false) {
        WorkPlanSection(
            steps = listOf(
                WorkStep.Remove(valveNumber = 2, shimSize = 2.400f, targetValveNumber = 1),
                WorkStep.Remove(valveNumber = 3, shimSize = 2.150f),
                WorkStep.InstallMoved(
                    valveNumber = 1,
                    shimSize = 2.400f,
                    sourceValveNumber = 2,
                    newClearance = 0.15f,
                ),
                WorkStep.InstallNew(valveNumber = 3, shimSize = 2.525f, newClearance = 0.15f),
                WorkStep.Keep(valveNumber = 4, shimSize = 2.300f, clearance = 0.25f),
            ),
            modifier = Modifier.padding(16.dp),
        )
    }
}
