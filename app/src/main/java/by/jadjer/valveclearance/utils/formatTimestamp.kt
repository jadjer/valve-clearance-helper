package by.jadjer.valveclearance.utils

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Форматирует метку времени в кратком локализованном виде.
 *
 * Используется `java.time` вместо `SimpleDateFormat`: форматтер потокобезопасен
 * и учитывает порядок элементов, принятый в языке устройства, а не жёсткий
 * шаблон `dd.MM.yyyy HH:mm`.
 */
fun formatTimestamp(timestamp: Long): String =
    formatter().format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()))

/** Кэш последнего форматтера: список истории вызывает функцию на каждый элемент. */
@Volatile
private var cachedFormatter: DateTimeFormatter? = null

@Volatile
private var cachedLocale: Locale? = null

private fun formatter(): DateTimeFormatter {
    val locale = Locale.getDefault()
    cachedFormatter?.let { if (cachedLocale == locale) return it }

    return DateTimeFormatter
        .ofLocalizedDateTime(FormatStyle.SHORT)
        .withLocale(locale)
        .also {
            cachedFormatter = it
            cachedLocale = locale
        }
}
