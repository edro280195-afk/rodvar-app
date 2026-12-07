package com.rodvarled.admin.ui.inventory

import com.rodvarled.admin.core.pricing.ChargeMath

/** En cuánto queda el foco con una oferta. Nunca baja de cero. */
fun offerPrice(basePrice: Double, discountType: String, value: Double): Double {
    val result = when (discountType) {
        "Percentage" -> basePrice * (1 - value / 100)
        "FixedAmount" -> basePrice - value
        else -> value
    }
    return ChargeMath.round2(result.coerceAtLeast(0.0))
}
