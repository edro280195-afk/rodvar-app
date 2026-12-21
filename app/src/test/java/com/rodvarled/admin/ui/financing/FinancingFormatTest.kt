package com.rodvarled.admin.ui.financing

import com.rodvarled.admin.data.remote.dto.FinancingDetail
import com.rodvarled.admin.data.remote.dto.InstallmentStatus
import com.rodvarled.admin.data.remote.dto.PayInstallmentRequest
import com.rodvarled.admin.data.remote.dto.PurchaseInstallment
import com.rodvarled.admin.data.remote.dto.RecoveryStatus
import com.rodvarled.admin.data.remote.dto.SaveFinancingRequest
import com.rodvarled.admin.ui.components.Tone
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancingFormatTest {
    // Igual que la configuración de la app (NetworkModule).
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private fun installment(
        status: String,
        dueDate: String? = "2027-01-18",
        daysToDue: Int? = null,
        paidOn: String? = null,
        paidAmount: Double? = null,
        covered: Boolean = false,
        notes: String? = null
    ) = PurchaseInstallment(
        id = 1, number = 1, dueDate = dueDate, amountMxn = 4281.59, paidOn = paidOn, paidAmountMxn = paidAmount,
        notes = notes, status = status, daysToDue = daysToDue, coveredByRecovered = covered
    )

    @Test
    fun theServerDetailIsRead_withPlanRecoveryAndAlerts() {
        val detail = json.decodeFromString<FinancingDetail>(
            """{"summary":{"purchaseId":2,"reference":"D5261218","supplierName":"Guangzhou Yuesheng","purchaseDate":"2026-12-18",
            "status":"EnCamino","investedMxn":25689.59,"recoveryStatus":"NoRecibida","hasPlan":true,"months":6,"installmentsPaid":1,
            "planTotalMxn":25689.59,"paidMxn":4281.59,"pendingMxn":21408.0,"topSeverity":"Media"},
            "totalPaidMxn":25689.59,
            "plan":{"months":6,"firstDueDate":"2027-01-18","interestMxn":0,"planTotalMxn":25689.59,"paidMxn":4281.59,"pendingMxn":21408.0,
              "installmentsPaid":1,"differenceMxn":0,"installments":[
              {"id":10,"number":1,"dueDate":"2027-01-18","amountMxn":4281.59,"paidOn":"2027-01-17","paidAmountMxn":4281.59,"status":"Pagada"},
              {"id":11,"number":2,"dueDate":"2027-02-18","amountMxn":4281.59,"status":"Proxima","daysToDue":3,"coveredByRecovered":false}]},
            "recovery":{"investedMxn":25689.59,"status":"NoRecibida","message":"La compra todavía no llega","lines":[
              {"purchaseLineId":1,"productId":4,"productName":"Led Ultra","variantName":"H11","ordered":5,"unitCostMxn":293.66}]},
            "alerts":[{"severity":"Media","code":"Proxima","purchaseId":2,"message":"Vence en 3 días"}],"campoNuevo":true}"""
        )

        assertEquals("D5261218", detail.summary.title)
        val plan = detail.plan!!
        assertEquals(2, plan.installments.size)
        assertTrue(plan.installments[0].isPaid)
        assertFalse(plan.installments[1].isPaid)
        assertEquals(RecoveryStatus.NOT_RECEIVED, detail.recovery.status)
        assertEquals("H11", detail.recovery.lines.single().variantName)
        assertEquals("Media", detail.alerts.single().severity)
        assertNull(detail.recovery.recoveredPercent)
    }

    @Test
    fun aPurchaseWithoutReferenceIsTitledByItsNumber() {
        val summary = json.decodeFromString<com.rodvarled.admin.data.remote.dto.FinancingPurchaseSummary>(
            """{"purchaseId":7,"purchaseDate":"2026-12-18","status":"Recibida","investedMxn":1000}"""
        )

        assertEquals("Compra #7", summary.title)
        assertFalse(summary.hasPlan)
    }

    @Test
    fun theRequestsAlwaysCarryTheFalseAndTheZero() {
        val body = json.encodeToString(SaveFinancingRequest(months = 6, firstDueDate = null, interestMxn = 0.0, notes = null, regenerate = false))

        // Si se omitieran, el servidor usaría sus valores por omisión (regenerate = true) y repartiría de nuevo sin que lo pidas.
        assertTrue(body, body.contains("\"regenerate\":false"))
        assertTrue(body, body.contains("\"interestMxn\":0.0"))
        assertTrue(body, body.contains("\"months\":6"))
        assertFalse(body, body.contains("firstDueDate"))
    }

    @Test
    fun payingWithNothingCapturedSendsAnEmptyObject() {
        assertEquals("{}", json.encodeToString(PayInstallmentRequest(paidOn = null, paidAmountMxn = null)))
    }

    @Test
    fun dueTextSpeaksInDays() {
        assertEquals("vence hoy", dueText(0))
        assertEquals("vence mañana", dueText(1))
        assertEquals("vence en 4 días", dueText(4))
        assertEquals("venció ayer", dueText(-1))
        assertEquals("venció hace 5 días", dueText(-5))
    }

    @Test
    fun anUnpaidInstallmentShowsItsDateAndHowSoon() {
        val text = installmentSubtitle(installment(InstallmentStatus.SOON, daysToDue = 3, covered = true, notes = "Cambié el monto"))

        assertTrue(text, text.contains("vence en 3 días"))
        assertTrue(text, text.contains("ya la cubren tus ventas"))
        assertTrue(text, text.contains("Cambié el monto"))
    }

    @Test
    fun anInstallmentWithoutDateSaysSo() {
        val text = installmentSubtitle(installment(InstallmentStatus.NO_DATE, dueDate = null))

        assertTrue(text, text.startsWith("Sin fecha"))
        assertFalse(text, text.contains("vence"))
    }

    @Test
    fun aPaidInstallmentMentionsTheAmountOnlyWhenItDiffers() {
        val same = installmentSubtitle(installment(InstallmentStatus.PAID, paidOn = "2027-01-17", paidAmount = 4281.59))
        val different = installmentSubtitle(installment(InstallmentStatus.PAID, paidOn = "2027-01-17", paidAmount = 4000.0))

        assertTrue(same, same.startsWith("Pagada el"))
        assertFalse(same, same.contains("pagaste"))
        assertTrue(different, different.contains("pagaste"))
    }

    @Test
    fun statusesMapToTheirColorsAndWords() {
        assertEquals(Tone.Red, installmentTone(InstallmentStatus.OVERDUE))
        assertEquals(Tone.Green, installmentTone(InstallmentStatus.PAID))
        assertEquals(Tone.Amber, installmentTone(InstallmentStatus.SOON))
        assertEquals("Próxima", installmentLabel(InstallmentStatus.SOON))
        assertEquals(Tone.Green, recoveryTone(RecoveryStatus.RECOVERED))
        assertEquals(Tone.Amber, recoveryTone(RecoveryStatus.NOT_ENOUGH))
        assertEquals("Aún no llega", recoveryLabel(RecoveryStatus.NOT_RECEIVED))
        assertEquals("En camino", purchaseStatusText("EnCamino"))
    }

    @Test
    fun signedMoneyShowsPlusOrMinus() {
        assertTrue(signedMoney(433.34).startsWith("+"))
        assertTrue(signedMoney(-300.0).startsWith("−"))
    }
}
