package com.rodvarled.admin.ui.indicators

import com.rodvarled.admin.data.remote.dto.Indicators
import com.rodvarled.admin.data.remote.dto.PeriodSummary
import com.rodvarled.admin.ui.components.Tone
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IndicatorsFormatTest {
    // Igual que la configuración de la app (NetworkModule).
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private fun indicators(nowMargin: Double?, beforeMargin: Double?) = Indicators(
        current = PeriodSummary(marginPercent = nowMargin),
        previous = PeriodSummary(marginPercent = beforeMargin)
    )

    @Test
    fun theServerIndicatorsAreRead_withDatesNullsAndUnknownFields() {
        val data = json.decodeFromString<Indicators>(
            """{"generatedAt":"2026-12-21T18:00:00Z","windowDays":30,
            "current":{"from":"2026-11-22T00:00:00","to":"2026-12-21T23:59:59","installations":49,"pieces":61,
              "revenueMxn":61350,"costMxn":18764,"profitMxn":42586,"marginPercent":69.4,"averageTicketMxn":1252,"installationsWithoutCost":0},
            "previous":{"installations":20,"pieces":24,"revenueMxn":25100,"costMxn":5800,"profitMxn":19300,"marginPercent":76.9},
            "revenueChangePercent":144.4,"profitChangePercent":120.6,"piecesChangePercent":154.2,
            "inventoryPieces":15,"inventoryCapitalMxn":4699,"stalledPieces":0,"stalledValueMxn":0,
            "investedMxn":25689.59,"recoveredMxn":0,"pendingToPayMxn":25689.59,"overdueInstallments":0,
            "nextDueDate":"2027-01-10","nextDueAmountMxn":8563.19,
            "outOfStockCount":3,"urgentCount":5,"soonCount":6,"suggestedPieces":55,"estimatedOrderCostMxn":13228.33,
            "topProducts":[{"productId":3,"productName":"Led Ultra","pieces":20,"revenueMxn":14000,"costMxn":4320,"profitMxn":9680,"marginPercent":69.1,"uncostedPieces":0}],
            "stalled":[],
            "outOfStock":[{"productId":4,"productName":"Led Pro","measureName":"H4/9003","sold30":3,"sold90":3,"incoming":0}],
            "alerts":[{"severity":"Alta","code":"Agotados","message":"3 medidas agotadas"}],"campoNuevo":true}"""
        )

        assertEquals(30, data.windowDays)
        assertEquals(61350.0, data.current.revenueMxn, 0.0001)
        assertEquals(144.4, data.revenueChangePercent!!, 0.0001)
        assertEquals("2027-01-10", data.nextDueDate)
        assertEquals(8563.19, data.nextDueAmountMxn!!, 0.0001)
        assertEquals("H4/9003", data.outOfStock.single().measureName)
        assertNull(data.previous.averageTicketMxn)
        assertEquals(1, data.alerts.size)
    }

    @Test
    fun anEmptyAnswerStillOpensTheScreen() {
        // Un negocio sin movimiento: todo en cero y sin comparaciones.
        val data = json.decodeFromString<Indicators>("""{"windowDays":7}""")

        assertEquals(7, data.windowDays)
        assertEquals(0.0, data.current.revenueMxn, 0.0)
        assertNull(data.revenueChangePercent)
        assertTrue(data.topProducts.isEmpty())
    }

    @Test
    fun changeTone_isGreenUp_redDown_grayWithoutComparison() {
        assertEquals(Tone.Green, changeTone(12.0))
        assertEquals(Tone.Red, changeTone(-3.0))
        assertEquals(Tone.Gray, changeTone(0.0))
        assertEquals(Tone.Gray, changeTone(null))
    }

    @Test
    fun changeText_saysTheDirection_orThatThereIsNothingToCompare() {
        assertEquals("+144 % vs. antes", changeText(144.4))
        assertEquals("−25 % vs. antes", changeText(-25.0))
        assertEquals("sin con qué comparar", changeText(null))
    }

    @Test
    fun comparisonText_namesBothPeriods() {
        assertEquals("Los últimos 30 días contra los 30 anteriores.", comparisonText(30))
        assertEquals("Los últimos 7 días contra los 7 anteriores.", comparisonText(7))
    }

    @Test
    fun marginPointsChange_isTheDifferenceInPoints_andNullIfEitherSideIsMissing() {
        assertEquals(-7.5, marginPointsChange(indicators(69.4, 76.9))!!, 0.0001)
        assertEquals(10.0, marginPointsChange(indicators(80.0, 70.0))!!, 0.0001)
        assertNull(marginPointsChange(indicators(69.4, null)))
        assertNull(marginPointsChange(indicators(null, 76.9)))
    }

    @Test
    fun marginText_showsADashWhenNothingWasCharged() {
        assertEquals("—", marginText(null))
        assertTrue(marginText(69.4).contains("69"))
    }

    @Test
    fun nextPaymentText_needsADate_andMentionsTheAmountWhenKnown() {
        val date: (String?) -> String = { "10 de enero" }

        assertNull(nextPaymentText(Indicators(), date))
        assertEquals("Próxima mensualidad: 10 de enero", nextPaymentText(Indicators(nextDueDate = "2027-01-10"), date))
        val withAmount = nextPaymentText(Indicators(nextDueDate = "2027-01-10", nextDueAmountMxn = 8563.19), date)!!
        assertTrue(withAmount.startsWith("Próxima mensualidad: "))
        assertTrue(withAmount.contains("8,563"))
        assertTrue(withAmount.endsWith("el 10 de enero"))
    }

    @Test
    fun windows_areTheThreeComparablePeriods() {
        assertEquals(listOf(7, 30, 90), IndicatorWindows)
        assertEquals("30 días", windowLabel(30))
    }
}
