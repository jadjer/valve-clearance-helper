package by.jadjer.valveclearance.ui.common

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Высота кнопки нижней панели.
 *
 * Одна высота на всех экранах нужна не ради красоты: панель действий одинакова
 * везде, и кнопка не должна «прыгать» при переходе между шагами, где снизу
 * появляются то одна, то две кнопки.
 */
private val ActionButtonHeight = 52.dp

/**
 * Главная кнопка нижней панели экрана.
 *
 * Сама занимает равную долю ширины панели ([RowScope.weight]) и держит общую
 * высоту, чтобы вызывающему коду не приходилось повторять эти два модификатора
 * на каждом экране.
 *
 * @param text подпись кнопки; на время загрузки она скрывается индикатором.
 * @param onClick действие по нажатию.
 * @param modifier дополнительные модификаторы.
 * @param enabled доступность действия по состоянию экрана.
 * @param loading идёт ли операция: кнопка блокируется и показывает прогресс,
 * повторное нажатие не должно запускать её второй раз.
 */
@Composable
fun RowScope.PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier
            .weight(1f)
            .height(ActionButtonHeight),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
            )
        } else {
            Text(text)
        }
    }
}

/**
 * Второстепенная кнопка нижней панели: то же место и высота, что у главной,
 * но без заливки — так рядом с главным действием видно, какое из них основное.
 *
 * @param text подпись кнопки.
 * @param onClick действие по нажатию.
 * @param modifier дополнительные модификаторы.
 * @param enabled доступность действия по состоянию экрана.
 */
@Composable
fun RowScope.SecondaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .weight(1f)
            .height(ActionButtonHeight),
    ) {
        Text(text)
    }
}