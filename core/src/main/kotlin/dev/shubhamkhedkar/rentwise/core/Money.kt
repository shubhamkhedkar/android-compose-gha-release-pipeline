package dev.shubhamkhedkar.rentwise.core

import kotlin.math.abs

/**
 * An amount of Indian rupees held as whole paise so that no pricing maths
 * ever touches floating point.
 */
@JvmInline
public value class Money(
    public val paise: Long,
) : Comparable<Money> {
    public operator fun plus(other: Money): Money = Money(Math.addExact(paise, other.paise))

    public operator fun minus(other: Money): Money = Money(Math.subtractExact(paise, other.paise))

    public operator fun times(factor: Int): Money = Money(Math.multiplyExact(paise, factor.toLong()))

    /** Applies a rate expressed in basis points (1 bp = 0.01 %), rounding half-up to the paisa. */
    public fun percentOf(basisPoints: Int): Money {
        require(basisPoints >= 0) { "basisPoints must be >= 0, was $basisPoints" }
        val scaled = Math.multiplyExact(paise, basisPoints.toLong())
        val rounded = (abs(scaled) + BPS_HALF) / BPS_DENOMINATOR
        return Money(if (scaled < 0) -rounded else rounded)
    }

    override fun compareTo(other: Money): Int = paise.compareTo(other.paise)

    /** Formats with Indian digit grouping, e.g. `₹1,23,456.78`. */
    override fun toString(): String = formatInr()

    public fun formatInr(): String {
        val sign = if (paise < 0) "-" else ""
        val absolute = abs(paise)
        val rupees = (absolute / PAISE_PER_RUPEE).toString()
        val fraction = (absolute % PAISE_PER_RUPEE).toString().padStart(2, '0')
        return "$sign₹${groupIndian(rupees)}.$fraction"
    }

    public companion object {
        public val ZERO: Money = Money(0)

        private const val PAISE_PER_RUPEE = 100L
        private const val BPS_DENOMINATOR = 10_000L
        private const val BPS_HALF = BPS_DENOMINATOR / 2

        public fun rupees(amount: Long): Money = Money(Math.multiplyExact(amount, PAISE_PER_RUPEE))

        /** Indian system: last three digits, then groups of two (lakh, crore, ...). */
        private const val THOUSANDS_GROUP = 3
        private const val HIGHER_GROUP = 2

        private fun groupIndian(digits: String): String {
            if (digits.length <= THOUSANDS_GROUP) return digits
            val lastThree = digits.takeLast(THOUSANDS_GROUP)
            val headGroups =
                digits
                    .dropLast(THOUSANDS_GROUP)
                    .reversed()
                    .chunked(HIGHER_GROUP)
                    .joinToString(",")
                    .reversed()
            return "$headGroups,$lastThree"
        }
    }
}
