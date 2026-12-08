package by.jadjer.valveclearance.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.valveclearance.ui.theme.ValveClearanceTheme

/**
 * Два поля дробного ввода в одной строке — пара «минимум / максимум».
 */
@Composable
fun TwoFloatInputsInRow(
    label1: String,
    value1: Float,
    label2: String,
    value2: Float,
    onValueChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    isError1: Boolean = false,
    isError2: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FloatInput(
            label = label1,
            value = value1,
            onValueChange = { onValueChange(it, value2) },
            isError = isError1,
            modifier = Modifier.weight(1f),
        )
        FloatInput(
            label = label2,
            value = value2,
            onValueChange = { onValueChange(value1, it) },
            isError = isError2,
            modifier = Modifier.weight(1f),
        )
    }
}

@Preview
@Composable
private fun TwoFloatInputsInRowPreview() {
    ValveClearanceTheme(dynamicColor = false) {
        TwoFloatInputsInRow(
            label1 = "Intake Min",
            value1 = 0.10f,
            label2 = "Intake Max",
            value2 = 0.20f,
            onValueChange = { _, _ -> },
        )
    }
}
