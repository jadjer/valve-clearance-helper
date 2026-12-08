package by.jadjer.valveclearance.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.valveclearance.ui.theme.ValveClearanceTheme

/**
 * Заголовок секции внутри формы: акцентный цвет, выравнивание по началу.
 */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(top = 4.dp, bottom = 8.dp),
    )
}

@Preview
@Composable
private fun SectionHeaderPreview() {
    ValveClearanceTheme(dynamicColor = false) {
        SectionHeader(text = "Engine Configuration")
    }
}
