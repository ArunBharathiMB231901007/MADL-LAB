package com.example.ebpredictor

/**
 * TANGEDCO Domestic LT-1A Tariff (Tamil Nadu)
 * Slab rates as per latest domestic tariff:
 *   0   – 100 units : FREE (₹0.00/unit)
 *   101 – 200 units : ₹2.25/unit
 *   201 – 400 units : ₹4.50/unit
 *   401 – 500 units : ₹6.00/unit
 *   501+     units  : ₹7.50/unit
 *
 * Fixed charges:
 *   ≤ 100 units : ₹0
 *   101–200     : ₹40
 *   201–500     : ₹75
 *   > 500       : ₹100
 */
object BillCalculator {

    data class SlabDetail(
        val label: String,
        val rate: Double,
        val unitsUsed: Int,
        val amount: Int
    )

    data class BillResult(
        val totalUnits: Int,
        val energyCharge: Int,
        val fixedCharge: Int,
        val totalBill: Int,
        val slabDetails: List<SlabDetail>
    )

    private val SLABS = listOf(
        Triple("0–100",    100,  0.00),
        Triple("101–200",  100,  2.25),
        Triple("201–400",  200,  4.50),
        Triple("401–500",  100,  6.00),
        Triple("501+",     Int.MAX_VALUE, 7.50)
    )

    fun calculate(units: Int): BillResult {
        var remaining = units
        var energyCharge = 0.0
        val slabDetails = mutableListOf<SlabDetail>()

        for ((label, limit, rate) in SLABS) {
            if (remaining <= 0) break
            val used = minOf(remaining, limit)
            val amt = used * rate
            slabDetails.add(SlabDetail(label, rate, used, amt.toInt()))
            energyCharge += amt
            remaining -= used
        }

        val fixed = when {
            units <= 100 -> 0
            units <= 200 -> 40
            units <= 500 -> 75
            else -> 100
        }

        return BillResult(
            totalUnits = units,
            energyCharge = energyCharge.toInt(),
            fixedCharge = fixed,
            totalBill = energyCharge.toInt() + fixed,
            slabDetails = slabDetails
        )
    }
}
