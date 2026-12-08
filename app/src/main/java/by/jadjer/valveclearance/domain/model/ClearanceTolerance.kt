package by.jadjer.valveclearance.domain.model

import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType

/** Оценка замера относительно сервисного допуска. */
enum class ClearanceStatus {
    /** Замер ещё не введён. */
    NOT_MEASURED,

    /** Замер есть, но допуск для этого типа клапана не задан. */
    NO_LIMIT,

    /** Зазор в пределах допуска. */
    WITHIN_TOLERANCE,

    /** Зазор вне допуска — требуется регулировка. */
    OUT_OF_TOLERANCE,
}

/**
 * Допустимый диапазон зазора для клапанов указанного типа.
 *
 * @return диапазон `min..max` или `null`, если допуск не задан (например, оба значения равны нулю).
 */
fun ValveSpecification.toleranceFor(valveType: ValveType): ClosedFloatingPointRange<Float>? {
    val min = if (valveType == ValveType.INTAKE) intakeMin else exhaustMin
    val max = if (valveType == ValveType.INTAKE) intakeMax else exhaustMax
    return if (max > min && max > 0f) min..max else null
}

/**
 * Сравнивает измеренный зазор с сервисным допуском.
 *
 * @param valveType тип клапана, для которого берётся допуск.
 * @param clearance измеренный зазор в мм.
 * @param specification сервисные допуски двигателя.
 */
fun clearanceStatus(
    valveType: ValveType,
    clearance: Float,
    specification: ValveSpecification,
): ClearanceStatus {
    if (clearance <= 0f) return ClearanceStatus.NOT_MEASURED
    val tolerance = specification.toleranceFor(valveType) ?: return ClearanceStatus.NO_LIMIT
    // Допуск сравниваем с запасом: во Float «ровно 0.20» после сложения
    // может стать 0.2000001 и без запаса выпасть из диапазона 0.10..0.20.
    return if (clearance >= tolerance.start - TOLERANCE_EPSILON &&
        clearance <= tolerance.endInclusive + TOLERANCE_EPSILON
    ) {
        ClearanceStatus.WITHIN_TOLERANCE
    } else {
        ClearanceStatus.OUT_OF_TOLERANCE
    }
}

/** Оценка конкретного замера относительно сервисного допуска. */
fun ValveMeasurement.statusIn(specification: ValveSpecification): ClearanceStatus =
    clearanceStatus(valveType, clearance, specification)

/**
 * Все замеры укладываются в заводской диапазон — регулировка не требуется.
 *
 * Пустой список означает «мерить ещё нечего», а не «всё в норме», поэтому
 * он не считается попаданием в диапазон: этап шайб за пропуском не спрячется.
 */
fun List<ValveMeasurement>.allWithinTolerance(specification: ValveSpecification): Boolean =
    isNotEmpty() && all { it.statusIn(specification) == ClearanceStatus.WITHIN_TOLERANCE }

/** Запас сравнения зазоров и допусков, мм. */
private const val TOLERANCE_EPSILON = 0.0001f
