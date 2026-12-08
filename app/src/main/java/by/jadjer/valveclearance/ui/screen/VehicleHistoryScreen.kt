package by.jadjer.valveclearance.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.domain.repository.MeasurementSession
import by.jadjer.valveclearance.domain.repository.ValveClearanceRepository
import by.jadjer.valveclearance.domain.repository.VehicleRepository
import by.jadjer.valveclearance.domain.repository.startSessionFor
import by.jadjer.valveclearance.ui.common.ConfirmDialog
import by.jadjer.valveclearance.ui.common.FabPaddedListPadding
import by.jadjer.valveclearance.ui.common.rememberErrorSnackbar
import by.jadjer.valveclearance.ui.component.AppScaffold
import by.jadjer.valveclearance.ui.component.EmptyState
import by.jadjer.valveclearance.ui.component.history.SessionCard
import by.jadjer.valveclearance.ui.component.vehicle.displayName
import by.jadjer.valveclearance.ui.icon.AppIcons
import by.jadjer.valveclearance.ui.viewmodel.VehicleHistoryViewModel

@Composable
fun VehicleHistoryScreen(
    vehicleId: Long,
    repository: VehicleRepository,
    sessionRepository: ValveClearanceRepository,
    onSessionEdit: (MeasurementSession) -> Unit,
    onSessionAdjust: (MeasurementSession) -> Unit,
    onNewMeasurement: () -> Unit,
    onEditVehicle: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val viewModel: VehicleHistoryViewModel = viewModel(
        factory = viewModelFactory {
            initializer { VehicleHistoryViewModel(repository, vehicleId) }
        },
    )
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val vehicle by viewModel.vehicle.collectAsStateWithLifecycle()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDeleteMeasurementsDialog by remember { mutableStateOf(false) }

    val selectionMode by viewModel.isSelectionMode.collectAsStateWithLifecycle()
    val selection by viewModel.selection.collectAsStateWithLifecycle()

    // Системный «назад» в режиме выбора не уводит с экрана, а снимает отметки.
    BackHandler(enabled = selectionMode) { viewModel.exitSelection() }

    val deleteFailed by viewModel.deleteFailed.collectAsStateWithLifecycle()
    val snackbarHostState = rememberErrorSnackbar(
        visible = deleteFailed,
        message = stringResource(R.string.error_delete_failed),
        onConsumed = {},
    )

    AppScaffold(
        title = if (selectionMode) {
            stringResource(R.string.selected_count, selection.size)
        } else {
            vehicle?.displayName
                ?: stringResource(R.string.measurement_history)
        },
        onBack = if (selectionMode) viewModel::exitSelection else onBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        actions = {
            if (selectionMode) {
                // Удаление доступно только когда есть что удалять.
                IconButton(
                    onClick = { showDeleteMeasurementsDialog = true },
                    enabled = selection.isNotEmpty(),
                ) {
                    Icon(
                        imageVector = AppIcons.Delete,
                        contentDescription = stringResource(R.string.delete_measurements),
                    )
                }
            } else {
                IconButton(onClick = { onEditVehicle(vehicleId) }) {
                    Icon(
                        imageVector = AppIcons.Edit,
                        contentDescription = stringResource(R.string.edit),
                    )
                }
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(
                        imageVector = AppIcons.Delete,
                        contentDescription = stringResource(R.string.delete_vehicle),
                    )
                }
            }
        },
        floatingActionButton = {
            // В режиме выбора кнопка нового замера только мешала бы отмечать записи.
            if (!selectionMode) {
                ExtendedFloatingActionButton(
                    onClick = {
                        vehicle?.let { measuredVehicle ->
                            sessionRepository.startSessionFor(measuredVehicle)
                            onNewMeasurement()
                        }
                    },
                    icon = { Icon(AppIcons.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.new_measurement)) },
                )
            }
        },
    ) { padding ->
        if (sessions.isEmpty()) {
            EmptyState(
                message = stringResource(R.string.no_measurements),
                icon = AppIcons.Add,
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentPadding = FabPaddedListPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items = sessions, key = { it.id }) { session ->
                    SessionCard(
                        session = session,
                        onOpenDetails = { onSessionEdit(session) },
                        onAdjust = { onSessionAdjust(session) },
                        selectionMode = selectionMode,
                        selected = session.id in selection,
                        onStartSelection = { viewModel.startSelection(session.id) },
                        onToggleSelection = { viewModel.toggleSelection(session.id) },
                    )
                }
            }
        }
    }

    if (showDeleteMeasurementsDialog) {
        ConfirmDialog(
            title = stringResource(R.string.delete_measurements_title),
            message = stringResource(R.string.delete_measurements_message),
            confirmText = stringResource(R.string.delete_confirm),
            onConfirm = {
                showDeleteMeasurementsDialog = false
                viewModel.deleteSelected()
            },
            onDismiss = { showDeleteMeasurementsDialog = false },
        )
    }

    if (showDeleteDialog) {
        ConfirmDialog(
            title = stringResource(R.string.delete_vehicle_title),
            message = stringResource(R.string.delete_vehicle_message),
            confirmText = stringResource(R.string.delete_confirm),
            onConfirm = {
                showDeleteDialog = false
                viewModel.deleteVehicle(onDeleted = onBack)
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}
