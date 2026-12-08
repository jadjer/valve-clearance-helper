package by.jadjer.valveclearance.domain.model

/**
 * Причина, по которой границы зазора нельзя сохранить.
 *
 * Перечисление вместо `Boolean` нужно, чтобы экран показал пользователю,
 * что именно не так с введёнными числами.
 */
enum class ClearanceLimitsError {
    /** Одно из значений не задано или не больше нуля. */
    NOT_POSITIVE,

    /** Минимум больше максимума. */
    MIN_ABOVE_MAX,

    /** Значение выходит за физически осмысленный диапазон — скорее всего, опечатка. */
    OUT_OF_RANGE,
}

/**
 * Границы зазора для одного типа клапанов.
 *
 * @param min нижняя граница, мм.
 * @param max верхняя граница, мм.
 */
data class ClearanceLimits(val min: Float, val max: Float) {

    val error: ClearanceLimitsError? = when {
        min <= 0f || max <= 0f -> ClearanceLimitsError.NOT_POSITIVE
        min > max -> ClearanceLimitsError.MIN_ABOVE_MAX
        max > MAX_CLEARANCE_MM -> ClearanceLimitsError.OUT_OF_RANGE
        else -> null
    }

    val isValid: Boolean get() = error == null

    companion object {
        /**
         * Верхняя граница правдоподобия для теплового зазора, мм.
         *
         * Реальные допуски лежат в пределах 0,05–0,60 мм; всё, что выше 1 мм,
         * почти всегда означает введённые не те единицы или лишний ноль.
         */
        const val MAX_CLEARANCE_MM: Float = 1.0f
    }
}
