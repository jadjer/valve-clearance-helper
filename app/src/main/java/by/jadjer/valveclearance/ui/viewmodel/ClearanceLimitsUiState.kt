package by.jadjer.valveclearance.ui.viewmodel

import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.valveclearance.domain.model.ClearanceLimits

/**
 * Состояние экрана сервисных допусков: два независимо проверяемых диапазона.
 *
 * Это состояние экрана, а не доменная модель: домену хватает одной пары
 * «минимум/максимум» на тип клапанов ([ClearanceLimits]), а экран держит обе пары
 * сразу — впуск и выпуск редактируются и проверяются одновременно.
 */
data class ClearanceLimitsUiState(
    val intake: ClearanceLimits = ClearanceLimits(0f, 0f),
    val exhaust: ClearanceLimits = ClearanceLimits(0f, 0f),
) {
    val isValid: Boolean get() = intake.isValid && exhaust.isValid
}

/** Переводит допуски из репозитория в состояние экрана. */
fun ValveSpecification.toLimitsUiState(): ClearanceLimitsUiState = ClearanceLimitsUiState(
    intake = ClearanceLimits(intakeMin, intakeMax),
    exhaust = ClearanceLimits(exhaustMin, exhaustMax),
)
