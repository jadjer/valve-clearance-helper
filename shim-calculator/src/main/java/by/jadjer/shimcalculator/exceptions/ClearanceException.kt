package by.jadjer.shimcalculator.exceptions

/**
 * Причина, по которой расчёт невозможен.
 *
 * Перечисление нужно, чтобы UI показал локализованное сообщение,
 * а не английский текст исключения.
 */
enum class ClearanceError {
    /** Не передано ни одного замера. */
    NO_MEASUREMENTS,

    /** Зазор не задан или отрицателен. */
    INVALID_CLEARANCE,

    /** Размер шайбы не задан или отрицателен. */
    INVALID_SHIM,

    /** Допуск впускных клапанов некорректен. */
    INVALID_INTAKE_SPEC,

    /** Допуск выпускных клапанов некорректен. */
    INVALID_EXHAUST_SPEC,

    /** Номера клапанов повторяются. */
    DUPLICATE_VALVE_NUMBERS,
}

/**
 * Ошибка расчёта зазоров.
 *
 * @param error машиночитаемая причина для локализации в UI.
 * @param valveNumber номер клапана, к которому относится ошибка (если применимо).
 */
class ClearanceException(
    val error: ClearanceError,
    val valveNumber: Int? = null,
    message: String = buildMessage(error, valveNumber),
) : Exception(message) {

    private companion object {
        fun buildMessage(error: ClearanceError, valveNumber: Int?): String {
            val suffix = valveNumber?.let { " (valve $it)" }.orEmpty()
            return error.name + suffix
        }
    }
}
