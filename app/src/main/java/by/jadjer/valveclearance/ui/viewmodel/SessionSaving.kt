package by.jadjer.valveclearance.ui.viewmodel

import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.valveclearance.domain.repository.VehicleRepository
import by.jadjer.valveclearance.ui.navigation.NO_SESSION_ID

/** Транспорт, к которому пишется измерение, не найден в базе. */
internal class VehicleMissingException : Exception()

/**
 * Пишет завершённое измерение в историю транспорта.
 *
 * Измерение, начатое с транспорта, уже лежит в базе черновиком: его дописываем,
 * а не создаём вторую запись.
 *
 * @return идентификатор сохранённой сессии.
 * @throws VehicleMissingException если транспорта уже нет в базе.
 */
internal suspend fun VehicleRepository.saveCompletedSession(
    vehicleId: Long,
    sessionId: Long,
    measurements: List<ValveMeasurement>,
): Long {
    val vehicle = getVehicleById(vehicleId) ?: throw VehicleMissingException()

    return if (sessionId != NO_SESSION_ID) {
        completeSession(sessionId, vehicle, measurements)
        sessionId
    } else {
        saveMeasurementSession(vehicle, measurements)
    }
}

/**
 * Закрывает измерение, уложившееся в заводской диапазон: регулировка не требуется.
 *
 * @return идентификатор сохранённой записи.
 * @throws VehicleMissingException если транспорта уже нет в базе.
 */
internal suspend fun VehicleRepository.saveWithinTolerance(
    vehicleId: Long,
    sessionId: Long,
    measurements: List<ValveMeasurement>,
): Long {
    val vehicle = getVehicleById(vehicleId) ?: throw VehicleMissingException()

    return saveWithoutAdjustment(
        vehicle = vehicle,
        sessionId = sessionId.takeIf { it != NO_SESSION_ID },
        readings = measurements,
    )
}
