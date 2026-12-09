package by.jadjer.valveclearance.ui.common

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp

/**
 * Отступ списка экрана, оставляющий место под `ExtendedFloatingActionButton`.
 *
 * Нижние 96.dp — не декоративный отступ: кнопка висит поверх списка, и без
 * запаса последняя карточка оказалась бы под ней и осталась недоступной.
 * Раньше это число было выписано в двух списках подряд, теперь — в одном месте,
 * чтобы списки с FAB нельзя было развести по высоте.
 */
val FabPaddedListPadding = PaddingValues(
    start = 16.dp,
    end = 16.dp,
    top = 12.dp,
    bottom = 96.dp,
)