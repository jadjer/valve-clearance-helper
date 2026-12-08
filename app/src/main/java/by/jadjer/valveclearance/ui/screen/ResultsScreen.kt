package by.jadjer.valveclearance.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.domain.repository.ValveClearanceRepository
import by.jadjer.valveclearance.domain.repository.VehicleRepository
import by.jadjer.valveclearance.ui.common.BottomActionBar
import by.jadjer.valveclearance.ui.common.PrimaryActionButton
import by.jadjer.valveclearance.ui.common.rememberErrorSnackbar
import by.jadjer.valveclearance.ui.component.AppScaffold
import by.jadjer.valveclearance.ui.component.EmptyState
import by.jadjer.valveclearance.ui.component.InstructionList
import by.jadjer.valveclearance.ui.component.clearanceErrorMessage
import by.jadjer.valveclearance.ui.component.saveErrorMessage
import by.jadjer.valveclearance.ui.icon.AppIcons
import by.jadjer.valveclearance.ui.navigation.NO_SESSION_ID
import by.jadjer.valveclearance.ui.navigation.NO_VEHICLE_ID
import by.jadjer.valveclearance.ui.viewmodel.ResultsViewModel
import by.jadjer.valveclearance.ui.viewmodel.SaveState
import by.jadjer.valveclearance.ui.viewmodel.ValveAdjustmentUiState

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ResultsScreen(
    repository: ValveClearanceRepository,
    vehicleRepository: VehicleRepository? = null,
    vehicleId: Long = NO_VEHICLE_ID,
    sessionId: Long = NO_SESSION_ID,
    onFinish: () -> Unit = {},
    onBack: () -> Unit,
) {
    val viewModel: ResultsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                ResultsViewModel(
                    repository = repository,
                    vehicleRepository = vehicleRepository,
                    vehicleId = vehicleId,
                    sessionId = sessionId,
                )
            }
        },
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val saveState by viewModel.saveState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.calculateAdjustments()
    }

    val saveErrorMessageText = (saveState as? SaveState.Error)
        ?.let { saveErrorMessage(it.reason) }

    // Ошибка сохранения сбрасывается после показа: короткий тост не должен
    // возвращаться при каждом возврате на экран.
    val snackbarHostState = rememberErrorSnackbar(
        visible = saveErrorMessageText != null,
        message = saveErrorMessageText ?: "",
        onConsumed = viewModel::consumeSaveError,
    )

    // Пока идёт запись (или она уже прошла), кнопку не трогаем:
    // повторное нажатие не должно создать вторую сессию.
    val saveInProgress = saveState is SaveState.Saving || saveState is SaveState.Saved
    val canFinishWithoutSaving = vehicleId == NO_VEHICLE_ID

    AppScaffold(
        title = stringResource(R.string.adjustment_instructions),
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (uiState is ValveAdjustmentUiState.Success) {
                BottomActionBar {
                    PrimaryActionButton(
                        text = stringResource(
                            if (canFinishWithoutSaving) {
                                R.string.finish
                            } else {
                                R.string.save_and_finish
                            },
                        ),
                        onClick = { viewModel.saveSession { onFinish() } },
                        enabled = !saveInProgress,
                        loading = saveState is SaveState.Saving,
                    )
                }
            }
        },
    ) { padding ->
        when (val state = uiState) {
            is ValveAdjustmentUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator()
                }
            }

            is ValveAdjustmentUiState.Error -> {
                EmptyState(
                    message = state.reason
                        ?.let { clearanceErrorMessage(it, state.valveNumber) }
                        ?: state.details
                        ?: stringResource(R.string.error_save_failed),
                    icon = AppIcons.Warning,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(padding),
                )
            }

            is ValveAdjustmentUiState.Success -> {
                InstructionList(
                    instructions = state.instructions,
                    modifier = Modifier.padding(padding),
                    workPlan = state.workPlan,
                )
            }
        }
    }
}
