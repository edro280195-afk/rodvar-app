package com.rodvarled.admin.ui.quotes

import com.rodvarled.admin.data.remote.dto.QuoteSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuoteStatusTest {

    private fun quote(id: Int, name: String, status: String) =
        QuoteSummary(id = id, folio = "COT-$id", customerName = name, customerPhone = "8112345678", total = 100.0, status = status)

    @Test
    fun soloSeMandaElEnlaceSiTodaviaPuedeDecirQueSi() {
        assertTrue(canShareQuote("Draft"))
        assertTrue(canShareQuote("Borrador de Cita"))
        assertTrue(canShareQuote("Pendiente"))
        assertTrue(canShareQuote("Rechazada"))
        assertFalse(canShareQuote("Aprobada"))
        assertFalse(canShareQuote("Agendado"))
        assertFalse(canShareQuote("Instalado"))
        assertFalse(canShareQuote("Cancelado"))
    }

    @Test
    fun losFiltrosAgrupanYBuscan() {
        val state = QuotesListUiState(
            all = listOf(quote(1, "Laura Díaz", "Draft"), quote(2, "Carlos Mena", "Borrador de Cita"), quote(3, "Pedro Soto", "Aprobada"))
        )
        assertEquals(listOf(QuoteStatus.Draft, QuoteStatus.Accepted), state.filters)
        assertEquals(listOf(1, 2), state.copy(filter = QuoteStatus.Draft).filtered.map { it.id })
        assertEquals(listOf(3), state.copy(query = "soto").filtered.map { it.id })
    }
}
