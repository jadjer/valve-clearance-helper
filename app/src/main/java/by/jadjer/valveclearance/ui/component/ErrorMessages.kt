package by.jadjer.valveclearance.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.shimcalculator.exceptions.ClearanceError
import by.jadjer.valveclearance.R
import by.jadjer.valveclearance.domain.model.ClearanceLimitsError
import by.jadjer.valveclearance.ui.viewmodel.SaveError
import by.jadjer.valveclearance.ui.viewmodel.VehicleFormError

/** Текст ошибки расчёта, локализованный по коду [ClearanceError]. */
@Composable
fun clearanceErrorMessage(error: ClearanceError, valveNumber: Int?): String = when (error) {
    ClearanceError.NO_MEASUREMENTS -> stringResource(R.string.error_no_measurements)
    ClearanceError.INVALID_CLEARANCE ->
        stringResource(R.string.error_invalid_clearance, valveNumber ?: 0)

    ClearanceError.INVALID_SHIM ->
        stringResource(R.string.error_invalid_shim, valveNumber ?: 0)

    ClearanceError.DUPLICATE_VALVE_NUMBERS -> stringResource(R.string.error_duplicate_valves)
    ClearanceError.INVALID_INTAKE_SPEC -> stringResource(R.string.error_invalid_intake_spec)
    ClearanceError.INVALID_EXHAUST_SPEC -> stringResource(R.string.error_invalid_exhaust_spec)
}

/** Текст ошибки сохранения сессии. */
@Composable
fun saveErrorMessage(error: SaveError): String = when (error) {
    SaveError.VEHICLE_NOT_FOUND -> stringResource(R.string.error_vehicle_not_found)
    SaveError.DATABASE -> stringResource(R.string.error_save_failed)
}

/** Текст ошибки формы транспорта. */
@Composable
fun vehicleFormErrorMessage(error: VehicleFormError): String = when (error) {
    VehicleFormError.REQUIRED -> stringResource(R.string.error_required)
    VehicleFormError.INVALID_YEAR ->
        stringResource(R.string.error_invalid_year, 1900, 2100)

    VehicleFormError.INVALID_NUMBER -> stringResource(R.string.error_invalid_number)
    VehicleFormError.LIMITS_NOT_POSITIVE -> stringResource(R.string.error_limits_not_positive)
    VehicleFormError.LIMITS_MIN_ABOVE_MAX -> stringResource(R.string.error_limits_min_above_max)
    VehicleFormError.LIMITS_OUT_OF_RANGE -> stringResource(R.string.error_limits_out_of_range)
}

/** Текст ошибки сервисных допусков. */
@Composable
fun clearanceLimitsErrorMessage(error: ClearanceLimitsError): String = when (error) {
    ClearanceLimitsError.NOT_POSITIVE -> stringResource(R.string.error_limits_not_positive)
    ClearanceLimitsError.MIN_ABOVE_MAX -> stringResource(R.string.error_limits_min_above_max)
    ClearanceLimitsError.OUT_OF_RANGE -> stringResource(R.string.error_limits_out_of_range)
}

/**
 * Отрисовка строки ошибки под группой полей.
 *
 * Приватная: снаружи видны только типизированные перегрузки [ErrorText], поэтому
 * экран не может передать сюда произвольный текст и «изобрести» свой вид ошибки
 * рядом с соседними полями — стиль и отступы у всех ошибок одни и те же.
 *
 * @param message готовый текст ошибки или `null`, если показывать нечего.
 */
@Composable
private fun ErrorTextMessage(message: String?, modifier: Modifier = Modifier) {
    if (message == null) return
    Text(
        text = message,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = modifier.padding(start = 4.dp, top = 4.dp),
    )
}

/**
 * Строка ошибки под группой полей.
 *
 * @param error ошибка или `null`, если всё в порядке — тогда ничего не рисуется.
 */
@Composable
fun ErrorText(error: ClearanceLimitsError?, modifier: Modifier = Modifier) {
    ErrorTextMessage(
        message = if (error != null) clearanceLimitsErrorMessage(error) else null,
        modifier = modifier,
    )
}

/**
 * Строка ошибки формы транспорта.
 *
 * @param error ошибка или `null`; при `null` текст не показывается.
 */
@Composable
fun ErrorText(error: VehicleFormError?, modifier: Modifier = Modifier) {
    ErrorTextMessage(
        message = if (error != null) vehicleFormErrorMessage(error) else null,
        modifier = modifier,
    )
}

