package dev.shubhamkhedkar.rentwise.core

/** A piece of jewellery that can be rented out, priced per day plus a refundable deposit. */
public data class RentalItem(
    val sku: String,
    val name: String,
    val dailyRate: Money,
    val deposit: Money,
) {
    init {
        require(sku.isNotBlank()) { "sku must not be blank" }
        require(name.isNotBlank()) { "name must not be blank" }
        require(dailyRate > Money.ZERO) { "dailyRate must be positive for $sku" }
        require(deposit >= Money.ZERO) { "deposit must not be negative for $sku" }
    }
}

/** The starter catalogue shipped with the app; a real deployment would load this from an API. */
public object SampleCatalog {
    public val items: List<RentalItem> =
        listOf(
            RentalItem("KND-001", "Kundan bridal necklace set", Money.rupees(1_800), Money.rupees(15_000)),
            RentalItem("TMP-014", "Temple jhumka earrings", Money.rupees(450), Money.rupees(3_000)),
            RentalItem("PLK-007", "Polki maang tikka", Money.rupees(350), Money.rupees(2_500)),
            RentalItem("KMB-003", "Gold-plated kamarbandh", Money.rupees(600), Money.rupees(5_000)),
            RentalItem("NTH-021", "Maharashtrian nath", Money.rupees(250), Money.rupees(1_500)),
        )

    public fun bySku(sku: String): RentalItem? = items.firstOrNull { it.sku == sku }
}
