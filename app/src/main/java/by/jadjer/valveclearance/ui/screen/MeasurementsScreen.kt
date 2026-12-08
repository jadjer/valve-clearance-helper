package by.jadjer.valveclearance.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.domain.model.ValveSlot
import by.jadjer.valveclearance.domain.model.buildValveLayout
import by.jadjer.valveclearance.domain.repository.MeasurementStage
import by.jadjer.valveclearance.domain.repository.ValveClearanceRepository
import by.jadjer.valveclearance.domain.repository.VehicleRepository
import by.jadjer.valveclearance.ui.common.BottomActionBar
import by.jadjer.valveclearance.ui.common.PrimaryActionButton
import by.jadjer.valveclearance.ui.common.SecondaryActionButton
import by.jadjer.valveclearance.ui.common.rememberErrorSnackbar
import by.jadjer.valveclearance.ui.component.AppScaffold
import by.jadjer.valveclearance.ui.component.editor.ValveValueEditor
import by.jadjer.valveclearance.ui.component.valve.CylinderValveMap
import by.jadjer.valveclearance.ui.navigation.NO_SESSION_ID
import by.jadjer.valveclearance.ui.navigation.NO_VEHICLE_ID
import by.jadjer.valveclearance.ui.theme.WithinToleranceGreen
import by.jadjer.valveclearance.ui.viewmodel.MeasurementsViewModel

/**
 * Экран ввода замеров одного этапа.
 *
 * Этап 1 — зазоры щупом на собранном двигателе. Экран же служит и для правки
 * уже сохранённой записи: внизу «Сохранить» (вернуться к списку) и «Регулировать»
 * (перейти к вводу шайб).
 *
 * Этап 2 — толщина шайб после разборки; он ведёт к инструкциям по перестановке
 * шайб. Зазор на нём показывается справочно, чтобы не искать его в истории.
 *
 * Ввод целиком графический: сверху схема головки, нажатие на клапан выбирает
 * его, а под схемой — панель со значением, шкалой допуска и экранной клавиатурой.
 * Таблицы с текстовыми полями на экране нет, системная клавиатура не нужна.
 *
 * Если на первом этапе все зазоры уложились в заводской диапазон, замеры
 * помечаются зелёным, а запись при сохранении закрывается вердиктом
 * «регулировка не требуется».
 *
 * Чем этапы отличаются друг от друга, решает [StageUi]: сам экран не сравнивает
 * [MeasurementStage] с константой ни разу.
 *
 * @param onDone возврат к списку после сохранения.
 * @param onNext переход к следующему шагу: этап шайб или инструкции.
 */
