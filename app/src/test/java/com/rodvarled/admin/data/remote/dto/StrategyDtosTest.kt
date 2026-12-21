package com.rodvarled.admin.data.remote.dto

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StrategyDtosTest {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    @Test
    fun overviewReadsProductsAlertsAndSettings() {
        val overview = json.decodeFromString<StrategyOverview>(
            """{"generatedAt":"2026-12-21T10:00:00Z","windowDays":90,"slowDays":90,
            "settings":{"minMarginPercent":40,"targetMarginPercent":60,"isCustom":false},
            "highAlerts":1,"mediumAlerts":0,"infoAlerts":0,
            "products":[{"productId":4,"productName":"Led Ultra","listPrice":900,"referenceCostMxn":258.31,
              "marginPercent":71.3,"marginStatus":"Bien","minMarginPercent":40,"targetMarginPercent":60,
              "alerts":[{"code":"BajoPiso","severity":"Alta","message":"Revisa"}],"topSeverity":"Alta","algoNuevo":1}]}"""
        )

        assertEquals(40.0, overview.settings.minMarginPercent, 0.0)
        val product = overview.products.single()
        assertEquals(MarginStatus.GOOD, product.marginStatus)
        assertEquals(258.31, product.referenceCostMxn!!, 0.0)
        assertEquals(AlertSeverity.HIGH, product.alerts.single().severity)
        assertNull(product.variants)
    }

    @Test
    fun aProductWithoutCostComesWithNoMargin() {
        val product = json.decodeFromString<StrategyProduct>("""{"productId":9,"productName":"Luz interior","listPrice":30,"marginStatus":"SinCosto"}""")

        assertNull(product.marginPercent)
        assertNull(product.referenceCostMxn)
        assertEquals(MarginStatus.NO_COST, product.marginStatus)
        assertTrue(product.alerts.isEmpty())
    }

    @Test
    fun comboKnowsWhenItNeedsTheOwnerToPickASize() {
        val combo = json.decodeFromString<Combo>(
            """{"id":1,"name":"Pro + Ultra","price":1200,"items":[
            {"id":10,"productId":1,"productName":"Led Pro","productBulbTypeId":3,"variantName":"H11","quantity":1},
            {"id":11,"productId":2,"productName":"Led Ultra","quantity":2}]}"""
        )

        assertTrue(combo.needsVariantChoice)
        assertEquals("Led Pro · H11", combo.items[0].label)
        assertEquals("Led Ultra ×2", combo.items[1].label)
    }

    @Test
    fun comboWithEverySizeDefinedNeedsNoChoice() {
        val combo = json.decodeFromString<Combo>(
            """{"id":1,"name":"Pro x2","price":900,"items":[{"id":10,"productId":1,"productName":"Led Pro","productBulbTypeId":3,"quantity":2}]}"""
        )

        assertFalse(combo.needsVariantChoice)
    }

    @Test
    fun expandedComboSerializesChoicesAndKeepsPerPiecePrices() {
        val request = json.encodeToString(ExpandComboRequest.serializer(), ExpandComboRequest(listOf(ComboChoice(11, 7)), multiplier = 2))
        assertTrue(request.contains("\"comboItemId\":11"))
        assertTrue(request.contains("\"multiplier\":2"))

        val expanded = json.decodeFromString<ExpandedCombo>(
            """{"comboId":1,"name":"Pro + Ultra","ruleName":"Combo: Pro + Ultra","price":1200,"listTotal":1400,
            "lines":[{"comboItemId":10,"productId":1,"productName":"Led Pro","quantity":1,"listUnitPrice":500,"unitPrice":428.57},
                     {"comboItemId":11,"productId":2,"productName":"Led Ultra","quantity":1,"listUnitPrice":900,"unitPrice":771.43}]}"""
        )
        assertEquals(1200.0, expanded.lines.sumOf { it.unitPrice * it.quantity }, 0.001)
    }

    @Test
    fun priceRuleReadsTheMarginTheServerComputed() {
        val rule = json.decodeFromString<PriceRule>(
            """{"id":1,"productId":4,"name":"Fin de mes","ruleType":"Promotion","discountType":"FixedPrice","value":700,
            "promoPrice":700,"referenceCostMxn":258.31,"marginPercent":63.1,"marginStatus":"Bien","marginMessage":"Deja 63.1 %"}"""
        )

        assertEquals(700.0, rule.promoPrice, 0.0)
        assertEquals(MarginStatus.GOOD, rule.marginStatus)
    }

    @Test
    fun anOldPriceRuleWithoutMarginStillReads() {
        val rule = json.decodeFromString<PriceRule>(
            """{"id":1,"productId":4,"name":"Vieja","ruleType":"Promotion","discountType":"FixedPrice","value":700}"""
        )

        assertEquals(MarginStatus.NO_COST, rule.marginStatus)
        assertNull(rule.marginPercent)
    }
}
