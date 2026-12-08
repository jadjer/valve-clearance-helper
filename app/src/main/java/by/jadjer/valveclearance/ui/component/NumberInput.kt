package by.jadjer.valveclearance.ui.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.ui.icon.AppIcons
import by.jadjer.valveclearance.ui.theme.ValveClearanceTheme

/**
 * Целочисленный ввод со степперами «−» / «+» в стиле Material 3.
 *
 * Значение ограничено диапазоном [range]: кнопки автоматически блокируются на границах.
 *
 * @param label подпись параметра.
 * @param value текущее значение.
 * @param onValueChange вызывается с новым значением при нажатии на степпер.
 * @param range допустимый диапазон значений.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NumberInput(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        FilledTonalIconButton(
            onClick = { onValueChange(value - 1) },
            enabled = value > range.first,
        ) {
            Icon(
                imageVector = AppIcons.Remove,
                contentDescription = stringResource(R.string.decrease),
            )
        }
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = 44.dp)
                .padding(horizontal = 4.dp),
        )
        FilledTonalIconButton(
            onClick = { onValueChange(value + 1) },
            enabled = value < range.last,
        ) {
            Icon(
                imageVector = AppIcons.Add,
                contentDescription = stringResource(R.string.increase),
            )
        }
    }
}

@Preview
@Composable
private fun NumberInputPreview() {
    ValveClearanceTheme(dynamicColor = false) {
        NumberInput(
            label = "Number of cylinders",
            value = 4,
            onValueChange = {},
            range = 1..12,
        )
    }
}
