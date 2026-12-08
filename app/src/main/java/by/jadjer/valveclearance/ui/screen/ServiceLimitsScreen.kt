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
import by.jadjer.valveclearance.ui.component.ErrorText
import by.jadjer.valveclearance.ui.component.FormCard
import by.jadjer.valveclearance.ui.component.SectionHeader
import by.jadjer.valveclearance.ui.component.TwoFloatInputsInRow
import by.jadjer.valveclearance.ui.viewmodel.ServiceLimitsViewModel

@Composable
fun ServiceLimitsScreen(
    repository: ValveClearanceRepository,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    val viewModel: ServiceLimitsViewModel = viewModel(
        factory = viewModelFactory {
            initializer { ServiceLimitsViewModel(repository) }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    AppScaffold(
        title = stringResource(R.string.service_limits),
        onBack = onBack,
        bottomBar = {
            BottomActionBar {
                PrimaryActionButton(
                    text = stringResource(R.string.next),
                    // Уходим дальше только если допуски действительно записаны:
                    // иначе в репозитории остались бы прежние значения.
                    onClick = { if (viewModel.save()) onNext() },
                    enabled = state.isValid,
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
                SectionHeader(stringResource(R.string.intake))
                TwoFloatInputsInRow(
                    label1 = stringResource(R.string.intake_min),
                    value1 = state.intake.min,
                    label2 = stringResource(R.string.intake_max),
                    value2 = state.intake.max,
                    onValueChange = viewModel::setIntakeLimits,
                    isError1 = state.intake.error != null,
                    isError2 = state.intake.error != null,
                )
                ErrorText(error = state.intake.error)
            }

            FormCard(modifier = Modifier.padding(top = 16.dp)) {
                SectionHeader(stringResource(R.string.exhaust))
                TwoFloatInputsInRow(
                    label1 = stringResource(R.string.exhaust_min),
                    value1 = state.exhaust.min,
                    label2 = stringResource(R.string.exhaust_max),
                    value2 = state.exhaust.max,
                    onValueChange = viewModel::setExhaustLimits,
                    isError1 = state.exhaust.error != null,
                    isError2 = state.exhaust.error != null,
                )
                ErrorText(error = state.exhaust.error)
            }
        }
    }
}
