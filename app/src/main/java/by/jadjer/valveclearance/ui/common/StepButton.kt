package by.jadjer.valveclearance.ui.common

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * Круглая кнопка-степпер: один тап — шаг значения.
 *
 * Шаг остаётся у вызывающего кода, а не внутри компонента: редактор замера двигает
 * значение на сотые доли миллиметра, а ввод целых чисел — на единицу. Поэтому кнопка
 * знает только про нажатие, а насколько сдвинуть значение, решает место вызова.
 * Размер и значок общие: кнопка одна и та же во всех степперах приложения.
 *
 * @param icon значок шага — «минус» или «плюс».
 * @param description описание для доступности: что именно и насколько меняется.
 * @param onClick действие по нажатию.
 * @param enabled доступность шага: на границе диапазона кнопка блокируется,
 * чтобы значение нельзя было увести за предел.
 */
@Composable
fun StepButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        modifier = Modifier.size(44.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(20.dp),
        )
    }
}
