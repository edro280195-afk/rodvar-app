package com.rodvarled.admin.ui.costing

import com.rodvarled.admin.data.remote.dto.CostSource
import com.rodvarled.admin.ui.components.Tone
import org.junit.Assert.assertEquals
import org.junit.Test

class CostingFormatTest {

    @Test
    fun percentUsesOneDecimalAndDashWhenThereIsNoData() {
        assertEquals("69.3%", formatPercent(69.3))
        assertEquals("—", formatPercent(null))
    }

    @Test
    fun piecesAreSingularOrPlural() {
        assertEquals("1 pieza", piecesText(1))
        assertEquals("0 piezas", piecesText(0))
        assertEquals("12 piezas", piecesText(12))
    }

    @Test
    fun confirmedCostsAreGreenEstimatesAmberAndMissingRed() {
        assertEquals(Tone.Green, costSourceTone(CostSource.LOT))
        assertEquals(Tone.Green, costSourceTone(CostSource.MANUAL))
        assertEquals(Tone.Amber, costSourceTone(CostSource.CATALOG))
        assertEquals(Tone.Amber, costSourceTone(CostSource.ESTIMATED))
        assertEquals(Tone.Red, costSourceTone(CostSource.NONE))
        assertEquals(Tone.Red, costSourceTone(null))
        assertEquals("Sin costo", costSourceLabel(null))
    }
}
