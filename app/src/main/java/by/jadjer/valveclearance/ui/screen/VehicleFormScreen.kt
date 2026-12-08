package by.jadjer.valveclearance.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.domain.repository.VehicleRepository
import by.jadjer.valveclearance.ui.common.BottomActionBar
import by.jadjer.valveclearance.ui.component.AppScaffold
import by.jadjer.valveclearance.ui.component.ErrorText
import by.jadjer.valveclearance.ui.component.FormCard
import by.jadjer.valveclearance.ui.component.FormTextField
import by.jadjer.valveclearance.ui.component.NumberInput
import by.jadjer.valveclearance.ui.common.PrimaryActionButton
import by.jadjer.valveclearance.ui.common.rememberErrorSnackbar
import by.jadjer.valveclearance.ui.component.SectionHeader
import by.jadjer.valveclearance.ui.navigation.NO_VEHICLE_ID
import by.jadjer.valveclearance.ui.viewmodel.VehicleFormViewModel

@Composable
fun VehicleFormScreen(
    repository: VehicleRepository,
    vehicleId: Long = NO_VEHICLE_ID,
    onVehicleSaved: () -> Unit,
    onBack: () -> Unit,
) {
    val viewModel: VehicleFormViewModel = viewModel(
        factory = viewModelFactory {
            initializer { VehicleFormViewModel(repository, vehicleId) }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    val snackbarHostState = rememberErrorSnackbar(
        visible = state.saveFailed,
        message = stringResource(R.string.error_save_failed),
        onConsumed = {},
    )

    // Ошибки показываем только после попытки сохранить — пустая форма не должна
    // встречать пользователя россыпью красных подписей.
    val showErrors = state.showErrors

    AppScaffold(
        title = stringResource(
            if (vehicleId == NO_VEHICLE_ID) R.string.add_vehicle else R.string.edit_vehicle,
        ),
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            BottomActionBar {
                PrimaryActionButton(
                    text = stringResource(R.string.save_vehicle),
                    onClick = { viewModel.saveVehicle(onVehicleSaved) },
                    enabled = !state.isSaving,
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FormCard {
                SectionHeader(stringResource(R.string.general_info))
                FormTextField(
                    value = state.brand,
                    onValueChange = viewModel::setBrand,
                    label = stringResource(R.string.brand_label),
                    isError = showErrors && state.brandError != null,
                )
                ErrorText(error = state.brandError.takeIf { showErrors })
                FormTextField(
                    value = state.model,
                    onValueChange = viewModel::setModel,
                    label = stringResource(R.string.model_label),
                    isError = showErrors && state.modelError != null,
                )
                ErrorText(error = state.modelError.takeIf { showErrors })
                FormTextField(
                    value = state.year,
                    onValueChange = viewModel::setYear,
                    label = stringResource(R.string.year_label),
                    keyboardType = KeyboardType.Number,
                    isError = showErrors && state.yearError != null,
                )
                ErrorText(error = state.yearError.takeIf { showErrors })
            }

            FormCard {
                SectionHeader(stringResource(R.string.engine_config))
                NumberInput(
                    label = stringResource(R.string.num_cylinders),
                    value = state.cylinders,
                    onValueChange = viewModel::setCylinders,
                    range = 1..12,
                )
                NumberInput(
                    label = stringResource(R.string.intake_valves_per_cyl),
                    value = state.intakeValves,
                    onValueChange = viewModel::setIntakeValves,
                    range = 1..4,
                )
                NumberInput(
                    label = stringResource(R.string.exhaust_valves_per_cyl),
                    value = state.exhaustValves,
                    onValueChange = viewModel::setExhaustValves,
                    range = 1..4,
                )
            }

            FormCard {
                SectionHeader(stringResource(R.string.service_limits))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormTextField(
                        value = state.intakeMin,
                        onValueChange = viewModel::setIntakeMin,
                        label = stringResource(R.string.intake_min),
                        keyboardType = KeyboardType.Decimal,
                        isError = showErrors && state.intakeLimitsError != null,
                        modifier = Modifier.weight(1f),
                    )
                    FormTextField(
                        value = state.intakeMax,
                        onValueChange = viewModel::setIntakeMax,
                        label = stringResource(R.string.intake_max),
                        keyboardType = KeyboardType.Decimal,
                        isError = showErrors && state.intakeLimitsError != null,
                        modifier = Modifier.weight(1f),
                    )
                }
                ErrorText(error = state.intakeLimitsError.takeIf { showErrors })
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormTextField(
                        value = state.exhaustMin,
                        onValueChange = viewModel::setExhaustMin,
                        label = stringResource(R.string.exhaust_min),
                        keyboardType = KeyboardType.Decimal,
                        isError = showErrors && state.exhaustLimitsError != null,
                        modifier = Modifier.weight(1f),
                    )
                    FormTextField(
                        value = state.exhaustMax,
                        onValueChange = viewModel::setExhaustMax,
                        label = stringResource(R.string.exhaust_max),
                        keyboardType = KeyboardType.Decimal,
                        isError = showErrors && state.exhaustLimitsError != null,
                        modifier = Modifier.weight(1f),
                    )
                }
                ErrorText(error = state.exhaustLimitsError.takeIf { showErrors })
            }
        }
    }
}
