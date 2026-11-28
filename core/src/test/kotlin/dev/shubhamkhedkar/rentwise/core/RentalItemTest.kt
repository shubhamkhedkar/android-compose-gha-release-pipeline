package dev.shubhamkhedkar.rentwise.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RentalItemTest {
    @Test
    fun `catalogue skus are unique and items are valid`() {
        val skus = SampleCatalog.items.map { it.sku }
        assertEquals(skus.size, skus.toSet().size)
        assertTrue(SampleCatalog.items.all { it.dailyRate > Money.ZERO })
    }

    @Test
    fun `bySku finds known items and returns null otherwise`() {
        assertEquals("Temple jhumka earrings", SampleCatalog.bySku("TMP-014")?.name)
        assertNull(SampleCatalog.bySku("does-not-exist"))
    }

    @Test
    fun `item validation rejects bad data`() {
        assertFailsWith<IllegalArgumentException> { RentalItem(" ", "x", Money(1), Money.ZERO) }
        assertFailsWith<IllegalArgumentException> { RentalItem("a", "", Money(1), Money.ZERO) }
        assertFailsWith<IllegalArgumentException> { RentalItem("a", "x", Money.ZERO, Money.ZERO) }
        assertFailsWith<IllegalArgumentException> { RentalItem("a", "x", Money(1), Money(-1)) }
    }
}
