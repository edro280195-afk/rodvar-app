package com.rodvarled.admin.ui.replenishment

import com.rodvarled.admin.data.remote.dto.LeadTimeSource
import com.rodvarled.admin.data.remote.dto.ReplenishmentOverview
import com.rodvarled.admin.data.remote.dto.ReplenishmentProduct
import com.rodvarled.admin.data.remote.dto.ReplenishmentRow
import com.rodvarled.admin.data.remote.dto.ReplenishmentSettings
import com.rodvarled.admin.data.remote.dto.ReplenishmentStatus
import com.rodvarled.admin.data.remote.dto.SaveProductReplenishmentRequest
import com.rodvarled.admin.data.remote.dto.SaveReplenishmentSettingsRequest
import com.rodvarled.admin.ui.components.Tone
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplenishmentFormatTest {
    // Igual que la configuración de la app (NetworkModule).
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private fun row(
        productId: Int = 1,
        bulbTypeId: Int? = 10,
        measure: String? = "H11",
        stock: Int = 0,
        incoming: Int = 0,
        pacePerWeek: Double = 0.0,
        coverDays: Int? = null,
        sold90: Int = 0,
        suggested: Int = 0,
        status: String = ReplenishmentStatus.ORDER_SOON,
        unitCost: Double? = 100.0,
        listPrice: Double? = 500.0
    ) = ReplenishmentRow(
        productId = productId, productBulbTypeId = bulbTypeId, measureName = measure, stock = stock, incoming = incoming,
        sold90 = sold90, pacePerWeek = pacePerWeek, coverDays = coverDays, suggestedPieces = suggested, status = status,
        unitCostMxn = unitCost, listPriceMxn = listPrice
    )

    private fun product(vararg rows: ReplenishmentRow, name: String = "Led Ultra", replenished: Boolean = true, active: Boolean = true) =
        ReplenishmentProduct(
            productId = rows.firstOrNull()?.productId ?: 1, productName = name, isActive = active, isReplenished = replenished,
            status = ReplenishmentStatus.ORDER_SOON, rows = rows.toList()
        )

    private val settings = ReplenishmentSettings(leadTimeDays = 21, bufferDays = 30, targetDays = 51)

    // ------------------------------------------------------------------ lo que manda el servidor

    @Test
    fun theServerOverviewIsRead_withDatesNullsAndUnknownFields() {
        val overview = json.decodeFromString<ReplenishmentOverview>(
            """{"generatedAt":"2026-12-21T18:00:00Z","today":"2026-12-21",
            "settings":{"leadTimeDays":21,"leadTimeSource":"Provisional","measuredPurchases":0,"bufferDays":30,"targetDays":51},
            "urgentCount":5,"soonCount":6,"suggestedPieces":55,"estimatedCostMxn":13228.33,"unknownCostPieces":0,
            "listValueMxn":51300,"expectedProfitMxn":38072,"kitsInTransit":4,
            "investedMxn":25689.59,"recoveredMxn":0,"pendingToPayMxn":25689.59,
            "alerts":[{"severity":"Alta","code":"PedirYa","productId":3,"message":"Pide ya 12"},
                      {"severity":"Info","code":"KitsEnCamino","productId":null,"message":"Vienen 4 kits"}],
            "products":[{"productId":3,"productName":"Led Ultra","isActive":true,"isReplenished":true,
              "effectiveLeadTimeDays":21,"effectiveBufferDays":30,"status":"PedirYa","severity":"Alta","stock":1,"incoming":5,
              "suggestedPieces":22,"unknownCostPieces":0,"campoNuevo":1,
              "rows":[{"productId":3,"productBulbTypeId":7,"measureName":"H11","stock":1,"incoming":5,"expectedArrival":"2027-01-08",
                "sold30":10,"sold90":13,"pacePerWeek":2.4,"coverDays":2,"coverDaysWithIncoming":17,"stockoutDate":"2026-12-23",
                "targetPieces":18,"suggestedPieces":12,"status":"PedirYa","severity":"Alta","message":"Pide ya 12",
                "leadTimeDays":21,"bufferDays":30,"salesMayBeLimited":false,"unitCostMxn":210,"listPriceMxn":599}]}]}"""
        )

        assertEquals("2026-12-21", overview.today)
        assertEquals(LeadTimeSource.PROVISIONAL, overview.settings.leadTimeSource)
        assertNull(overview.settings.customLeadTimeDays)
        assertEquals(2, overview.alerts.size)
        assertNull(overview.alerts[1].productId)
        val line = overview.products.single().rows.single()
        assertEquals("2027-01-08", line.expectedArrival)
        assertEquals(2.4, line.pacePerWeek, 0.0001)
        assertEquals(17, line.coverDaysWithIncoming)
        assertNull(line.minPieces)
        assertEquals("3:7", line.key)
    }

    @Test
    fun theRowKeyDistinguishesMeasures_andProductsWithoutMeasure() {
        assertEquals("1:10", row(productId = 1, bulbTypeId = 10).key)
        assertEquals("1:0", row(productId = 1, bulbTypeId = null).key)
        assertFalse(row(productId = 1, bulbTypeId = 10).key == row(productId = 1, bulbTypeId = 11).key)
    }

    @Test
    fun savingSettings_keepsTheValuesTheOwnerTyped_andOmitsTheAutomaticOnes() {
        val custom = json.encodeToString(SaveReplenishmentSettingsRequest(leadTimeDays = 35, bufferDays = 20))
        assertTrue(custom.contains("\"leadTimeDays\":35"))
        assertTrue(custom.contains("\"bufferDays\":20"))

        // Vacío = automático: no viaja el campo y el servidor lo lee como "sin valor propio".
        val automatic = json.encodeToString(SaveReplenishmentSettingsRequest(leadTimeDays = null, bufferDays = null))
        assertFalse(automatic.contains("leadTimeDays"))
        assertFalse(automatic.contains("bufferDays"))
    }

    @Test
    fun savingAProduct_alwaysSendsWhetherItIsStillRestocked() {
        val off = json.encodeToString(SaveProductReplenishmentRequest(isReplenished = false, leadTimeDays = null, bufferDays = null, notes = null))
        assertTrue(off.contains("\"isReplenished\":false"))

        val own = json.encodeToString(SaveProductReplenishmentRequest(isReplenished = true, leadTimeDays = 45, bufferDays = 10, notes = "solo si lo piden"))
        assertTrue(own.contains("\"isReplenished\":true"))
        assertTrue(own.contains("\"leadTimeDays\":45"))
        assertTrue(own.contains("solo si lo piden"))
    }

    // ------------------------------------------------------------------ textos

    @Test
    fun leadTimeText_saysWhereTheNumberComesFrom() {
        assertEquals("21 días · provisional", leadTimeText(settings))
        assertEquals("35 días · tuyo", leadTimeText(settings.copy(leadTimeDays = 35, leadTimeSource = LeadTimeSource.CUSTOM)))
        assertEquals("10 días · medido en 1 compra", leadTimeText(settings.copy(leadTimeDays = 10, leadTimeSource = LeadTimeSource.MEASURED, measuredPurchases = 1)))
        assertEquals("12 días · medido en 3 compras", leadTimeText(settings.copy(leadTimeDays = 12, leadTimeSource = LeadTimeSource.MEASURED, measuredPurchases = 3)))
    }

    @Test
    fun days_usesSingularForOne() {
        assertEquals("1 día", days(1))
        assertEquals("0 días", days(0))
        assertEquals("51 días", days(51))
    }

    @Test
    fun coverText_describesWhatLastsInPlainWords() {
        assertEquals("sin existencia", coverText(row(stock = 0, coverDays = 0)))
        assertEquals("sin ritmo de venta", coverText(row(stock = 4, coverDays = null)))
        assertEquals("se acaba hoy", coverText(row(stock = 1, coverDays = 0)))
        assertEquals("dura 1 día", coverText(row(stock = 1, coverDays = 1)))
        assertEquals("dura unos 17 días", coverText(row(stock = 5, coverDays = 17)))
    }

    @Test
    fun rowFacts_putsStockIncomingPaceAndCoverInOneLine() {
        assertEquals(
            "Hay 1 · vienen 5 · vendes 2.4 por semana · dura unos 3 días",
            rowFacts(row(stock = 1, incoming = 5, pacePerWeek = 2.4, coverDays = 3))
        )
        // Sin ritmo pero con ventas viejas: dice cuánto vendió en vez de inventar un ritmo.
        assertEquals("Hay 4 · 2 vendidas en 90 días", rowFacts(row(stock = 4, sold90 = 2)))
        assertEquals("Hay 4 · 1 vendida en 90 días", rowFacts(row(stock = 4, sold90 = 1)))
        assertEquals("Hay 0", rowFacts(row(stock = 0)))
        // En cero no se repite "sin existencia": solo lo que viene y el ritmo.
        assertEquals(
            "Hay 0 · vienen 5 · vendes 1.7 por semana",
            rowFacts(row(stock = 0, incoming = 5, pacePerWeek = 1.7, coverDays = 0))
        )
    }

    @Test
    fun signedPercent_showsDirection_andNothingWithoutAComparison() {
        assertNull(signedPercent(null))
        assertEquals("+144 %", signedPercent(144.4))
        assertEquals("−50 %", signedPercent(-50.0))
        assertEquals("+0 %", signedPercent(0.0))
    }

    @Test
    fun parseDaysInput_emptyMeansAutomatic_andGarbageIsFlagged() {
        assertNull(parseDaysInput(""))
        assertNull(parseDaysInput("   "))
        assertEquals(45, parseDaysInput(" 45 "))
        assertEquals(-1, parseDaysInput("abc"))
        assertEquals(-1, parseDaysInput("4.5"))
    }

    @Test
    fun statusToneAndLabel_coverEveryServerStatus() {
        val all = listOf(
            ReplenishmentStatus.OUT_OF_STOCK, ReplenishmentStatus.OUT_OF_STOCK_ARRIVING, ReplenishmentStatus.ORDER_NOW,
            ReplenishmentStatus.ORDER_SOON, ReplenishmentStatus.GOOD, ReplenishmentStatus.OVERSTOCK,
            ReplenishmentStatus.STALLED, ReplenishmentStatus.NO_DATA, ReplenishmentStatus.NOT_REPLENISHED
        )
        all.forEach { assertTrue("Sin texto para $it", replenishmentLabel(it).isNotBlank()) }
        assertEquals(Tone.Red, replenishmentTone(ReplenishmentStatus.OUT_OF_STOCK))
        assertEquals(Tone.Red, replenishmentTone(ReplenishmentStatus.ORDER_NOW))
        assertEquals(Tone.Amber, replenishmentTone(ReplenishmentStatus.OUT_OF_STOCK_ARRIVING))
        assertEquals(Tone.Amber, replenishmentTone(ReplenishmentStatus.ORDER_SOON))
        assertEquals(Tone.Green, replenishmentTone(ReplenishmentStatus.GOOD))
        assertEquals(Tone.Gray, replenishmentTone(ReplenishmentStatus.NO_DATA))
    }

    // ------------------------------------------------------------------ cuentas del pedido

    @Test
    fun orderTotals_addsCostListAndProfit_onlyWhereTheyAreKnown() {
        val rows = listOf(
            row(bulbTypeId = 1, suggested = 10, unitCost = 100.0, listPrice = 500.0),
            row(bulbTypeId = 2, suggested = 4, unitCost = null, listPrice = 600.0),   // sin costo: no entra al costo ni a la ganancia
            row(bulbTypeId = 3, suggested = 0, unitCost = 50.0, listPrice = 400.0)    // nada que pedir
        )

        val totals = orderTotals(rows) { it.suggestedPieces }

        assertEquals(14, totals.pieces)
        assertEquals(1000.0, totals.estimatedCostMxn, 0.0001)
        assertEquals(4, totals.unknownCostPieces)
        assertEquals(10 * 500.0 + 4 * 600.0, totals.listValueMxn, 0.0001)
        assertEquals(4000.0, totals.expectedProfitMxn, 0.0001)
    }

    @Test
    fun orderTotals_followsTheQuantitiesTheOwnerAdjusted() {
        val a = row(bulbTypeId = 1, suggested = 10, unitCost = 100.0, listPrice = 500.0)
        val b = row(bulbTypeId = 2, suggested = 4, unitCost = 200.0, listPrice = 600.0)
        val adjusted = mapOf(a.key to 6, b.key to 0)

        val totals = orderTotals(listOf(a, b)) { adjusted[it.key] ?: it.suggestedPieces }

        assertEquals(6, totals.pieces)
        assertEquals(600.0, totals.estimatedCostMxn, 0.0001)
        assertEquals(2400.0, totals.expectedProfitMxn, 0.0001)
    }

    @Test
    fun orderTotals_isZeroWhenNothingIsOrdered() {
        val totals = orderTotals(listOf(row(suggested = 0))) { it.suggestedPieces }
        assertEquals(0, totals.pieces)
        assertEquals(0.0, totals.estimatedCostMxn, 0.0)
        assertEquals(0, totals.unknownCostPieces)
    }

    @Test
    fun adjustQuantity_startsFromTheSuggestion_andStopsAtZero() {
        val r = row(bulbTypeId = 1, suggested = 2)

        val up = adjustQuantity(emptyMap(), r, +1)
        assertEquals(mapOf(r.key to 3), up)

        val down = adjustQuantity(up, r, -3)
        assertEquals(mapOf(r.key to 0), down)

        // No baja de cero.
        assertEquals(mapOf(r.key to 0), adjustQuantity(down, r, -1))
    }

    @Test
    fun adjustQuantity_backToTheSuggestionIsNoLongerAnAdjustment() {
        val r = row(bulbTypeId = 1, suggested = 2)
        val up = adjustQuantity(emptyMap(), r, +1)

        assertTrue(adjustQuantity(up, r, -1).isEmpty())
    }

    @Test
    fun adjustQuantity_hasACeiling_andKeepsOtherRows() {
        val r = row(bulbTypeId = 1, suggested = 2)
        val other = row(bulbTypeId = 2, suggested = 5)
        val base = mapOf(other.key to 8)

        assertEquals(MaxOrderPieces, adjustQuantity(mapOf(r.key to MaxOrderPieces), r, +1)[r.key])
        assertEquals(8, adjustQuantity(base, r, +1)[other.key])
    }

    // ------------------------------------------------------------------ lista para el proveedor

    @Test
    fun orderText_listsOnlyWhatIsOrdered_withoutCostsOrPrices() {
        val ultra = product(
            row(productId = 3, bulbTypeId = 1, measure = "H11", suggested = 12),
            row(productId = 3, bulbTypeId = 2, measure = "9005", suggested = 10),
            row(productId = 3, bulbTypeId = 3, measure = "H4", suggested = 0),
            name = "Led Ultra"
        )
        val pro = product(row(productId = 4, bulbTypeId = 5, measure = "H4/9003", suggested = 6), name = "Led Pro")
        val none = product(row(productId = 5, bulbTypeId = 6, measure = "H7", suggested = 0), name = "Led Oro")

        val text = orderText(listOf(ultra, pro, none), "21 de diciembre de 2026") { it.suggestedPieces }

        assertEquals(
            "Pedido sugerido — 21 de diciembre de 2026\n" +
                "• Led Ultra: H11 × 12, 9005 × 10\n" +
                "• Led Pro: H4/9003 × 6\n" +
                "Total: 28 piezas",
            text.replace("\r\n", "\n")
        )
        assertFalse(text.contains("$"))
        assertFalse(text.contains("Oro"))
    }

    @Test
    fun orderText_usesTheOwnersAdjustedQuantities() {
        val r = row(productId = 3, bulbTypeId = 1, measure = "H11", suggested = 12)
        val ultra = product(r, name = "Led Ultra")
        val adjusted = mapOf(r.key to 1)

        val text = orderText(listOf(ultra), "hoy") { adjusted[it.key] ?: it.suggestedPieces }

        assertTrue(text.contains("H11 × 1"))
        assertTrue(text.endsWith("Total: 1 pieza"))
    }

    @Test
    fun orderText_forAProductWithoutMeasures_justSaysTheQuantity() {
        val single = product(row(productId = 9, bulbTypeId = null, measure = null, suggested = 3), name = "Luz interior")

        val text = orderText(listOf(single), "hoy") { it.suggestedPieces }

        assertTrue(text.contains("• Luz interior: 3"))
    }

    @Test
    fun orderText_isEmptyWhenNothingIsOrdered() {
        assertEquals("", orderText(listOf(product(row(suggested = 0))), "hoy") { it.suggestedPieces })
        assertEquals("", orderText(emptyList(), "hoy") { it.suggestedPieces })
    }

    // ------------------------------------------------------------------ filtros de la pantalla

    private fun stateWith(vararg products: ReplenishmentProduct, filter: ReplenishmentFilter, adjusted: Map<String, Int> = emptyMap()) =
        ReplenishmentUiState(
            isLoading = false,
            overview = ReplenishmentOverview(settings = settings, products = products.toList()),
            filter = filter,
            adjusted = adjusted
        )

    @Test
    fun filter_toOrderShowsProductsWithSomethingToOrder_andSkipsSwitchedOffOnes() {
        val urgent = product(row(productId = 1, bulbTypeId = 1, suggested = 8, status = ReplenishmentStatus.OUT_OF_STOCK), name = "A")
        val fine = product(row(productId = 2, bulbTypeId = 1, suggested = 0, status = ReplenishmentStatus.GOOD), name = "B")
        val off = product(row(productId = 3, bulbTypeId = 1, suggested = 5), name = "C", replenished = false)
        val inactive = product(row(productId = 4, bulbTypeId = 1, suggested = 5), name = "D", active = false)

        val state = stateWith(urgent, fine, off, inactive, filter = ReplenishmentFilter.TO_ORDER)

        assertEquals(listOf("A"), state.products.map { it.productName })
        assertEquals(8, state.totals.pieces)
    }

    @Test
    fun filter_urgentOnlyShowsAgotadoAndPedirYa() {
        val agotado = product(row(productId = 1, bulbTypeId = 1, suggested = 8, status = ReplenishmentStatus.OUT_OF_STOCK), name = "A")
        val pedirYa = product(row(productId = 2, bulbTypeId = 1, suggested = 3, status = ReplenishmentStatus.ORDER_NOW), name = "B")
        val pronto = product(row(productId = 3, bulbTypeId = 1, suggested = 3, status = ReplenishmentStatus.ORDER_SOON), name = "C")

        val state = stateWith(agotado, pedirYa, pronto, filter = ReplenishmentFilter.URGENT)

        assertEquals(listOf("A", "B"), state.products.map { it.productName })
    }

    @Test
    fun filter_allKeepsSwitchedOffProductsVisible_soTheOwnerCanTurnThemBackOn() {
        val off = product(row(productId = 3, bulbTypeId = 1, suggested = 5), name = "C", replenished = false)
        val on = product(row(productId = 1, bulbTypeId = 1, suggested = 0, status = ReplenishmentStatus.GOOD), name = "A")

        val state = stateWith(on, off, filter = ReplenishmentFilter.ALL)

        assertEquals(listOf("A", "C"), state.products.map { it.productName })
        // Lo que ya no se repone nunca suma al pedido.
        assertEquals(0, state.totals.pieces)
    }

    @Test
    fun filter_aRowAdjustedToZeroLeavesTheToOrderList() {
        val r = row(productId = 1, bulbTypeId = 1, suggested = 4)
        val p = product(r, name = "A")

        val state = stateWith(p, filter = ReplenishmentFilter.TO_ORDER, adjusted = mapOf(r.key to 0))

        assertTrue(state.products.isEmpty())
        assertEquals(0, state.totals.pieces)
    }

    @Test
    fun filter_aRowTheOwnerRaisedAboveZeroEntersTheToOrderList() {
        val r = row(productId = 1, bulbTypeId = 1, suggested = 0, status = ReplenishmentStatus.GOOD)
        val p = product(r, name = "A")

        val state = stateWith(p, filter = ReplenishmentFilter.TO_ORDER, adjusted = mapOf(r.key to 3))

        assertEquals(listOf("A"), state.products.map { it.productName })
        assertEquals(3, state.totals.pieces)
    }
}
