package by.jadjer.valveclearance.domain.model

import by.jadjer.shimcalculator.models.ValveSpecification

/**
 * @property lastCheckTimestamp время последней проверки зазоров в миллисекундах,
 * `0` — зазоры ещё не проверялись.
 */
data class Vehicle(
    val id: Long = 0,
    val brand: String,
    val model: String,
    val year: Int,
    val engine: Engine,
    val specification: ValveSpecification,
    val lastCheckTimestamp: Long = 0,
)
