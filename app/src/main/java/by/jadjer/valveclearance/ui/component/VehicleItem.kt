package by.jadjer.valveclearance.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.domain.model.Cylinder
import by.jadjer.valveclearance.domain.model.Engine
import by.jadjer.valveclearance.domain.model.Vehicle
import by.jadjer.valveclearance.ui.component.vehicle.displayName
import by.jadjer.valveclearance.ui.component.vehicle.engineSummary
import by.jadjer.valveclearance.ui.icon.AppIcons
import by.jadjer.valveclearance.ui.theme.ValveClearanceTheme
import by.jadjer.valveclearance.utils.formatTimestamp
import by.jadjer.shimcalculator.models.ValveSpecification

/**
 * Карточка транспорта в списке: марка, модель, год и дата последней проверки.
 */
@Composable
fun VehicleItem(
    vehicle: Vehicle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lastCheck = vehicle.lastCheckTimestamp
    val lastCheckText = if (lastCheck > 0) {
        formatTimestamp(lastCheck)
    } else {
        stringResource(R.string.never_checked)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = vehicle.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = vehicle.engineSummary(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = lastCheckText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Preview
@Composable
private fun VehicleItemPreview() {
    ValveClearanceTheme(dynamicColor = false) {
        VehicleItem(
            vehicle = Vehicle(
                brand = "Honda",
                model = "XL1000V Varadero",
                year = 2008,
                engine = Engine(listOf(Cylinder(2, 2))),
                specification = ValveSpecification(0.15f, 0.20f, 0.20f, 0.25f),
            ),
            onClick = {},
        )
    }
}
