package by.jadjer.shimcalculator

import by.jadjer.shimcalculator.exceptions.ClearanceError
import by.jadjer.shimcalculator.exceptions.ClearanceException
import by.jadjer.shimcalculator.models.Instruction
import by.jadjer.shimcalculator.models.ValveForAdjustment
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType

/**
 * Точка входа расчёта: проверяет входные данные и подбирает шайбы.
 *
 * @throws ClearanceException если замеры или допуски некорректны;
 * причина доступна в [ClearanceException.error].
 */
class ClearanceCalculator {

    private val optimizer = ShimOptimizer()

    fun calculateSolutions(
        valveMeasurements: List<ValveMeasurement>,
        valveSpecification: ValveSpecification,
    ): List<Instruction> {
        validateInput(valveMeasurements, valveSpecification)

        val valves = getValvesForAdjustment(valveMeasurements, valveSpecification)

        return optimizer.adjustValves(valves)
    }

    private fun validateInput(
        valveMeasurements: List<ValveMeasurement>,
        valveSpecification: ValveSpecification,
    ) {
        if (valveMeasurements.isEmpty()) {
            throw ClearanceException(ClearanceError.NO_MEASUREMENTS)
        }

        valveMeasurements.forEach { measurement ->
            if (measurement.clearance <= 0f) {
                throw ClearanceException(
                    ClearanceError.INVALID_CLEARANCE,
                    measurement.valveNumber,
                )
            }
            if (measurement.shim.size <= 0f) {
                throw ClearanceException(
                    ClearanceError.INVALID_SHIM,
                    measurement.valveNumber,
                )
            }
        }

        with(valveSpecification) {
            if (intakeMin <= 0f || intakeMax <= 0f || intakeMin > intakeMax) {
                throw ClearanceException(ClearanceError.INVALID_INTAKE_SPEC)
            }
            if (exhaustMin <= 0f || exhaustMax <= 0f || exhaustMin > exhaustMax) {
                throw ClearanceException(ClearanceError.INVALID_EXHAUST_SPEC)
            }
        }
    }

    private fun getValvesForAdjustment(
        valveMeasurements: List<ValveMeasurement>,
        valveSpecification: ValveSpecification,
    ): List<ValveForAdjustment> = valveMeasurements.map { valveMeasurement ->
        val valveTargetClearance = when (valveMeasurement.valveType) {
            ValveType.INTAKE ->
                (valveSpecification.intakeMin + valveSpecification.intakeMax) / 2f

            ValveType.EXHAUST ->
                (valveSpecification.exhaustMin + valveSpecification.exhaustMax) / 2f
        }

        ValveForAdjustment(
            measurement = valveMeasurement,
            specification = valveSpecification,
            targetClearance = valveTargetClearance,
        )
    }
}
