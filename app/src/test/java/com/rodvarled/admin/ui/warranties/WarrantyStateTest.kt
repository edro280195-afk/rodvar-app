package com.rodvarled.admin.ui.warranties

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class WarrantyStateTest {

    private val today = LocalDate.of(2026, 12, 7)

    @Test
    fun anuladaPesaMasQueTodo() {
        assertEquals(WarrantyState.Voided, warrantyState(isActive = false, isSigned = true, warrantyEnd = "2020-01-01", today = today))
    }

    @Test
    fun vencidaDesdeElDiaSiguienteAlUltimo() {
        assertEquals(WarrantyState.Signed, warrantyState(true, true, "2026-12-07", today))
        assertEquals(WarrantyState.Expired, warrantyState(true, true, "2026-12-06", today))
        assertEquals(WarrantyState.Expired, warrantyState(true, false, "2026-12-06", today))
    }

    @Test
    fun vigenteSinFirmaPideFirma() {
        assertEquals(WarrantyState.Unsigned, warrantyState(true, false, "2027-12-07", today))
    }
}
