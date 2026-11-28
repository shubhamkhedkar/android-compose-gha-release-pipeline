package dev.shubhamkhedkar.rentwise

import androidx.lifecycle.ViewModel
import dev.shubhamkhedkar.rentwise.core.PricingPolicy
import dev.shubhamkhedkar.rentwise.core.Quote
import dev.shubhamkhedkar.rentwise.core.QuoteCalculator
import dev.shubhamkhedkar.rentwise.core.QuoteResult
import dev.shubhamkhedkar.rentwise.core.RejectionReason
import dev.shubhamkhedkar.rentwise.core.RentalItem
import dev.shubhamkhedkar.rentwise.core.SampleCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class QuoteUiState(
    val catalog: List<RentalItem>,
    val selected: RentalItem,
    val days: Int,
    val quantity: Int,
    val quote: Quote?,
    val error: RejectionReason?,
)

class QuoteViewModel(
    private val catalog: List<RentalItem> = SampleCatalog.items,
    private val policy: PricingPolicy = PricingPolicy(),
) : ViewModel() {
    init {
        require(catalog.isNotEmpty()) { "catalog must not be empty" }
    }

    private val calculator = QuoteCalculator(policy)

    private val _state = MutableStateFlow(compute(catalog.first(), days = 1, quantity = 1))
    val state: StateFlow<QuoteUiState> = _state.asStateFlow()

    fun selectItem(sku: String) {
        val item = catalog.firstOrNull { it.sku == sku } ?: return
        _state.update { compute(item, it.days, it.quantity) }
    }

    fun changeDays(delta: Int) {
        _state.update { compute(it.selected, (it.days + delta).coerceIn(1, policy.maxRentalDays), it.quantity) }
    }

    fun changeQuantity(delta: Int) {
        _state.update { compute(it.selected, it.days, (it.quantity + delta).coerceIn(1, policy.maxQuantity)) }
    }

    private fun compute(
        item: RentalItem,
        days: Int,
        quantity: Int,
    ): QuoteUiState {
        val result = calculator.quote(item, quantity, days)
        return QuoteUiState(
            catalog = catalog,
            selected = item,
            days = days,
            quantity = quantity,
            quote = (result as? QuoteResult.Success)?.quote,
            error = (result as? QuoteResult.Rejected)?.reason,
        )
    }
}
