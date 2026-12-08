package by.jadjer.valveclearance.data.mapper

import by.jadjer.shimcalculator.models.Shim
import by.jadjer.shimcalculator.models.ValveMeasurement
import by.jadjer.shimcalculator.models.ValveSpecification
import by.jadjer.shimcalculator.models.ValveType
import by.jadjer.valveclearance.data.local.entity.MeasurementSessionEntity
import by.jadjer.valveclearance.data.local.entity.ValveMeasurementEntity
import by.jadjer.valveclearance.data.local.entity.VehicleEntity
import by.jadjer.valveclearance.domain.model.Cylinder
import by.jadjer.valveclearance.domain.model.Engine
import by.jadjer.valveclearance.domain.model.Vehicle
import by.jadjer.valveclearance.domain.repository.MeasurementSession
import by.jadjer.valveclearance.domain.repository.MeasurementStage
import by.jadjer.valveclearance.domain.repository.SessionStatus

fun VehicleEntity.toDomainModel(): Vehicle {
    return Vehicle(
        id = id,
        brand = brand,
        model = model,
        year = year,
        engine = Engine(List(cylindersCount) { Cylinder(intakePerCylinder, exhaustPerCylinder) }),
        specification = ValveSpecification(intakeMin, intakeMax, exhaustMin, exhaustMax),
        lastCheckTimestamp = lastCheckTimestamp,
    )
}

fun Vehicle.toEntity(): VehicleEntity {
    val cylinder = engine.cylinders.firstOrNull()
    return VehicleEntity(
        id = id,
        brand = brand,
        model = model,
        year = year,
        cylindersCount = engine.cylinders.size,
        intakePerCylinder = cylinder?.intakePerCylinder ?: 0,
        exhaustPerCylinder = cylinder?.exhaustPerCylinder ?: 0,
        intakeMin = specification.intakeMin,
        intakeMax = specification.intakeMax,
        exhaustMin = specification.exhaustMin,
        exhaustMax = specification.exhaustMax,
        lastCheckTimestamp = lastCheckTimestamp,
    )
}

fun ValveMeasurementEntity.toDomainModel(): ValveMeasurement {
    return ValveMeasurement(
        valveNumber = valveNumber,
        valveType = ValveType.valueOf(valveType),
        clearance = clearance,
        shim = Shim(valveNumber, shimSize),
    )
}

fun ValveMeasurement.toEntity(sessionId: Long): ValveMeasurementEntity {
    return ValveMeasurementEntity(
        sessionId = sessionId,
        valveNumber = valveNumber,
        valveType = valveType.name,
        clearance = clearance,
        shimSize = shim.size,
    )
}

fun MeasurementSessionEntity.toDomainModel(): MeasurementSession {
    return MeasurementSession(
        id = id,
        vehicleId = vehicleId,
        timestamp = timestamp,
        status = enumValueOrDefault(status, SessionStatus.COMPLETED),
        stage = enumValueOrDefault(stage, MeasurementStage.SHIMS),
    )
}

/**
 * Разбирает значение enum из БД, не падая на данных из будущих версий.
 *
 * Строка в колонке могла быть записана другой версией приложения: неизвестное
 * значение безопаснее свести к значению по умолчанию, чем уронить экран истории.
 */
private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String, default: T): T =
    enumValues<T>().firstOrNull { it.name == value } ?: default
