package dev.shubhamkhedkar.rentwise.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Business rules that the shop can tune without touching calculation code. */
public data class PricingPolicy(
    val taxRateBps: Int = 1_800,
    val maxRentalDays: Int = 30,
    val maxQuantity: Int = 5,
    val lateFeeMultiplierBps: Int = 15_000,
    val durationDiscounts: List<DurationDiscount> =
        listOf(
            DurationDiscount(minDays = 7, discountBps = 1_500),
            DurationDiscount(minDays = 3, discountBps = 1_000),
        ),
) {
    init {
        require(taxRateBps >= 0) { "taxRateBps must be >= 0" }
        require(maxRentalDays >= 1) { "maxRentalDays must be >= 1" }
        require(maxQuantity >= 1) { "maxQuantity must be >= 1" }
        require(lateFeeMultiplierBps >= 0) { "lateFeeMultiplierBps must be >= 0" }
    }

    /** Highest discount whose threshold the rental meets, or zero. */
    public fun discountBpsFor(days: Int): Int =
        durationDiscounts
            .filter { days >= it.minDays }
            .maxOfOrNull { it.discountBps } ?: 0
}

public data class DurationDiscount(
    val minDays: Int,
    val discountBps: Int,
) {
    init {
        require(minDays >= 1) { "minDays must be >= 1" }
        require(discountBps in 0..MAX_BPS) { "discountBps must be within 0..$MAX_BPS" }
    }

    private companion object {
        const val MAX_BPS = 10_000
    }
}

/** Fully itemised quote shown to the customer before they confirm a booking. */
public data class Quote(
    val item: RentalItem,
    val quantity: Int,
    val days: Int,
    val rentalCharge: Money,
    val discount: Money,
    val tax: Money,
    val deposit: Money,
) {
    val taxableAmount: Money get() = rentalCharge - discount
    val payableNow: Money get() = taxableAmount + tax + deposit
    val refundOnReturn: Money get() = deposit
}

public sealed interface QuoteResult {
    public data class Success(
        val quote: Quote,
    ) : QuoteResult

    public data class Rejected(
        val reason: RejectionReason,
    ) : QuoteResult
}

public enum class RejectionReason {
    RETURN_BEFORE_PICKUP,
    TOO_MANY_DAYS,
    INVALID_DAYS,
    INVALID_QUANTITY,
}

public class QuoteCalculator(
    private val policy: PricingPolicy = PricingPolicy(),
) {
    public fun quote(
        item: RentalItem,
        quantity: Int,
        days: Int,
    ): QuoteResult {
        val rejection =
            when {
                days < 1 -> RejectionReason.INVALID_DAYS
                days > policy.maxRentalDays -> RejectionReason.TOO_MANY_DAYS
                quantity !in 1..policy.maxQuantity -> RejectionReason.INVALID_QUANTITY
                else -> null
            }
        if (rejection != null) return QuoteResult.Rejected(rejection)

        val rentalCharge = item.dailyRate * days * quantity
        val discount = rentalCharge.percentOf(policy.discountBpsFor(days))
        val tax = (rentalCharge - discount).percentOf(policy.taxRateBps)
        return QuoteResult.Success(
            Quote(
                item = item,
                quantity = quantity,
                days = days,
                rentalCharge = rentalCharge,
                discount = discount,
                tax = tax,
                deposit = item.deposit * quantity,
            ),
        )
    }

    /** Same-day pickup and return counts as one billable day. */
    public fun quote(
        item: RentalItem,
        quantity: Int,
        pickup: LocalDate,
        returnBy: LocalDate,
    ): QuoteResult {
        val days = ChronoUnit.DAYS.between(pickup, returnBy).coerceAtLeast(1)
        return when {
            returnBy.isBefore(pickup) -> QuoteResult.Rejected(RejectionReason.RETURN_BEFORE_PICKUP)
            days > policy.maxRentalDays -> QuoteResult.Rejected(RejectionReason.TOO_MANY_DAYS)
            else -> quote(item, quantity, days.toInt())
        }
    }

    /** Late fee (before tax) charged per item per day past the agreed return date. */
    public fun lateReturnFee(
        item: RentalItem,
        quantity: Int,
        daysLate: Int,
    ): Money {
        require(daysLate >= 0) { "daysLate must be >= 0" }
        require(quantity >= 1) { "quantity must be >= 1" }
        return (item.dailyRate * daysLate * quantity).percentOf(policy.lateFeeMultiplierBps)
    }
}
