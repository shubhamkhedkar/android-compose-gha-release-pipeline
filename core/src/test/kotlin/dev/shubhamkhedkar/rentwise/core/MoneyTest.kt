package dev.shubhamkhedkar.rentwise.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MoneyTest {
    @Test
    fun `formats small amounts without grouping`() {
        assertEquals("₹0.00", Money.ZERO.formatInr())
        assertEquals("₹5.07", Money(507).formatInr())
        assertEquals("₹999.99", Money(99_999).formatInr())
    }

    @Test
    fun `formats lakhs and crores with Indian grouping`() {
        assertEquals("₹1,000.00", Money.rupees(1_000).formatInr())
        assertEquals("₹1,23,456.78", Money(12_345_678).formatInr())
        assertEquals("₹12,34,56,789.00", Money.rupees(123_456_789).formatInr())
    }

    @Test
    fun `formats negative amounts with a leading sign`() {
        assertEquals("-₹1,500.50", Money(-150_050).toString())
    }

    @Test
    fun `arithmetic operators keep paise exact`() {
        val total = Money(10) + Money(20) - Money(5)
        assertEquals(Money(25), total)
        assertEquals(Money(75), Money(25) * 3)
    }

    @Test
    fun `percentOf rounds half up to the paisa`() {
        // 18 % of ₹0.25 = 4.5 paise -> 5 paise
        assertEquals(Money(5), Money(25).percentOf(1_800))
        // 18 % of ₹0.24 = 4.32 paise -> 4 paise
        assertEquals(Money(4), Money(24).percentOf(1_800))
        assertEquals(Money(-5), Money(-25).percentOf(1_800))
    }

    @Test
    fun `percentOf rejects negative rates`() {
        assertFailsWith<IllegalArgumentException> { Money(100).percentOf(-1) }
    }

    @Test
    fun `overflow is detected instead of wrapping`() {
        assertFailsWith<ArithmeticException> { Money(Long.MAX_VALUE) + Money(1) }
        assertFailsWith<ArithmeticException> { Money(Long.MIN_VALUE) - Money(1) }
        assertFailsWith<ArithmeticException> { Money(Long.MAX_VALUE) * 2 }
    }

    @Test
    fun `money values are ordered by paise`() {
        assertTrue(Money(1) > Money.ZERO)
        assertEquals(listOf(Money(1), Money(2), Money(3)), listOf(Money(3), Money(1), Money(2)).sorted())
    }
}
