package by.jadjer.valveclearance.ui.component.vehicle

import by.jadjer.valveclearance.domain.model.Vehicle

/**
 * Название транспорта для интерфейса: «марка + модель» через пробел.
 *
 * Одна сборка на все места (карточка списка и заголовок истории): если марку
 * и модель когда-нибудь понадобится показывать иначе, это меняется здесь,
 * а не в каждом экране по отдельности.
 */
val Vehicle.displayName: String
    get() = "$brand $model"

/**
 * Техническая строка под названием: год, число цилиндров и клапаны на цилиндр.
 *
 * Клапаны на цилиндр одинаковы у всех цилиндров, поэтому берётся первый. У пустого
 * списка цилиндров таких данных нет — подставляем `0`, чтобы строка всё равно
 * читалась как «год • 0 × 0+0», а не падала на `first()`.
 */
fun Vehicle.engineSummary(): String {
    val firstCylinder = engine.cylinders.firstOrNull()
    val intake = firstCylinder?.intakePerCylinder ?: 0
    val exhaust = firstCylinder?.exhaustPerCylinder ?: 0
    return "$year • ${engine.cylinders.size} × $intake+$exhaust"
}
