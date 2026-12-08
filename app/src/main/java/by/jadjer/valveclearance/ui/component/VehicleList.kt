package by.jadjer.valveclearance.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.valveclearance.domain.model.Cylinder
import by.jadjer.valveclearance.domain.model.Engine
import by.jadjer.valveclearance.domain.model.Vehicle
import by.jadjer.valveclearance.ui.common.FabPaddedListPadding
import by.jadjer.valveclearance.ui.theme.ValveClearanceTheme
import by.jadjer.shimcalculator.models.ValveSpecification

@Composable
fun VehicleList(
    vehicles: List<Vehicle>,
    modifier: Modifier = Modifier,
    onVehicleClick: (Vehicle) -> Unit = {},
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = FabPaddedListPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items = vehicles, key = { it.id }) { vehicle ->
            VehicleItem(
                vehicle = vehicle,
                onClick = { onVehicleClick(vehicle) },
            )
        }
    }
}

@Preview
@Composable
private fun VehicleListPreview() {
    ValveClearanceTheme(dynamicColor = false) {
        val mockSpec = ValveSpecification(0.15f, 0.20f, 0.20f, 0.25f)
        val mockEngine = Engine(listOf(Cylinder(2, 2)))

        VehicleList(
            vehicles = listOf(
                Vehicle(
                    brand = "Honda",
                    model = "XL1000V Varadero",
                    year = 2008,
                    engine = mockEngine,
                    specification = mockSpec,
                ),
                Vehicle(
                    brand = "Subaru",
                    model = "Tribeca B9",
                    year = 2006,
                    engine = mockEngine,
                    specification = mockSpec,
                ),
            ),
        )
    }
}
