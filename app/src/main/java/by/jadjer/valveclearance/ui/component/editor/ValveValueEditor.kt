package by.jadjer.valveclearance.ui.component.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.shimcalculator.models.ValveType
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.domain.model.ClearanceStatus
import by.jadjer.valveclearance.ui.common.StepButton
import by.jadjer.valveclearance.ui.component.ValveEntry
import by.jadjer.valveclearance.ui.component.stepped
import by.jadjer.valveclearance.ui.icon.AppIcons
import by.jadjer.valveclearance.ui.theme.ValveClearanceTheme
import by.jadjer.valveclearance.ui.theme.ValveExhaustColor
import by.jadjer.valveclearance.ui.theme.ValveIntakeColor
import by.jadjer.valveclearance.ui.theme.WithinToleranceGreen
import java.text.DecimalFormatSymbols

/** Шаг кнопок «минус» и «плюс», мм. */
private const val ValueStep = 0.01f

private val EditorPadding = 10.dp

/**
 * Панель ввода значения выбранного клапана — целиком графическая.
 *
 * Заменяет строку таблицы с текстовым полем: значение набирается экранной
 * клавиатурой, подкручивается кнопками «минус» и «плюс» с шагом [ValueStep],
 * а под крупным числом видна шкала допуска с отметкой текущего замера, поэтому
 * системная клавиатура на экране замера не нужна вовсе.
 *
 * Клапан переключается стрелками; выбор клапана нажатием на схеме делает
 * вызывающий экран, меняя [valveNumber].
 *
 * @param valveNumber номер клапана, к которому относится значение.
 * @param valveType тип клапана — от него зависит цвет и подпись.
 * @param value текущее значение в миллиметрах; `0` — замер ещё не введён.
 * @param onValueChange вызывается с числом, когда ввод можно разобрать.
 * @param status оценка замера относительно допуска: подсвечивает число и шкалу.
 * @param tolerance заводской диапазон для шкалы допуска; `null` — шкалы нет.
 * @param referenceText справочная строка под значением (например, зазор на этапе шайб).
 * @param onPrevious переход к предыдущему клапану; `null` — кнопка недоступна.
 * @param onNext переход к следующему клапану; `null` — кнопка недоступна.
 */
@Composable
fun ValveValueEditor(
    valveNumber: Int,
    valveType: ValveType,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    status: ClearanceStatus = ClearanceStatus.NOT_MEASURED,
    tolerance: ClosedFloatingPointRange<Float>? = null,
    referenceText: String? = null,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
) {
    // Текст живёт отдельно от числа: «0,» и «2,5» в процессе набора не «прыгают».
    var text by rememberSaveable(valveNumber) { mutableStateOf(ValveEntry.of(value).text) }
    val entry = ValveEntry(text)

    // Значение изменили снаружи (загрузка черновика, кнопки шага) — подхватываем его.
    LaunchedEffect(value) {
        if (entry.valueOrNull != value) text = ValveEntry.of(value).text
    }

    val separator = remember { DecimalFormatSymbols.getInstance().decimalSeparator }

    // Приглушённый нуль вместо пустоты: видно, куда попадёт первая цифра.
    val zeroText = remember { ValveEntry.zeroText() }

    val commit: (ValveEntry) -> Unit = { updated ->
        text = updated.text
        // Очищенное поле — это ноль, а не «старое» значение: валидация должна видеть пустоту.
        if (updated.isEmpty) onValueChange(0f) else updated.valueOrNull?.let(onValueChange)
    }

    val valveColor = if (valveType == ValveType.INTAKE) ValveIntakeColor else ValveExhaustColor
    val accent = when (status) {
        ClearanceStatus.WITHIN_TOLERANCE -> WithinToleranceGreen
        ClearanceStatus.OUT_OF_TOLERANCE -> MaterialTheme.colorScheme.error
        else -> valveColor
    }
    val statusText = when (status) {
        ClearanceStatus.WITHIN_TOLERANCE -> stringResource(R.string.status_within_tolerance)
        ClearanceStatus.OUT_OF_TOLERANCE -> stringResource(R.string.status_out_of_tolerance)
        else -> null
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(EditorPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(valveColor, CircleShape),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.valve_number, valveNumber),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (valveType == ValveType.INTAKE) R.string.intake else R.string.exhaust,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = valveColor,
                )
                Spacer(Modifier.weight(1f))
                FilledTonalIconButton(
                    onClick = { onPrevious?.invoke() },
                    enabled = onPrevious != null,
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = AppIcons.ArrowBack,
                        contentDescription = stringResource(R.string.previous_valve),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
                FilledTonalIconButton(
                    onClick = { onNext?.invoke() },
                    enabled = onNext != null,
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = AppIcons.ArrowForward,
                        contentDescription = stringResource(R.string.next_valve),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepButton(
                    icon = AppIcons.Remove,
                    description = stringResource(R.string.decrease_by, ValueStep),
                    onClick = {
                        commit(ValveEntry.of(value.stepped(-ValueStep).coerceAtLeast(0f)))
                    },
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (entry.isEmpty) zeroText else entry.text,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (entry.isEmpty) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            } else {
                                accent
                            },
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.unit_mm),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }

                    statusText?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                        )
                    }
                    referenceText?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                StepButton(
                    icon = AppIcons.Add,
                    description = stringResource(R.string.increase_by, ValueStep),
                    onClick = {
                        commit(ValveEntry.of(value.stepped(ValueStep)))
                    },
                )
            }

            if (tolerance != null) {
                ToleranceBand(
                    value = value,
                    tolerance = tolerance,
                    markerColor = accent,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            NumericKeypad(
                separator = separator,
                onDigit = { digit -> commit(entry.digit(digit, separator)) },
                onSeparator = { commit(entry.decimal(separator)) },
                onBackspace = { commit(entry.backspace()) },
                onClear = { commit(ValveEntry()) },
            )
        }
    }
}

@Preview(widthDp = 380)
@Composable
private fun ValveValueEditorPreview() {
    ValveClearanceTheme(dynamicColor = false) {
        ValveValueEditor(
            valveNumber = 5,
            valveType = ValveType.EXHAUST,
            value = 0.34f,
            onValueChange = {},
            status = ClearanceStatus.OUT_OF_TOLERANCE,
            tolerance = 0.20f..0.30f,
            onPrevious = {},
            onNext = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
