package by.jadjer.valveclearance.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.ui.common.millimetersText
import by.jadjer.valveclearance.ui.theme.ValveClearanceTheme
import by.jadjer.shimcalculator.models.ActionType
import by.jadjer.shimcalculator.models.Instruction
import by.jadjer.shimcalculator.models.Shim
import by.jadjer.shimcalculator.models.ValveForAdjustment
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType

/**
 * Карточка инструкции по одному клапану: что делать (оставить / переставить / заменить)
 * и какой размер шайбы нужен.
 *
 * Для [ActionType.MOVE] дополнительно показано, с какого клапана снимать шайбу —
 * без этого инструкция бесполезна механику.
 */
@Composable
fun InstructionItem(instruction: Instruction, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    // Пары container/onContainer гарантируют контраст текста на плашке.
    val badgeContainer = when (instruction.action) {
        ActionType.KEEP -> colors.tertiaryContainer
        ActionType.MOVE -> colors.secondaryContainer
        ActionType.REPLACE -> colors.errorContainer
    }
    val badgeContent = when (instruction.action) {
        ActionType.KEEP -> colors.onTertiaryContainer
        ActionType.MOVE -> colors.onSecondaryContainer
        ActionType.REPLACE -> colors.onErrorContainer
    }
    val accent = when (instruction.action) {
        ActionType.KEEP -> colors.tertiary
        ActionType.MOVE -> colors.secondary
        ActionType.REPLACE -> colors.error
    }
    val actionLabel = when (instruction.action) {
        ActionType.KEEP -> stringResource(R.string.action_keep)
        ActionType.MOVE -> stringResource(R.string.action_move)
        ActionType.REPLACE -> stringResource(R.string.action_replace)
    }
    val typeLabel = stringResource(
        if (instruction.valve.measurement.valveType == ValveType.INTAKE) {
            R.string.intake
        } else {
            R.string.exhaust
        },
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            R.string.valve_number,
                            instruction.valve.measurement.valveNumber,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                Surface(
                    color = badgeContainer,
                    contentColor = badgeContent,
                    shape = CircleShape,
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }

            HorizontalDivider(color = accent.copy(alpha = 0.3f))

            InstructionLine(
                label = stringResource(
                    R.string.current_clearance,
                    instruction.valve.measurement.clearance,
                ),
            )
            InstructionLine(
                label = stringResource(R.string.target_clearance, instruction.valve.targetClearance),
            )

            if (instruction.action != ActionType.KEEP) {
                instruction.sourceValveNumber?.let { source ->
                    InstructionLine(
                        label = stringResource(R.string.shim_source_valve, source),
                        emphasized = true,
                    )
                }
                InstructionLine(
                    label = stringResource(
                        R.string.new_shim_size,
                        millimetersText(instruction.newShim.size),
                    ),
                    emphasized = true,
                )

                // Размер за пределами ассортимента: инструкция остаётся, но замер надо перепроверить.
                if (!instruction.isShimAvailable) {
                    val specification = instruction.valve.specification
                    InstructionLine(
                        label = stringResource(
                            R.string.new_shim_unavailable,
                            millimetersText(instruction.newShim.size),
                            millimetersText(specification.shimMin),
                            millimetersText(specification.shimMax),
                        ),
                        valueColor = colors.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun InstructionLine(
    label: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    emphasized: Boolean = false,
) {
    Text(
        text = label,
        style = if (emphasized) {
            MaterialTheme.typography.titleSmall
        } else {
            MaterialTheme.typography.bodyMedium
        },
        color = valueColor,
    )
}

@Preview
@Composable
private fun InstructionItemPreview() {
    ValveClearanceTheme(dynamicColor = false) {
        InstructionItem(
            instruction = Instruction(
                valve = ValveForAdjustment(
                    measurement = ValveMeasurement(1, ValveType.INTAKE, 0.15f, Shim(1, 2.50f)),
                    specification = ValveSpecification(0.10f, 0.20f, 0.20f, 0.30f),
                    targetClearance = 0.15f,
                ),
                action = ActionType.MOVE,
                newShim = Shim(1, 2.55f),
                newClearance = 0.15f,
                sourceValveNumber = 4,
            ),
        )
    }
}

@Preview(name = "Шайбы нет в ассортименте")
@Composable
private fun InstructionItemUnavailablePreview() {
    ValveClearanceTheme(dynamicColor = false) {
        InstructionItem(
            instruction = Instruction(
                valve = ValveForAdjustment(
                    measurement = ValveMeasurement(4, ValveType.INTAKE, 0.34f, Shim(4, 0.35f)),
                    specification = ValveSpecification(0.13f, 0.19f, 0.28f, 0.34f),
                    targetClearance = 0.16f,
                ),
                action = ActionType.REPLACE,
                newShim = Shim(4, 0.300f),
                newClearance = 0.16f,
                isShimAvailable = false,
            ),
        )
    }
}
