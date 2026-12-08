package by.jadjer.valveclearance.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.valveclearance.ui.common.CircleIcon
import by.jadjer.valveclearance.ui.icon.AppIcons
import by.jadjer.valveclearance.ui.theme.ValveClearanceTheme

/**
 * Сообщение вместо содержимого экрана: иконка в круге и пояснение по центру.
 *
 * Один компонент на два случая — пустой список и ошибка расчёта: отличается
 * только пара цветов круга, поэтому [containerColor] и [contentColor] вынесены
 * параметрами.
 *
 * @param containerColor заливка круга под иконкой.
 * @param contentColor цвет иконки в круге.
 */
@Composable
fun EmptyState(
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (icon != null) {
            // Размеры круга и иконки — умолчания CircleIcon: в пустом состоянии
            // круг самый крупный из двух мест, где он встречается.
            CircleIcon(
                icon = icon,
                containerColor = containerColor,
                contentColor = contentColor,
            )
            Spacer(Modifier.height(20.dp))
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
private fun EmptyStatePreview() {
    ValveClearanceTheme(dynamicColor = false) {
        EmptyState(
            message = "No vehicles yet. Add one!",
            icon = AppIcons.Add,
        )
    }
}
