package by.jadjer.valveclearance.ui.component

import by.jadjer.valveclearance.ui.common.MAX_MM_INPUT_LENGTH
import by.jadjer.valveclearance.ui.common.formatMillimeters
import by.jadjer.valveclearance.ui.common.toMillimetersOrNull
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Текст замера, набранный на экранной клавиатуре.
 *
 * Вынесен из composable-панели: правила набора — ведущий ноль, единственный
 * разделитель, предел длины — проще проверить тестом, чем на устройстве.
 *
 * @property text то, что видит пользователь; пустая строка — замер не введён.
 */
internal data class ValveEntry(val text: String = "") {

    val isEmpty: Boolean get() = text.isEmpty()

    /** Разобранное значение в миллиметрах; `null`, если набор ещё не число. */
    val valueOrNull: Float? get() = text.toMillimetersOrNull()

    /**
     * Добавляет цифру.
     *
     * Ноль первым символом сразу превращается в «0,»: без разделителя из «0» и «15»
     * получилось бы «015», то есть пятнадцать миллиметров вместо пятнадцати сотых.
     */
    fun digit(digit: Char, separator: Char): ValveEntry = when {
        text.length >= MAX_MM_INPUT_LENGTH || !digit.isDigit() -> this
        text.isEmpty() && digit == '0' -> ValveEntry("0$separator")
        else -> ValveEntry(text + digit)
    }

    /** Ставит десятичный разделитель, если его ещё нет. */
    fun decimal(separator: Char): ValveEntry = when {
        text.length >= MAX_MM_INPUT_LENGTH -> this
        text.isEmpty() -> ValveEntry("0$separator")
        hasSeparator() -> this
        else -> ValveEntry(text + separator)
    }

    /** Стирает последний символ. */
    fun backspace(): ValveEntry = ValveEntry(text.dropLast(1))

    private fun hasSeparator(): Boolean = text.any { it == '.' || it == ',' }

    companion object {
        /**
         * Текст для значения, пришедшего снаружи: с кнопок шага или из черновика.
         *
         * Ноль даёт пустую строку — так удобнее начинать новый замер.
         */
        fun of(value: Float, locale: Locale = Locale.getDefault()): ValveEntry =
            if (value <= 0f) ValveEntry("") else ValveEntry(formatMillimeters(value, locale))

        /** Приглушённый нуль на месте незаполненного значения. */
        fun zeroText(locale: Locale = Locale.getDefault()): String =
            formatMillimeters(0f, locale)
    }
}

/**
 * Сдвигает значение на [step] с округлением до сотых.
 *
 * Без округления шаг 0,01 накапливал бы погрешность Float: 0,15 + 0,01 = 0,15999999.
 */
internal fun Float.stepped(step: Float): Float = ((this + step) * 100f).roundToInt() / 100f
