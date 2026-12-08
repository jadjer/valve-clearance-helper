package by.jadjer.valveclearance.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

/**
 * Единственное место, где живут правила чисел в миллиметрах.
 *
 * Тест держит главное расхождение, из-за которого он и появился: формат «%.2f»
 * превращал шаг ассортимента 2,525 в 2,53, и механик брал не ту шайбу.
 */
class NumericTextTest {

    private val comma = Locale.GERMANY
    private val dot = Locale.US

    @Test
    fun `millimeters keep two digits for round sizes`() {
        assertEquals("2,45", formatMillimeters(2.45f, comma))
        assertEquals("2,50", formatMillimeters(2.5f, comma))
        assertEquals("0,15", formatMillimeters(0.15f, comma))
    }

    @Test
    fun `millimeters keep three digits when the third one matters`() {
        assertEquals("2,525", formatMillimeters(2.525f, comma))
        assertEquals("0,025", formatMillimeters(0.025f, comma))
    }

    @Test
    fun `separator comes from the locale`() {
        assertEquals("2.525", formatMillimeters(2.525f, dot))
        assertEquals("2,525", formatMillimeters(2.525f, comma))
    }

    @Test
    fun `thousands grouping is off`() {
        assertEquals("1234.50", formatMillimeters(1234.5f, dot))
    }

    @Test
    fun `comma and dot are both accepted`() {
        assertEquals(2.5f, "2,5".toMillimetersOrNull()!!, 0f)
        assertEquals(2.5f, "2.5".toMillimetersOrNull()!!, 0f)
        assertEquals(2.525f, " 2,525 ".toMillimetersOrNull()!!, 0f)
    }

    @Test
    fun `unfinished value reads as number`() {
        assertEquals(0f, "0,".toMillimetersOrNull()!!, 0f)
    }

    @Test
    fun `empty string is not a value`() {
        assertNull("".toMillimetersOrNull())
        assertNull("   ".toMillimetersOrNull())
    }

    @Test
    fun `garbage is not a value`() {
        assertNull("abc".toMillimetersOrNull())
        assertNull(",".toMillimetersOrNull())
    }

    @Test
    fun `input keeps only digits and separators`() {
        assertEquals("2,5", "2,5".filterMmInput())
        assertEquals("2.5", "2.5 мм".filterMmInput())
        assertEquals("10125", "1a0b1c2d5".filterMmInput())
    }

    @Test
    fun `input length is limited to six characters`() {
        assertEquals(MAX_MM_INPUT_LENGTH, "10,125".length)
        assertEquals("10,125", "10,125".filterMmInput())
        assertEquals("10,125", "10,1256".filterMmInput())
    }

    @Test
    fun `empty input stays empty`() {
        assertEquals("", "".filterMmInput())
        assertEquals("", "мм".filterMmInput())
    }
}
