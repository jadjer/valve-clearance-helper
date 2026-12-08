package by.jadjer.valveclearance.ui.component.editor

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.ui.icon.AppIcons

private val KeypadButtonHeight = 42.dp
private val KeypadSpacing = 6.dp

/**
 * Экранная цифровая клавиатура.
 *
 * Длинное нажатие на «стереть» очищает ввод целиком.
 *
 * @param separator десятичный разделитель текущей локали — показывается на клавише.
 * @param onDigit нажатие на цифру.
 * @param onSeparator нажатие на разделитель.
 * @param onBackspace стирание последнего символа.
 * @param onClear очистка ввода целиком (длинное нажатие на «стереть»).
 */
@Composable
internal fun NumericKeypad(
    separator: Char,
    onDigit: (Char) -> Unit,
    onSeparator: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(KeypadSpacing),
    ) {
        for (row in listOf("123", "456", "789")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KeypadSpacing),
            ) {
                for (digit in row) {
                    KeypadButton(
                        onClick = { onDigit(digit) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = digit.toString(),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KeypadSpacing),
        ) {
            KeypadButton(onClick = onSeparator, modifier = Modifier.weight(1f)) {
                Text(
                    text = separator.toString(),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            KeypadButton(onClick = { onDigit('0') }, modifier = Modifier.weight(1f)) {
                Text(
                    text = "0",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            KeypadButton(
                onClick = onBackspace,
                onLongClick = onClear,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = AppIcons.Backspace,
                    contentDescription = stringResource(R.string.erase_last_digit),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
internal fun KeypadButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(KeypadButtonHeight)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            content()
        }
    }
}
