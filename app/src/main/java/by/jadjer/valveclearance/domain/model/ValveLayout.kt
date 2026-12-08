package by.jadjer.valveclearance.domain.model

import by.jadjer.shimcalculator.models.ValveType

/**
 * Расположение одного клапана в двигателе.
 *
 * @property valveNumber сквозной номер клапана — тот же, что в
 * [by.jadjer.shimcalculator.models.ValveMeasurement].
 * @property valveType впускной или выпускной клапан.
 * @property cylinderNumber номер цилиндра, начиная с 1.
 * @property indexInCylinder порядковый номер клапана этого типа внутри цилиндра, начиная с 0.
 */
data class ValveSlot(
    val valveNumber: Int,
    val valveType: ValveType,
    val cylinderNumber: Int,
    val indexInCylinder: Int,
)

/**
 * Строит раскладку клапанов по цилиндрам.
 *
 * Порядок нумерации совпадает с тем, как клапаны создаёт репозиторий
 * ([by.jadjer.valveclearance.data.repository.ValveClearanceRepositoryImpl]):
 * сначала идут все впускные клапаны (цилиндр за цилиндром), затем все выпускные.
 *
 * @param cylinders количество цилиндров.
 * @param intakePerCylinder количество впускных клапанов на цилиндр.
 * @param exhaustPerCylinder количество выпускных клапанов на цилиндр.
 */
fun buildValveLayout(
    cylinders: Int,
    intakePerCylinder: Int,
    exhaustPerCylinder: Int,
): List<ValveSlot> {
    if (cylinders <= 0) return emptyList()

    val intake = intakePerCylinder.coerceAtLeast(0)
    val exhaust = exhaustPerCylinder.coerceAtLeast(0)

    val intakeSlots = buildList {
        for (cylinder in 1..cylinders) {
            for (index in 0 until intake) {
                add(
                    ValveSlot(
                        valveNumber = (cylinder - 1) * intake + index + 1,
                        valveType = ValveType.INTAKE,
                        cylinderNumber = cylinder,
                        indexInCylinder = index,
                    ),
                )
            }
        }
    }

    val exhaustOffset = cylinders * intake

    val exhaustSlots = buildList {
        for (cylinder in 1..cylinders) {
            for (index in 0 until exhaust) {
                add(
                    ValveSlot(
                        valveNumber = exhaustOffset + (cylinder - 1) * exhaust + index + 1,
                        valveType = ValveType.EXHAUST,
                        cylinderNumber = cylinder,
                        indexInCylinder = index,
                    ),
                )
            }
        }
    }

    return intakeSlots + exhaustSlots
}
