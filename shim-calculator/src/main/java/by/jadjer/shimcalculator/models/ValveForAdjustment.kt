package by.jadjer.shimcalculator.models

data class ValveForAdjustment(
    val measurement: ValveMeasurement,
    val specification: ValveSpecification,
    val targetClearance: Float,
) {
    /** Размер шайбы, который даст целевой зазор. */
    fun getTargetShimSize(): Float {
        return measurement.shim.size + (measurement.clearance - targetClearance)
    }

    fun getMinClearance(): Float {
        return when (measurement.valveType) {
            ValveType.INTAKE -> specification.intakeMin
            ValveType.EXHAUST -> specification.exhaustMin
        }
    }

    fun getMaxClearance(): Float {
        return when (measurement.valveType) {
            ValveType.INTAKE -> specification.intakeMax
            ValveType.EXHAUST -> specification.exhaustMax
        }
    }

    /**
     * Попадает ли зазор в допуск.
     *
     * Сравнение идёт с допуском [EPSILON]: зазоры и размеры шайб хранятся во `Float`,
     * поэтому «ровно 0.20» после сложения может стать 0.2000001 и без запаса
     * выпасть из диапазона `0.10..0.20`.
     */
    fun isWithinTolerance(clearance: Float): Boolean =
        clearance >= getMinClearance() - EPSILON && clearance <= getMaxClearance() + EPSILON

    private companion object {
        const val EPSILON = 0.0001f
    }
}
