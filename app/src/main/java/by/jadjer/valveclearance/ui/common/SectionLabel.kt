package by.jadjer.valveclearance.ui.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Заголовок группы внутри карточки: мельче и тише обычного заголовка секции.
 *
 * Метка не привлекает внимания сама по себе — она отделяет этапы плана друг от
 * друга (подготовка, снятие, установка), и акцент здесь был бы лишним: глаз
 * должен цепляться за сами шаги работ, а не за их названия.
 */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}
