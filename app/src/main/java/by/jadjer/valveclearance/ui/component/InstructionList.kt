package by.jadjer.valveclearance.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.shimcalculator.WorkStep
import by.jadjer.shimcalculator.models.ActionType
import by.jadjer.shimcalculator.models.Instruction
import by.jadjer.shimcalculator.models.Shim
import by.jadjer.shimcalculator.models.ValveForAdjustment
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.ui.component.plan.WorkPlanSection
import by.jadjer.valveclearance.ui.theme.ValveClearanceTheme

/**
 * Экран результатов: сначала пошаговый порядок работ, ниже — карточки по клапанам.
 *
 * Механик работает сверху вниз: [WorkPlanSection] отвечает на вопрос «что делать»,
 * карточки — «почему именно так» (замер, цель, откуда шайба).
 *
 * @param workPlan план из [by.jadjer.shimcalculator.WorkPlanBuilder];
 * пустой список скрывает блок и оставляет только карточки клапанов.
 */
@Composable
fun InstructionList(
    instructions: List<Instruction>,
    modifier: Modifier = Modifier,
    workPlan: List<WorkStep> = emptyList(),
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (workPlan.isNotEmpty()) {
            item(key = "work_plan") {
                WorkPlanSection(steps = workPlan)
            }
            item(key = "valve_details_title") {
                Text(
                    text = stringResource(R.string.work_plan_valve_details),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }

        items(items = instructions, key = { it.valve.measurement.valveNumber }) { instruction ->
            InstructionItem(instruction = instruction)
        }
    }
}

@Preview
@Composable
private fun InstructionListPreview() {
    ValveClearanceTheme(dynamicColor = false) {
        val mockInstructions = List(3) {
            Instruction(
                valve = ValveForAdjustment(
                    measurement = ValveMeasurement(
                        it + 1,
                        ValveType.INTAKE,
                        0.15f,
                        Shim(it + 1, 2.50f),
                    ),
                    specification = ValveSpecification(0.10f, 0.20f, 0.20f, 0.30f),
                    targetClearance = 0.15f,
                ),
                action = ActionType.KEEP,
                newShim = Shim(it + 1, 2.50f),
                newClearance = 0.15f,
            )
        }
        InstructionList(
            instructions = mockInstructions,
            workPlan = listOf(
                WorkStep.Remove(valveNumber = 2, shimSize = 2.400f, targetValveNumber = 1),
                WorkStep.InstallMoved(
                    valveNumber = 1,
                    shimSize = 2.400f,
                    sourceValveNumber = 2,
                    newClearance = 0.15f,
                ),
                WorkStep.InstallNew(valveNumber = 2, shimSize = 2.525f, newClearance = 0.15f),
                WorkStep.Keep(valveNumber = 3, shimSize = 2.500f, clearance = 0.15f),
            ),
        )
    }
}