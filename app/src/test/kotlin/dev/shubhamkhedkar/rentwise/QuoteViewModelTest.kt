package dev.shubhamkhedkar.rentwise

import dev.shubhamkhedkar.rentwise.core.Money
import dev.shubhamkhedkar.rentwise.core.PricingPolicy
import dev.shubhamkhedkar.rentwise.core.RentalItem
import dev.shubhamkhedkar.rentwise.core.SampleCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class QuoteViewModelTest {
    private val earrings = RentalItem("E-1", "Earrings", Money.rupees(400), Money.rupees(2_000))
    private val necklace = RentalItem("N-1", "Necklace", Money.rupees(1_000), Money.rupees(10_000))

    private fun viewModel() =
        QuoteViewModel(
            catalog = listOf(earrings, necklace),
            policy = PricingPolicy(maxRentalDays = 10, maxQuantity = 3),
        )

    @Test
    fun `starts with the first catalogue item for one day`() {
        val state = viewModel().state.value
        assertEquals(earrings, state.selected)
        assertEquals(1, state.days)
        assertEquals(1, state.quantity)
        assertEquals(Money.rupees(400), state.quote?.rentalCharge)
        assertNull(state.error)
    }

    @Test
    fun `selecting an item recalculates the quote`() {
        val vm = viewModel()
        vm.selectItem("N-1")
        assertEquals(necklace, vm.state.value.selected)
        assertEquals(
            Money.rupees(10_000),
            vm.state.value.quote
                ?.deposit,
        )
    }

    @Test
    fun `unknown sku is ignored`() {
        val vm = viewModel()
        vm.selectItem("missing")
        assertEquals(earrings, vm.state.value.selected)
    }

    @Test
    fun `days are clamped to the policy range`() {
        val vm = viewModel()
        vm.changeDays(-5)
        assertEquals(1, vm.state.value.days)
        vm.changeDays(50)
        assertEquals(10, vm.state.value.days)
        val quote = assertNotNull(vm.state.value.quote)
        assertEquals(Money.rupees(4_000), quote.rentalCharge)
        assertEquals(Money.rupees(600), quote.discount)
    }

    @Test
    fun `quantity is clamped and multiplies the deposit`() {
        val vm = viewModel()
        vm.changeQuantity(2)
        assertEquals(
            Money.rupees(6_000),
            vm.state.value.quote
                ?.deposit,
        )
        vm.changeQuantity(10)
        assertEquals(3, vm.state.value.quantity)
        vm.changeQuantity(-10)
        assertEquals(1, vm.state.value.quantity)
    }

    @Test
    fun `default constructor uses the shipped sample catalogue`() {
        assertEquals(SampleCatalog.items, QuoteViewModel().state.value.catalog)
    }

    @Test
    fun `empty catalogue is rejected`() {
        assertFailsWith<IllegalArgumentException> { QuoteViewModel(emptyList()) }
    }
}
