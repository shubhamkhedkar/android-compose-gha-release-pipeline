package dev.shubhamkhedkar.rentwise.core

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class QuoteCalculatorTest {
    private val necklace = RentalItem("KND-001", "Kundan set", Money.rupees(1_800), Money.rupees(15_000))
    private val calculator = QuoteCalculator()

    private fun success(result: QuoteResult): Quote = assertIs<QuoteResult.Success>(result).quote

    @Test
    fun `short rental has no discount and 18 percent GST`() {
        val quote = success(calculator.quote(necklace, quantity = 1, days = 2))
        assertEquals(Money.rupees(3_600), quote.rentalCharge)
        assertEquals(Money.ZERO, quote.discount)
        assertEquals(Money.rupees(648), quote.tax)
        assertEquals(Money.rupees(15_000), quote.deposit)
        assertEquals(Money.rupees(19_248), quote.payableNow)
        assertEquals(Money.rupees(15_000), quote.refundOnReturn)
    }

    @Test
    fun `three day rental earns ten percent discount`() {
        val quote = success(calculator.quote(necklace, quantity = 1, days = 3))
        assertEquals(Money.rupees(5_400), quote.rentalCharge)
        assertEquals(Money.rupees(540), quote.discount)
        assertEquals(Money.rupees(4_860), quote.taxableAmount)
        assertEquals(Money(87_480), quote.tax)
    }

    @Test
    fun `week long rental takes the highest matching discount`() {
        val quote = success(calculator.quote(necklace, quantity = 2, days = 7))
        assertEquals(Money.rupees(25_200), quote.rentalCharge)
        assertEquals(Money.rupees(3_780), quote.discount)
        assertEquals(Money.rupees(30_000), quote.deposit)
    }

    @Test
    fun `invalid inputs are rejected with a reason`() {
        assertEquals(
            QuoteResult.Rejected(RejectionReason.INVALID_DAYS),
            calculator.quote(necklace, 1, days = 0),
        )
        assertEquals(
            QuoteResult.Rejected(RejectionReason.TOO_MANY_DAYS),
            calculator.quote(necklace, 1, days = 31),
        )
        assertEquals(
            QuoteResult.Rejected(RejectionReason.INVALID_QUANTITY),
            calculator.quote(necklace, 0, days = 1),
        )
        assertEquals(
            QuoteResult.Rejected(RejectionReason.INVALID_QUANTITY),
            calculator.quote(necklace, 6, days = 1),
        )
    }

    @Test
    fun `date based quote counts same day as one day`() {
        val day = LocalDate.of(2026, 12, 1)
        assertEquals(1, success(calculator.quote(necklace, 1, day, day)).days)
        assertEquals(4, success(calculator.quote(necklace, 1, day, day.plusDays(4))).days)
    }

    @Test
    fun `date based quote rejects reversed and overly long ranges`() {
        val day = LocalDate.of(2026, 12, 10)
        assertEquals(
            QuoteResult.Rejected(RejectionReason.RETURN_BEFORE_PICKUP),
            calculator.quote(necklace, 1, day, day.minusDays(1)),
        )
        assertEquals(
            QuoteResult.Rejected(RejectionReason.TOO_MANY_DAYS),
            calculator.quote(necklace, 1, day, day.plusYears(200)),
        )
    }

    @Test
    fun `late return fee is one and a half times the daily rate`() {
        assertEquals(Money.rupees(5_400), calculator.lateReturnFee(necklace, quantity = 1, daysLate = 2))
        assertEquals(Money.ZERO, calculator.lateReturnFee(necklace, quantity = 3, daysLate = 0))
        assertFailsWith<IllegalArgumentException> { calculator.lateReturnFee(necklace, 1, -1) }
        assertFailsWith<IllegalArgumentException> { calculator.lateReturnFee(necklace, 0, 1) }
    }

    @Test
    fun `custom policy changes tax and discounts`() {
        val policy = PricingPolicy(taxRateBps = 500, durationDiscounts = emptyList())
        val quote = success(QuoteCalculator(policy).quote(necklace, 1, days = 10))
        assertEquals(Money.ZERO, quote.discount)
        assertEquals(Money.rupees(900), quote.tax)
        assertEquals(0, policy.discountBpsFor(100))
    }

    @Test
    fun `policy validation rejects nonsense configuration`() {
        assertFailsWith<IllegalArgumentException> { PricingPolicy(taxRateBps = -1) }
        assertFailsWith<IllegalArgumentException> { PricingPolicy(maxRentalDays = 0) }
        assertFailsWith<IllegalArgumentException> { PricingPolicy(maxQuantity = 0) }
        assertFailsWith<IllegalArgumentException> { PricingPolicy(lateFeeMultiplierBps = -1) }
        assertFailsWith<IllegalArgumentException> { DurationDiscount(minDays = 0, discountBps = 1) }
        assertFailsWith<IllegalArgumentException> { DurationDiscount(minDays = 1, discountBps = 10_001) }
    }
}
