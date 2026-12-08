package by.jadjer.valveclearance.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.domain.repository.ValveClearanceRepository
import by.jadjer.valveclearance.ui.common.BottomActionBar
import by.jadjer.valveclearance.ui.common.PrimaryActionButton
import by.jadjer.valveclearance.ui.component.AppScaffold
import by.jadjer.valveclearance.ui.component.FormCard
import by.jadjer.valveclearance.ui.component.NumberInput
import by.jadjer.valveclearance.ui.component.SectionHeader
import by.jadjer.valveclearance.ui.viewmodel.EngineParamsViewModel

@Composable
fun EngineParamsScreen(
    repository: ValveClearanceRepository,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    val viewModel: EngineParamsViewModel = viewModel(
        factory = viewModelFactory {
            initializer { EngineParamsViewModel(repository) }
        },
    )

    val state by viewModel.state.collectAsStateWithLifecycle()

    AppScaffold(
        title = stringResource(R.string.engine_params),
        onBack = onBack,
        bottomBar = {
            BottomActionBar {
                PrimaryActionButton(
                    text = stringResource(R.string.next),
                    onClick = {
                        viewModel.saveData()
                        onNext()
                    },
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
        ) {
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
        }
    }
}
