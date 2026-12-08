package by.jadjer.valveclearance.ui.component.valve

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.domain.model.ValveSlot
import by.jadjer.valveclearance.domain.model.buildValveLayout
import by.jadjer.valveclearance.domain.model.toleranceFor
import by.jadjer.valveclearance.ui.theme.ValveExhaustColor
import by.jadjer.valveclearance.ui.theme.ValveIntakeColor

/**
 * Интерактивная анимированная схема головки цилиндра.
 *
 * Показывает, как клапаны расположены на выбранном цилиндре: впускные — слева,
 * выпускные — справа. Клапан можно выбрать нажатием (с тактильным откликом),
 * при наведении стилусом или мышью он подсвечивается, а измеренные клапаны
 * обводятся цветом допуска: зелёный — зазор в норме, красный — требуется регулировка.
 *
 * @param slots полная раскладка клапанов двигателя (см. [buildValveLayout]).
 * @param measurements текущие замеры по всем клапанам.
 * @param specification сервисные допуски двигателя.
 * @param selectedCylinder номер отображаемого цилиндра.
 * @param selectedValveNumber номер выбранного клапана (или `null`).
 * @param onCylinderSelected вызывается при выборе другого цилиндра.
 * @param onValveSelected вызывается при нажатии на клапан.
 * @param filledValveNumbers клапаны, у которых замер текущего этапа уже введён.
 * Если `null`, считается, что заполнены только полностью измеренные клапаны.
 */
@Composable
fun CylinderValveMap(
    slots: List<ValveSlot>,
    measurements: List<ValveMeasurement>,
    specification: ValveSpecification,
    selectedCylinder: Int,
    selectedValveNumber: Int?,
    onCylinderSelected: (Int) -> Unit,
    onValveSelected: (ValveSlot) -> Unit,
    modifier: Modifier = Modifier,
    filledValveNumbers: Set<Int>? = null,
) {
    if (slots.isEmpty()) return

    val filled = filledValveNumbers ?: remember(measurements) {
        measurements
            .filter { it.clearance > 0f && it.shim.size > 0f }
            .map { it.valveNumber }
            .toSet()
    }
    val measured = remember(measurements, filled) {
        measurements
            .filter { it.valveNumber in filled }
            .associateBy { it.valveNumber }
    }
    val cylinders = remember(slots) { slots.map { it.cylinderNumber }.distinct().sorted() }
    val intakeTolerance = remember(specification) { specification.toleranceFor(ValveType.INTAKE) }
    val exhaustTolerance = remember(specification) { specification.toleranceFor(ValveType.EXHAUST) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.valve_positions),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.measured_count, measured.size, slots.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (cylinders.size > 1) {
            Spacer(Modifier.height(8.dp))
            CylinderSelector(
                cylinders = cylinders,
                selectedCylinder = selectedCylinder,
                onCylinderSelected = onCylinderSelected,
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ValveLegend(label = stringResource(R.string.intake), color = ValveIntakeColor)
            ValveLegend(label = stringResource(R.string.exhaust), color = ValveExhaustColor)
        }

        AnimatedContent(
            targetState = selectedCylinder,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.9f)) togetherWith fadeOut(tween(120))
            },
            label = "cylinderHead",
        ) { cylinder ->
            CylinderHead(
                slots = slots.filter { it.cylinderNumber == cylinder },
                measured = measured,
                specification = specification,
                selectedValveNumber = selectedValveNumber,
                onValveSelected = onValveSelected,
            )
        }

        if (intakeTolerance != null || exhaustTolerance != null) {
            Spacer(Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                if (intakeTolerance != null) {
                    Text(
                        text = stringResource(
                            R.string.tolerance_intake,
                            intakeTolerance.start,
                            intakeTolerance.endInclusive,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (exhaustTolerance != null) {
                    Text(
                        text = stringResource(
                            R.string.tolerance_exhaust,
                            exhaustTolerance.start,
                            exhaustTolerance.endInclusive,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ValveLegend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun CylinderValveMapPreview() {
    val layout = buildValveLayout(cylinders = 2, intakePerCylinder = 2, exhaustPerCylinder = 2)
    val specification = ValveSpecification(
        intakeMin = 0.10f,
        intakeMax = 0.20f,
        exhaustMin = 0.20f,
        exhaustMax = 0.30f,
    )
    val measurements = listOf(
        ValveMeasurement(1, ValveType.INTAKE, 0.15f, by.jadjer.shimcalculator.models.Shim(1, 2.45f)),
        ValveMeasurement(2, ValveType.INTAKE, 0.28f, by.jadjer.shimcalculator.models.Shim(2, 2.30f)),
        ValveMeasurement(5, ValveType.EXHAUST, 0.25f, by.jadjer.shimcalculator.models.Shim(5, 2.20f)),
    )

    MaterialTheme {
        CylinderValveMap(
            slots = layout,
            measurements = measurements,
            specification = specification,
            selectedCylinder = 1,
            selectedValveNumber = 2,
            onCylinderSelected = {},
            onValveSelected = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
