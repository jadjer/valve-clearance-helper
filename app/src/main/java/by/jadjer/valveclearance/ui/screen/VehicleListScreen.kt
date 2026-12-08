package by.jadjer.valveclearance.ui.screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.domain.repository.VehicleRepository
import by.jadjer.valveclearance.ui.component.AppScaffold
import by.jadjer.valveclearance.ui.component.EmptyState
import by.jadjer.valveclearance.ui.component.VehicleList
import by.jadjer.valveclearance.ui.icon.AppIcons
import by.jadjer.valveclearance.ui.viewmodel.VehicleListViewModel

@Composable
fun VehicleListScreen(
    repository: VehicleRepository,
    onAddVehicle: () -> Unit,
    onVehicleClick: (Long) -> Unit,
    onQuickCalculate: () -> Unit,
) {
    val viewModel: VehicleListViewModel = viewModel(
        factory = viewModelFactory {
            initializer { VehicleListViewModel(repository) }
        },
    )
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()

    AppScaffold(
        title = stringResource(R.string.my_vehicles),
        subtitle = if (vehicles.isEmpty()) {
            null
        } else {
            stringResource(R.string.vehicles_count, vehicles.size)
        },
        actions = {
            TextButton(onClick = onQuickCalculate) {
                Text(stringResource(R.string.calculate))
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddVehicle,
                icon = { Icon(AppIcons.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.add_vehicle)) },
            )
        },
    ) { padding ->
        if (vehicles.isEmpty()) {
            EmptyState(
                message = stringResource(R.string.no_vehicles),
                icon = AppIcons.Add,
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
            )
        } else {
            VehicleList(
                vehicles = vehicles,
                onVehicleClick = { vehicle -> onVehicleClick(vehicle.id) },
                modifier = Modifier.padding(padding),
            )
        }
    }
}
