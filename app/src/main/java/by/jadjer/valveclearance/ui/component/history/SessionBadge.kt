package by.jadjer.valveclearance.ui.component.history

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.domain.repository.SessionVerdict
import by.jadjer.valveclearance.ui.icon.AppIcons
import by.jadjer.valveclearance.ui.theme.WithinToleranceGreenContainer

/**
 * Метка вердикта записи.
 *
 * Готово‌е и не требующее регулировки помечаются зелёным, ожидающее регулировки —
 * предупреждающим цветом темы, незавершённый замер — нейтральным.
 */
@Composable
fun SessionBadge(verdict: SessionVerdict) {
    val container = when (verdict) {
        SessionVerdict.IN_PROGRESS -> MaterialTheme.colorScheme.secondary
        SessionVerdict.NEEDS_ADJUSTMENT -> MaterialTheme.colorScheme.tertiary
        SessionVerdict.WITHIN_TOLERANCE,
        SessionVerdict.ADJUSTED,
        -> WithinToleranceGreenContainer
    }
    val content = when (verdict) {
        SessionVerdict.IN_PROGRESS -> MaterialTheme.colorScheme.onSecondary
        SessionVerdict.NEEDS_ADJUSTMENT -> MaterialTheme.colorScheme.onTertiary
        else -> Color.White
    }
    val icon = when (verdict) {
        SessionVerdict.IN_PROGRESS -> null
        SessionVerdict.NEEDS_ADJUSTMENT -> AppIcons.Warning
        SessionVerdict.WITHIN_TOLERANCE,
        SessionVerdict.ADJUSTED,
        -> AppIcons.Check
    }
    val label = when (verdict) {
        SessionVerdict.IN_PROGRESS -> R.string.draft_badge
        SessionVerdict.NEEDS_ADJUSTMENT -> R.string.badge_needs_adjustment
        SessionVerdict.WITHIN_TOLERANCE -> R.string.status_within_tolerance
        SessionVerdict.ADJUSTED -> R.string.badge_adjusted
    }

    Surface(color = container, contentColor = content, shape = CircleShape) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(text = stringResource(label), style = MaterialTheme.typography.labelSmall)
        }
    }
}
