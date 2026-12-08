package by.jadjer.valveclearance.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.ui.common.filterMmInput
import by.jadjer.valveclearance.ui.common.formatMillimeters
import by.jadjer.valveclearance.ui.common.toMillimetersOrNull
import by.jadjer.valveclearance.ui.theme.ValveClearanceTheme

/**
 * Поле ввода дробного числа.
 *
 * Текст хранится локально, поэтому набор «0.» или «2,5» не «прыгает» и не теряет символы.
 * Внешнее значение [value] подхватывается, например, когда замеры загружаются из истории.
 *
 * @param label подпись поля.
 * @param value текущее значение в миллиметрах.
 * @param onValueChange вызывается с числом, когда ввод можно разобрать.
 * @param isError подсветить поле ошибкой (например, минимум больше максимума).
 */
@Composable
fun FloatInput(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    var text by rememberSaveable { mutableStateOf(value.toEditableText()) }

    // Синхронизируем поле, когда значение пришло извне (загрузка замеров, сброс).
    // Сравниваем РАЗОБРАННОЕ значение, а не строку: иначе форматирование («2,5» → «2,50»)
    // переписывало бы текст на каждом шаге и не давало набрать «2,5».
    LaunchedEffect(value) {
        if (text.toMillimetersOrNull() != value) {
            text = value.toEditableText()
        }
    }

    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val cleaned = raw.filterMmInput()
            text = cleaned
            // Очищенное поле — это ноль, а не «старое» значение: валидация должна видеть пустоту.
            if (cleaned.isEmpty()) {
                onValueChange(0f)
            } else {
                cleaned.toMillimetersOrNull()?.let(onValueChange)
            }
        },
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        suffix = {
            Text(
                text = stringResource(R.string.unit_mm),
                style = MaterialTheme.typography.labelMedium,
            )
        },
        isError = isError,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = MaterialTheme.shapes.medium,
    )
}

/** Пустая строка для нуля — так удобнее вводить первое значение в замер. */
private fun Float.toEditableText(): String = if (this == 0f) "" else formatMillimeters(this)

@Preview
@Composable
private fun FloatInputPreview() {
    ValveClearanceTheme(dynamicColor = false) {
        FloatInput(label = "Clearance", value = 0.15f, onValueChange = {})
    }
}
