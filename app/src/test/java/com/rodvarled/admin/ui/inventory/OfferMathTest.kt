package com.rodvarled.admin.ui.inventory

import org.junit.Assert.assertEquals
import org.junit.Test

class OfferMathTest {

    @Test
    fun cadaFormaDeOfertaCalculaSuPrecio() {
        assertEquals(600.0, offerPrice(650.0, "FixedPrice", 600.0), 0.001)
        assertEquals(585.0, offerPrice(650.0, "Percentage", 10.0), 0.001)
        assertEquals(600.0, offerPrice(650.0, "FixedAmount", 50.0), 0.001)
    }

    @Test
    fun nuncaQuedaEnNegativo() {
        assertEquals(0.0, offerPrice(100.0, "FixedAmount", 250.0), 0.001)
    }
}
