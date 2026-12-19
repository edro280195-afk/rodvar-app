package com.rodvarled.admin.data.remote.dto

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Que la app lea tal cual lo que manda el servidor (mayúsculas de C#, campos nuevos y nulos). */
class CostingDtosTest {

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; explicitNulls = false }

    @Test
    fun readsPendingCostsWithSuggestionAndWithout() {
        val payload = """
            {"estimated":false,"itemCount":2,"quantity":3,"salesAmount":1300.0,"groups":[
              {"productId":1,"productName":"Led Pro","productBulbTypeId":4,"bulbTypeName":"H11","itemCount":1,"quantity":2,
               "salesAmount":900.0,"firstSaleDate":"2026-03-07T00:00:00Z","lastSaleDate":"2026-12-18T00:00:00Z",
               "currentUnitCostMxn":0.0,"suggestedUnitCostMxn":184.9,"suggestionSource":"Último lote de esta medida","items":[]},
              {"productId":2,"productName":"Led Oro","itemCount":1,"quantity":1,"salesAmount":400.0,
               "firstSaleDate":"2026-05-01T00:00:00Z","lastSaleDate":"2026-05-01T00:00:00Z","unknownFutureField":true}
            ]}
        """.trimIndent()

        val result = json.decodeFromString<PendingCostsResponse>(payload)

        assertEquals(2, result.groups.size)
        assertEquals("Led Pro · H11", result.groups[0].title)
        assertEquals("1/4", result.groups[0].key)
        assertEquals(184.9, result.groups[0].suggestedUnitCostMxn!!, 0.0001)
        assertEquals("Led Oro", result.groups[1].title)
        assertEquals("2/0", result.groups[1].key)
        assertNull(result.groups[1].suggestedUnitCostMxn)
    }

    @Test
    fun readsProfitabilityWithNestedVariants() {
        val payload = """
            {"from":"2026-01-01T00:00:00Z","to":"2026-12-18T00:00:00Z",
             "totals":{"installationCount":3,"collectedAmount":3500.0,"knownProfitAmount":1200.5,"isComplete":false,"missingCostQuantity":2},
             "products":[{"productId":1,"productName":"Led Pro","quantity":4,"salesAmount":1900.0,"profitAmount":700.0,
               "marginPercent":69.3,"costCoveragePercent":50.0,"netProfitAmount":700.0,
               "variants":[{"productId":1,"productName":"Led Pro","bulbTypeName":"H11","quantity":4,"salesAmount":1900.0}]}],
             "months":[{"month":"2026-12","installationCount":3,"collectedAmount":3500.0,"knownProfitAmount":1200.5}]}
        """.trimIndent()

        val report = json.decodeFromString<ProfitabilityReport>(payload)

        assertTrue(!report.totals.isComplete)
        assertEquals(69.3, report.products[0].marginPercent!!, 0.0001)
        assertEquals("H11", report.products[0].variants!![0].bulbTypeName)
        assertEquals("2026-12", report.months[0].month)
    }

    @Test
    fun readsInventoryAgingRowSumsKnownAndEstimatedValue() {
        val payload = """
            {"asOf":"2026-12-18","slowDays":90,"totals":{"stock":10,"totalCapitalMxn":1500.0},
             "rows":[{"productId":1,"productName":"Led Pro","bulbTypeName":"9005","stock":10,"knownPieces":6,"unknownPieces":4,
               "knownValueMxn":900.0,"unknownValueEstimatedMxn":600.0,"oldestAgeDays":120}]}
        """.trimIndent()

        val row = json.decodeFromString<InventoryAgingReport>(payload).rows.single()

        assertEquals(1500.0, row.capitalMxn, 0.0001)
        assertEquals("Led Pro · 9005", row.title)
        assertEquals(120, row.oldestAgeDays)
    }
}
