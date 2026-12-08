package by.jadjer.valveclearance.ui.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * Правила набора значения на экранной клавиатуре.
 *
 * Панель ввода не имеет текстового поля, поэтому весь разбор ввода живёт здесь:
 * ошибка в правилах набора означала бы неверный замер, а не просто неудобный ввод.
 */
class ValveEntryTest {

    private val separator = ','

    private fun ValveEntry.type(vararg chars: Char): ValveEntry =
        chars.fold(this) { entry, char ->
            if (char == separator) entry.decimal(separator) else entry.digit(char, separator)
        }

    @Test
    fun `leading zero turns into decimal so ten hundredths stays ten hundredths`() {
        val entry = ValveEntry().type('0', '1', '5')

        assertEquals("0,15", entry.text)
        assertEquals(0.15f, entry.valueOrNull!!, 0f)
    }

    @Test
    fun `decimal separator can start the entry`() {
        val entry = ValveEntry().decimal(separator).type('2', '5')

        assertEquals("0,25", entry.text)
        assertEquals(0.25f, entry.valueOrNull!!, 0f)
    }

    @Test
    fun `second separator is ignored`() {
        val entry = ValveEntry().type('2', ',', '4', ',')

        assertEquals("2,4", entry.text)
    }

    @Test
    fun `dot as separator is not duplicated either`() {
        val entry = ValveEntry("2.4").decimal(separator)

        assertEquals("2.4", entry.text)
    }

    @Test
    fun `entry length is limited`() {
        val entry = ValveEntry().type('1', '2', ',', '3', '4', '5', '6', '7')

        assertTrue("Длина ввода: ${entry.text}", entry.text.length <= 6)
    }

    @Test
    fun `non digit characters are ignored`() {
        assertEquals(ValveEntry("2,4"), ValveEntry("2,4").digit('x', separator))
    }

    @Test
    fun `backspace removes one character at a time`() {
        val entry = ValveEntry("0,15").backspace()

        assertEquals("0,1", entry.text)
        assertEquals(0.1f, entry.valueOrNull!!, 0f)
    }

    @Test
    fun `empty entry is not a value`() {
        assertNull(ValveEntry().valueOrNull)
    }

    @Test
    fun `unfinished entry reads as zero so the stage stays incomplete`() {
        assertEquals(0f, ValveEntry("0,").valueOrNull!!, 0f)
    }

    @Test
    fun `zero value gives empty text`() {
        assertEquals("", ValveEntry.of(0f, Locale.US).text)
    }

    @Test
    fun `external value is formatted with the locale separator`() {
        assertEquals("0.15", ValveEntry.of(0.15f, Locale.US).text)
        assertEquals("0,15", ValveEntry.of(0.15f, Locale.GERMANY).text)
    }

    @Test
    fun `step does not accumulate float error`() {
        assertEquals(0.16f, 0.15f.stepped(0.01f), 0f)
        assertEquals(0.14f, 0.15f.stepped(-0.01f), 0f)
        assertEquals(2.45f, 2.44f.stepped(0.01f), 0f)
        assertEquals(2.44f, 2.45f.stepped(-0.01f), 0f)
    }
}
