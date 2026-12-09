package by.jadjer.valveclearance.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Иконка в залитом круге.
 *
 * Один и тот же круг нужен в двух местах: в пустом состоянии вместо содержимого
 * экрана (крупнее) и на приветственном экране (чуть мельче). Пока разметка была
 * скопирована, пара «круг + иконка» расходилась в размерах и цветах, а правка
 * одного места не доезжала до другого. Поэтому здесь собрана и структура
 * (круг, центрирование), и умолчания, а отличающиеся размеры и цвета вынесены
 * параметрами — вызывающий код меняет только то, что ему действительно нужно.
 *
 * @param icon иконка по центру круга.
 * @param modifier модификаторы внешнего круга.
 * @param containerColor заливка круга.
 * @param contentColor цвет иконки.
 * @param size диаметр круга.
 * @param iconSize размер иконки внутри круга.
 */
@Composable
fun CircleIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    size: Dp = 88.dp,
    iconSize: Dp = 40.dp,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
