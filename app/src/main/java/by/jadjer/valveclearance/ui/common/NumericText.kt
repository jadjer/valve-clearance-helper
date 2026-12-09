package by.jadjer.valveclearance.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.text.NumberFormat
import java.util.Locale

/**
 * Предел длины ввода в миллиметрах: «10,125» — это 6 символов.
 *
 * Лимит один на все места ввода: и на поле формы, и на экранную клавиатуру панели
 * замера. Пока их было два, поле и клавиатура расходились в поведении на шестом
 * символе. Больше шести символов не нужно: 10 мм с тремя знаками — предел зазора.
 */
const val MAX_MM_INPUT_LENGTH = 6

/**
 * Оставляет в строке только то, из чего может получиться число в миллиметрах.
 *
 * Нужна потому, что текст приходит не только с экранной клавиатуры: пользователь
 * может вставить «2.5 мм» из буфера или набрать букву на физической клавиатуре.
 * Длина обрезается тем же [MAX_MM_INPUT_LENGTH], что и при наборе цифр по одной.
 */
fun String.filterMmInput(): String =
    filter(::isMmInputChar).take(MAX_MM_INPUT_LENGTH)

/** Символ, из которого может получиться число в миллиметрах. */
private fun isMmInputChar(char: Char): Boolean = char.isDigit() || char == '.' || char == ','

/**
 * Разбирает набранный текст в миллиметры.
 *
 * Разделитель принимается и точкой, и запятой: на экранной клавиатуре в русской
 * раскладке выходит запятая, а значения из истории и черновиков приходят с точкой.
 *
 * @return значение в миллиметрах или `null`, если набор ещё не число.
 */
fun String.toMillimetersOrNull(): Float? =
    trim().replace(',', '.').toFloatOrNull()

/**
 * Форматирует миллиметры для показа: от двух до трёх знаков после разделителя.
 *
 * Шаг ассортимента шайб — 0,025 мм, поэтому формат «%.2f» превращал 2,525 в 2,53:
 * механик брал из лотка не ту шайбу. Два знака остаются у «ровных» размеров (2,50),
 * третий появляется только когда он значащий. Разделитель берётся из локали,
 * а группы разрядов отключены — эти числа никогда не бывают четырёхзначными.
 *
 * @param locale локаль, из которой берётся десятичный разделитель.
 */
fun formatMillimeters(value: Float, locale: Locale = Locale.getDefault()): String =
    NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 3
        isGroupingUsed = false
    }.format(value.toDouble())

/**
 * То же, что [formatMillimeters], но с запоминанием между рекомпозициями.
 *
 * В списках работ и на схеме цилиндра строку пересчитывали бы на каждый кадр,
 * а [formatMillimeters] создаёт `NumberFormat` при каждом вызове.
 */
@Composable
fun millimetersText(value: Float): String {
    val locale = Locale.getDefault()
    return remember(value, locale) { formatMillimeters(value, locale) }
}