@Composable
fun MeasurementsScreen(
    stage: MeasurementStage,
    repository: ValveClearanceRepository,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onNext: (draftSessionId: Long) -> Unit = {},
    vehicleRepository: VehicleRepository? = null,
    vehicleId: Long = NO_VEHICLE_ID,
    sessionId: Long = NO_SESSION_ID,
) {
    val viewModel: MeasurementsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                MeasurementsViewModel(
                    repository = repository,
                    savedStateHandle = createSavedStateHandle(),
                    stage = stage,
                    vehicleRepository = vehicleRepository,
                    vehicleId = vehicleId,
                    sessionId = sessionId,
                )
            }
        },
    )

    val measurements by viewModel.measurements.collectAsStateWithLifecycle()
    val isValid by viewModel.isValid.collectAsStateWithLifecycle()
    val saveFailed by viewModel.saveFailed.collectAsStateWithLifecycle()
    val noAdjustmentRequired by viewModel.noAdjustmentRequired.collectAsStateWithLifecycle()
    val cylinders by viewModel.cylinders.collectAsStateWithLifecycle()
    val intakePerCylinder by viewModel.intakeValves.collectAsStateWithLifecycle()
    val exhaustPerCylinder by viewModel.exhaustValves.collectAsStateWithLifecycle()
    val specification by viewModel.specification.collectAsStateWithLifecycle()

    // Единственное место экрана, которое знает, чем этапы отличаются друг от друга.
    // Пересоздаётся только при смене этапа: объект неизменяемый и дёшев.
    val stageUi = remember(stage) { StageUi(stage) }

    val snackbarHostState = rememberErrorSnackbar(
        visible = saveFailed,
        message = stringResource(R.string.error_save_failed),
        onConsumed = viewModel::consumeSaveFailed,
    )

    val slots = remember(cylinders, intakePerCylinder, exhaustPerCylinder) {
        buildValveLayout(
            cylinders = cylinders,
            intakePerCylinder = intakePerCylinder,
            exhaustPerCylinder = exhaustPerCylinder,
        )
    }

    // Этап определяет, что считается введённым замером.
    val completedValveNumbers = remember(measurements, stageUi) {
        measurements.filter { stageUi.isFilled(it) }.map { it.valveNumber }.toSet()
    }

    // Клапан и его цилиндр — одна позиция на схеме, поэтому и состояние одно:
    // пока это были два независимых числа, восстановление состояния или выбор
    // чипа могли оставить в паре клапан от одного цилиндра, а цилиндр от другого.
    var selection by remember(slots, stageUi) {
        // По умолчанию выбираем первый незаполненный клапан — с него удобно продолжать.
        val initial = slots.firstOrNull { it.valveNumber !in completedValveNumbers }
            ?: slots.firstOrNull()
        mutableStateOf(
            SelectedValve(
                valveNumber = initial?.valveNumber ?: 0,
                cylinderNumber = initial?.cylinderNumber ?: 1,
            ),
        )
    }

    val selectValve: (ValveSlot) -> Unit = { slot ->
        selection = SelectedValve(
            valveNumber = slot.valveNumber,
            cylinderNumber = slot.cylinderNumber,
        )
    }
    // Чип цилиндра только перелистывает схему: выбранным остаётся тот же клапан,
    // точку в новом цилиндре пользователь ставит сам нажатием на клапан.
    val selectCylinder: (Int) -> Unit = { cylinder ->
        selection = selection.copy(cylinderNumber = cylinder)
    }

    val selectedIndex = slots.indexOfFirst { it.valveNumber == selection.valveNumber }
    val selectedSlot = slots.getOrNull(selectedIndex)
    val selectedMeasurement = measurements.firstOrNull {
        it.valveNumber == selection.valveNumber
    }

    // Состояние замера живёт в подзаголовке верхней панели: плашка в теле экрана
    // сдвигала бы схему и панель ввода, как только зазоры уложились в диапазон.
    val subtitle = when {
        noAdjustmentRequired -> stringResource(R.string.no_adjustment_required)
        completedValveNumbers.isEmpty() -> stringResource(R.string.tap_valve_hint)
        else -> null
    }
    val subtitleColor = if (noAdjustmentRequired) {
        WithinToleranceGreen
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    AppScaffold(
        title = stringResource(stageUi.titleRes),
        subtitle = subtitle,
        subtitleColor = subtitleColor,
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            BottomActionBar {
                if (!viewModel.canSaveDraft) {
                    // История не ведётся: этапы идут подряд, возвращаться некуда.
                    PrimaryActionButton(
                        text = stringResource(stageUi.directActionRes),
                        onClick = { viewModel.proceed(onNext) },
                        enabled = isValid,
                    )
                } else {
                    SecondaryActionButton(
                        text = stringResource(R.string.save_draft),
                        onClick = { viewModel.save(onDone) },
                    )
                    PrimaryActionButton(
                        text = stringResource(stageUi.actionRes),
                        onClick = { viewModel.proceed(onNext) },
                        enabled = isValid,
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            CylinderValveMap(
                slots = slots,
                measurements = measurements,
                specification = specification,
                selectedCylinder = selection.cylinderNumber,
                selectedValveNumber = selection.valveNumber,
                onCylinderSelected = selectCylinder,
                onValveSelected = selectValve,
                filledValveNumbers = completedValveNumbers,
            )

            Spacer(Modifier.height(8.dp))

            if (selectedSlot != null && selectedMeasurement != null) {
                ValveValueEditor(
                    valveNumber = selectedSlot.valveNumber,
                    valveType = selectedSlot.valveType,
                    value = stageUi.valueOf(selectedMeasurement),
                    onValueChange = { value ->
                        viewModel.updateValue(selectedSlot.valveNumber, value)
                    },
                    status = stageUi.statusOf(selectedMeasurement, specification),
                    tolerance = stageUi.toleranceOf(selectedSlot, specification),
                    referenceText = stageUi.referenceText(selectedMeasurement),
                    onPrevious = slots.getOrNull(selectedIndex - 1)?.let { slot ->
                        { selectValve(slot) }
                    },
                    onNext = slots.getOrNull(selectedIndex + 1)?.let { slot ->
                        { selectValve(slot) }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
