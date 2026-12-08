package by.jadjer.shimcalculator.models

/**
 * Сервисные допуски двигателя и ассортимент шайб.
 *
 * @property intakeMin нижняя граница зазора впускных клапанов, мм.
 * @property intakeMax верхняя граница зазора впускных клапанов, мм.
 * @property exhaustMin нижняя граница зазора выпускных клапанов, мм.
 * @property exhaustMax верхняя граница зазора выпускных клапанов, мм.
 * @property shimMin минимальный размер шайбы, который реально существует, мм.
 * @property shimMax максимальный размер шайбы, который реально существует, мм.
 */
data class ValveSpecification(
    val intakeMin: Float,
    val intakeMax: Float,
    val exhaustMin: Float,
    val exhaustMax: Float,
    val shimMin: Float = DEFAULT_SHIM_MIN,
    val shimMax: Float = DEFAULT_SHIM_MAX,
) {

    /** Диапазон размеров шайб, доступных для заказа. */
    val shimRange: ClosedFloatingPointRange<Float> get() = shimMin..shimMax

    companion object {
        /** Шаг размеров шайб: 0,025 мм. */
        const val SHIM_STEP: Float = 0.025f

        /** Типовой минимальный размер шайбы, мм. */
        const val DEFAULT_SHIM_MIN: Float = 1.20f

        /** Типовой максимальный размер шайбы, мм. */
        const val DEFAULT_SHIM_MAX: Float = 3.30f
    }
}
