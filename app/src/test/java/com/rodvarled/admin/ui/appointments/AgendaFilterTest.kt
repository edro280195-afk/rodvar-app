package com.rodvarled.admin.ui.appointments

import com.rodvarled.admin.data.remote.dto.AppointmentSummary
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class AgendaFilterTest {

    private val today = LocalDate.of(2026, 12, 7)

    private fun appointment(id: Int, date: String?, time: String?, status: String = "Confirmada", name: String = "Cliente $id") =
        AppointmentSummary(
            id = id,
            customerName = name,
            customerPhone = "811000000$id",
            requestedDate = date,
            requestedTime = time,
            status = status,
            source = "Local"
        )

    private val all = listOf(
        appointment(1, "2026-12-07", "17:00:00"),
        appointment(2, "2026-12-07", "09:00:00", status = "Cancelada"),
        appointment(3, "2026-12-07", "10:00:00"),
        appointment(4, "2026-12-09", "10:00:00", status = "Pendiente", name = "María"),
        appointment(5, null, null, status = "Pendiente"),
        appointment(6, "2026-12-01", "10:00:00", status = "Instalada"),
        appointment(7, "2026-12-03", "10:00:00", status = "Pendiente")
    )

    private fun List<AppointmentSummary>.ids() = map { it.id }

    @Test
    fun `un dia se ordena por hora y las canceladas van al final`() {
        val result = filterAgenda(all, "2026-12-07", searching = false, status = "Todas", query = "", today = today)
        assertEquals(listOf(3, 1, 2), result.ids())
    }

    @Test
    fun `ver todas muestra sin fecha, luego las que vienen y al final las pasadas`() {
        val result = filterAgenda(all, null, searching = false, status = "Todas", query = "", today = today)
        assertEquals(listOf(5, 2, 3, 1, 4, 7, 6), result.ids())
    }

    @Test
    fun `buscar ignora el dia elegido y filtra por nombre y estado`() {
        val result = filterAgenda(all, "2026-12-07", searching = true, status = "Pendiente", query = "mar", today = today)
        assertEquals(listOf(4), result.ids())
    }

    @Test
    fun `cuenta las citas sin confirmar de otros dias que no han pasado`() {
        assertEquals(2, pendingElsewhere(all, "2026-12-07", today))
        assertEquals(0, pendingElsewhere(all, null, today))
    }
}
