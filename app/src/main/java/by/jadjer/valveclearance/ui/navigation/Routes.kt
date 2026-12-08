package by.jadjer.valveclearance.ui.navigation

import kotlinx.serialization.Serializable

/** Значение «транспорт не выбран» для экранов, которые работают и без сохранённого транспорта. */
const val NO_VEHICLE_ID: Long = -1L

/** Значение «измерение ещё не сохранено как черновик». */
const val NO_SESSION_ID: Long = -1L

/** Список сохранённого транспорта — стартовый экран. */
@Serializable
data object VehicleListRoute

/** Добавление (`vehicleId == NO_VEHICLE_ID`) или редактирование транспорта. */
@Serializable
data class VehicleFormRoute(val vehicleId: Long = NO_VEHICLE_ID)

/** История измерений конкретного транспорта. */
@Serializable
data class VehicleHistoryRoute(val vehicleId: Long)

/** Вводный экран быстрого расчёта без сохранения транспорта. */
@Serializable
data object WelcomeRoute

/** Параметры двигателя. */
@Serializable
data object EngineParamsRoute

/** Сервисные допуски. */
@Serializable
data object ServiceLimitsRoute

/**
 * Этап 1: замер зазоров щупом на собранном двигателе.
 *
 * @param sessionId черновик, который продолжает пользователь; [NO_SESSION_ID] — новое измерение.
 */
@Serializable
data class ClearancesRoute(
    val vehicleId: Long = NO_VEHICLE_ID,
    val sessionId: Long = NO_SESSION_ID,
)

/** Этап 2: замер толщины шайб после разборки. */
@Serializable
data class ShimsRoute(
    val vehicleId: Long = NO_VEHICLE_ID,
    val sessionId: Long = NO_SESSION_ID,
)

/** Инструкции по регулировке. */
@Serializable
data class ResultsRoute(
    val vehicleId: Long = NO_VEHICLE_ID,
    val sessionId: Long = NO_SESSION_ID,
)
